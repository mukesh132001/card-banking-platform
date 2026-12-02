package com.mukii.bank.mobile.ui.accounts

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

class AccountsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeBankRepository()

    @Test
    fun `loads the accounts when it starts`() {
        repository.accounts = listOf(Fixtures.account(id = 1), Fixtures.account(id = 2, type = "SAVINGS"))

        val state = AccountsViewModel(repository).state.value

        assertFalse(state.loading)
        assertEquals(listOf(1L, 2L), state.accounts.map { it.id })
        assertNull(state.error)
    }

    @Test
    fun `shows the error and recovers on retry`() {
        repository.accountsError = AppError.Network()
        val viewModel = AccountsViewModel(repository)
        assertEquals("Can't reach the server. Check your connection and try again.", viewModel.state.value.error)

        repository.accountsError = null
        repository.accounts = listOf(Fixtures.account())
        viewModel.load()

        assertNull(viewModel.state.value.error)
        assertEquals(1, viewModel.state.value.accounts.size)
    }

    @Test
    fun `log out ends the session`() {
        val viewModel = AccountsViewModel(repository)

        viewModel.logout()

        assertTrue(repository.loggedOut)
    }
}
