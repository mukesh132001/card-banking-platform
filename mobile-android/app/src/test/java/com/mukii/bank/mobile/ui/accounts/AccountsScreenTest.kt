package com.mukii.bank.mobile.ui.accounts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mukii.bank.mobile.data.api.AccountSummary
import com.mukii.bank.mobile.testing.Fixtures
import com.mukii.bank.mobile.ui.theme.CardBankTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsEachAccountWithItsBalanceAndOpensItOnTap() {
        val checking = Fixtures.account(id = 1, balance = "5309.01")
        var opened: AccountSummary? = null
        compose.setContent {
            CardBankTheme {
                AccountsScreen(
                    state = AccountsUiState(loading = false, accounts = listOf(checking)),
                    onAccountClick = { opened = it },
                    onRetry = {},
                    onLogout = {},
                )
            }
        }

        compose.onNodeWithText("$5,309.01").assertIsDisplayed()
        compose.onNodeWithText("Checking").performClick()

        assertEquals(checking, opened)
    }

    @Test
    fun flagsAFrozenAccount() {
        compose.setContent {
            CardBankTheme {
                AccountsScreen(
                    state = AccountsUiState(loading = false, accounts = listOf(Fixtures.account(status = "FROZEN"))),
                    onAccountClick = {},
                    onRetry = {},
                    onLogout = {},
                )
            }
        }

        compose.onNodeWithText("Frozen").assertIsDisplayed()
    }

    @Test
    fun anErrorOffersARetry() {
        var retries = 0
        compose.setContent {
            CardBankTheme {
                AccountsScreen(
                    state = AccountsUiState(loading = false, error = "Can't reach the server. Check your connection and try again."),
                    onAccountClick = {},
                    onRetry = { retries++ },
                    onLogout = {},
                )
            }
        }

        compose.onNodeWithText("Try again").performClick()

        assertEquals(1, retries)
    }

    @Test
    fun logOutIsOneTapAway() {
        var loggedOut = false
        compose.setContent {
            CardBankTheme {
                AccountsScreen(
                    state = AccountsUiState(loading = false, accounts = listOf(Fixtures.account())),
                    onAccountClick = {},
                    onRetry = {},
                    onLogout = { loggedOut = true },
                )
            }
        }

        compose.onNodeWithText("Log out").performClick()

        assertTrue(loggedOut)
    }
}
