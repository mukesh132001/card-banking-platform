package com.mukii.bank.mobile.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mukii.bank.mobile.data.AppError
import com.mukii.bank.mobile.data.BankRepository
import com.mukii.bank.mobile.data.api.TransactionView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransactionsUiState(
    val items: List<TransactionView> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val nextPage: Int = 0,
    val endReached: Boolean = false,
)

/** Pages through one account's transactions (newest first), one server page at a time. */
class TransactionsViewModel(
    private val repository: BankRepository,
    private val accountId: Long,
    private val pageSize: Int = PAGE_SIZE,
) : ViewModel() {

    private val _state = MutableStateFlow(TransactionsUiState())
    val state: StateFlow<TransactionsUiState> = _state.asStateFlow()

    init {
        loadMore()
    }

    /** Loads the next page. Does nothing while a page is loading or after the last one. */
    fun loadMore() {
        val current = _state.value
        if (current.loading || current.endReached) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val page = repository.transactions(accountId, current.nextPage, pageSize)
                _state.update {
                    it.copy(
                        items = it.items + page.content,
                        loading = false,
                        nextPage = page.page + 1,
                        endReached = page.page + 1 >= page.totalPages,
                    )
                }
            } catch (e: AppError) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 20
    }
}
