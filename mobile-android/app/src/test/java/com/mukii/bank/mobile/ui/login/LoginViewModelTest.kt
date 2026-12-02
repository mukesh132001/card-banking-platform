package com.mukii.bank.mobile.ui.login

import com.mukii.bank.mobile.data.AppError
import com.mukii.bank.mobile.testing.FakeBankRepository
import com.mukii.bank.mobile.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeBankRepository()

    private fun filledIn() = LoginViewModel(repository).apply {
        onEmailChange("alex.morgan@example.com")
        onPasswordChange("alex-demo-password")
    }

    @Test
    fun `cannot submit until both fields are filled in`() {
        val viewModel = LoginViewModel(repository)
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.onEmailChange("alex.morgan@example.com")
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.onPasswordChange("alex-demo-password")
        assertTrue(viewModel.state.value.canSubmit)
    }

    @Test
    fun `a successful login signs in and forgets the password`() {
        val viewModel = filledIn()

        viewModel.submit()

        val state = viewModel.state.value
        assertTrue(state.signedIn)
        assertEquals("", state.password)
        assertFalse(state.loading)
        assertNull(state.error)
    }

    @Test
    fun `a locked login shows the server's message`() {
        val message = "Too many failed login attempts. Try again after 2026-11-30T15:00Z."
        repository.loginError = AppError.Http(423, message)
        val viewModel = filledIn()

        viewModel.submit()

        val state = viewModel.state.value
        assertEquals(message, state.error)
        assertFalse(state.signedIn)
        assertFalse(state.loading)
        assertEquals("the password stays so the user can fix a typo", "alex-demo-password", state.password)
    }

    @Test
    fun `typing again clears the old error`() {
        repository.loginError = AppError.Http(401, "Invalid email or password")
        val viewModel = filledIn()
        viewModel.submit()

        viewModel.onPasswordChange("another-try")

        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `the demo login fills in account-service's demo customer`() {
        val viewModel = LoginViewModel(repository)

        viewModel.fillDemoLogin()

        assertEquals(LoginViewModel.DEMO_EMAIL, viewModel.state.value.email)
        assertTrue(viewModel.state.value.canSubmit)
    }
}
