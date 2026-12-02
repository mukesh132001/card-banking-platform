package com.mukii.bank.mobile.ui.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mukii.bank.mobile.ui.theme.CardBankTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Compose UI tests. Robolectric runs them on the JVM, so CI needs no emulator. */
@RunWith(AndroidJUnit4::class)
class LoginScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun logInIsEnabledOnlyOnceBothFieldsAreFilledIn() {
        compose.setContent {
            var state by remember { mutableStateOf(LoginUiState()) }
            CardBankTheme {
                LoginScreen(
                    state = state,
                    onEmailChange = { state = state.copy(email = it) },
                    onPasswordChange = { state = state.copy(password = it) },
                    onSubmit = {},
                    onFillDemoLogin = null,
                )
            }
        }

        compose.onNodeWithText("Log in").assertIsNotEnabled()
        compose.onNodeWithText("Email").performTextInput("alex.morgan@example.com")
        compose.onNodeWithText("Log in").assertIsNotEnabled()
        compose.onNodeWithText("Password").performTextInput("alex-demo-password")
        compose.onNodeWithText("Log in").assertIsEnabled()
    }

    @Test
    fun tappingLogInSubmits() {
        var submits = 0
        compose.setContent {
            CardBankTheme {
                LoginScreen(
                    state = LoginUiState(email = "alex.morgan@example.com", password = "alex-demo-password"),
                    onEmailChange = {},
                    onPasswordChange = {},
                    onSubmit = { submits++ },
                    onFillDemoLogin = null,
                )
            }
        }

        compose.onNodeWithText("Log in").performClick()

        assertEquals(1, submits)
    }

    @Test
    fun showsTheServersErrorMessage() {
        compose.setContent {
            CardBankTheme {
                LoginScreen(
                    state = LoginUiState(email = "alex.morgan@example.com", password = "x", error = "Invalid email or password"),
                    onEmailChange = {},
                    onPasswordChange = {},
                    onSubmit = {},
                    onFillDemoLogin = null,
                )
            }
        }

        compose.onNodeWithText("Invalid email or password").assertIsDisplayed()
    }

    @Test
    fun demoLoginButtonFillsTheForm() {
        var filled = false
        compose.setContent {
            CardBankTheme {
                LoginScreen(
                    state = LoginUiState(),
                    onEmailChange = {},
                    onPasswordChange = {},
                    onSubmit = {},
                    onFillDemoLogin = { filled = true },
                )
            }
        }

        compose.onNodeWithText("Use demo login").performClick()

        assertTrue(filled)
    }
}
