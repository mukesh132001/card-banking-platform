package com.mukii.bank.mobile.ui.transactions

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mukii.bank.mobile.testing.Fixtures
import com.mukii.bank.mobile.ui.theme.CardBankTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TransactionsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val twoTransactions = listOf(
        Fixtures.transaction(1, "-12.50", "Coffee Corner"),
        Fixtures.transaction(2, "1000.00", "Payroll"),
    )

    @Test
    fun showsSignedAmountsAndAsksForTheNextPageAtTheEnd() {
        var loadMoreCalls = 0
        compose.setContent {
            CardBankTheme {
                TransactionsScreen(
                    title = "Checking ****4821",
                    currency = "USD",
                    state = TransactionsUiState(items = twoTransactions, nextPage = 1),
                    onLoadMore = { loadMoreCalls++ },
                    onBack = {},
                )
            }
        }

        compose.onNodeWithText("Coffee Corner").assertIsDisplayed()
        compose.onNodeWithText("-$12.50").assertIsDisplayed()
        compose.onNodeWithText("+$1,000.00").assertIsDisplayed()
        compose.waitForIdle()
        assertTrue("the end of a short list is visible, so it should ask for more", loadMoreCalls >= 1)
    }

    @Test
    fun doesNotAskForMoreAfterTheLastPage() {
        var loadMoreCalls = 0
        compose.setContent {
            CardBankTheme {
                TransactionsScreen(
                    title = "Checking ****4821",
                    currency = "USD",
                    state = TransactionsUiState(items = twoTransactions, nextPage = 1, endReached = true),
                    onLoadMore = { loadMoreCalls++ },
                    onBack = {},
                )
            }
        }

        compose.onNodeWithText("That's everything.").assertIsDisplayed()
        assertEquals(0, loadMoreCalls)
    }

    @Test
    fun saysSoWhenThereAreNoTransactions() {
        compose.setContent {
            CardBankTheme {
                TransactionsScreen(
                    title = "Savings ****1234",
                    currency = "USD",
                    state = TransactionsUiState(endReached = true),
                    onLoadMore = {},
                    onBack = {},
                )
            }
        }

        compose.onNodeWithText("No transactions yet.").assertIsDisplayed()
    }
}
