package com.mukii.bank.mobile.ui.transactions

import com.mukii.bank.mobile.data.AppError
import com.mukii.bank.mobile.testing.FakeBankRepository
import com.mukii.bank.mobile.testing.Fixtures
import com.mukii.bank.mobile.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TransactionsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeBankRepository().apply {
        pages[0] = Fixtures.page(0, totalPages = 2, Fixtures.transaction(1, "-12.50", "Coffee Corner"), Fixtures.transaction(2, "1000.00", "Payroll"))
        pages[1] = Fixtures.page(1, totalPages = 2, Fixtures.transaction(3, "-60.00", "Grocer"))
    }

    @Test
    fun `loads the first page when it starts`() {
        val state = TransactionsViewModel(repository, accountId = 7, pageSize = 2).state.value

        assertEquals(listOf(1L, 2L), state.items.map { it.id })
        assertEquals(1, state.nextPage)
        assertFalse(state.endReached)
    }

    @Test
    fun `appends the next page and stops after the last one`() {
        val viewModel = TransactionsViewModel(repository, accountId = 7, pageSize = 2)

        viewModel.loadMore()
        viewModel.loadMore() // past the end: no request

        val state = viewModel.state.value
        assertEquals(listOf(1L, 2L, 3L), state.items.map { it.id })
        assertTrue(state.endReached)
        assertEquals(listOf(0, 1), repository.requestedPages)
    }

    @Test
    fun `an empty account is the end straight away`() {
        repository.pages.clear()

        val state = TransactionsViewModel(repository, accountId = 7).state.value

        assertTrue(state.items.isEmpty())
        assertTrue(state.endReached)
    }

    @Test
    fun `a failed page keeps what was loaded and can be retried`() {
        val viewModel = TransactionsViewModel(repository, accountId = 7, pageSize = 2)
        repository.transactionsError = AppError.Network()

        viewModel.loadMore()
        assertEquals(2, viewModel.state.value.items.size)
        assertEquals(AppError.Network().message, viewModel.state.value.error)

        repository.transactionsError = null
        viewModel.loadMore()

        assertNull(viewModel.state.value.error)
        assertEquals(3, viewModel.state.value.items.size)
        assertEquals(listOf(0, 1, 1), repository.requestedPages)
    }
}
