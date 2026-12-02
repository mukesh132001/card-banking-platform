package com.mukii.bank.mobile.ui.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mukii.bank.mobile.data.AppError
import com.mukii.bank.mobile.data.BankRepository
import com.mukii.bank.mobile.data.api.AccountSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountsUiState(
    val loading: Boolean = true,
    val accounts: List<AccountSummary> = emptyList(),
    val error: String? = null,
)

class AccountsViewModel(private val repository: BankRepository) : ViewModel() {

    private val _state = MutableStateFlow(AccountsUiState())
    val state: StateFlow<AccountsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val accounts = repository.accounts()
                _state.update { AccountsUiState(loading = false, accounts = accounts) }
            } catch (e: AppError) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun logout() = repository.logout()
}
