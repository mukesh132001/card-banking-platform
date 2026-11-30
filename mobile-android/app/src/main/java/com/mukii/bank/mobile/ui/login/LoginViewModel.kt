package com.mukii.bank.mobile.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mukii.bank.mobile.data.AppError
import com.mukii.bank.mobile.data.BankRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val signedIn: Boolean = false,
) {
    val canSubmit: Boolean get() = email.isNotBlank() && password.isNotEmpty() && !loading
}

class LoginViewModel(private val repository: BankRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null) }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    /** Debug builds only: fills in a demo login that account-service creates at startup. */
    fun fillDemoLogin() = _state.update { it.copy(email = DEMO_EMAIL, password = DEMO_PASSWORD, error = null) }

    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                repository.login(current.email, current.password)
                // Don't keep the password in memory longer than needed.
                _state.update { it.copy(loading = false, password = "", signedIn = true) }
            } catch (e: AppError) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    /** The screen has moved on to the accounts list. */
    fun onSignedInHandled() = _state.update { it.copy(signedIn = false) }

    companion object {
        const val DEMO_EMAIL = "alex.morgan@example.com"
        const val DEMO_PASSWORD = "alex-demo-password"
    }
}
