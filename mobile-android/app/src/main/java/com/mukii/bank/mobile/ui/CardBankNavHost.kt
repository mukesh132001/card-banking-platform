package com.mukii.bank.mobile.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mukii.bank.mobile.BuildConfig
import com.mukii.bank.mobile.data.BankRepository
import com.mukii.bank.mobile.data.api.AccountSummary
import com.mukii.bank.mobile.ui.accounts.AccountsScreen
import com.mukii.bank.mobile.ui.accounts.AccountsViewModel
import com.mukii.bank.mobile.ui.login.LoginScreen
import com.mukii.bank.mobile.ui.login.LoginViewModel
import com.mukii.bank.mobile.ui.transactions.TransactionsScreen
import com.mukii.bank.mobile.ui.transactions.TransactionsViewModel

private object Routes {
    const val LOGIN = "login"
    const val ACCOUNTS = "accounts"
    const val TRANSACTIONS = "transactions/{accountId}?currency={currency}&name={name}"

    fun transactions(account: AccountSummary): String {
        val name = "${Labels.accountType(account.type)} ${account.maskedNumber}"
        return "transactions/${account.id}?currency=${Uri.encode(account.currency)}&name=${Uri.encode(name)}"
    }
}

@Composable
fun CardBankNavHost(repository: BankRepository) {
    val navController = rememberNavController()
    val session by repository.session.collectAsStateWithLifecycle()

    // When the session ends (log out, or a refresh the server rejected), go back to the login screen.
    LaunchedEffect(session) {
        val onLogin = navController.currentDestination?.route == Routes.LOGIN
        if (session == null && navController.currentDestination != null && !onLogin) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            val viewModel: LoginViewModel = viewModel(factory = viewModelFactory { initializer { LoginViewModel(repository) } })
            val state by viewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(state.signedIn) {
                if (state.signedIn) {
                    viewModel.onSignedInHandled()
                    navController.navigate(Routes.ACCOUNTS) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            }
            LoginScreen(
                state = state,
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onSubmit = viewModel::submit,
                onFillDemoLogin = if (BuildConfig.DEBUG) viewModel::fillDemoLogin else null,
            )
        }

        composable(Routes.ACCOUNTS) {
            val viewModel: AccountsViewModel = viewModel(factory = viewModelFactory { initializer { AccountsViewModel(repository) } })
            val state by viewModel.state.collectAsStateWithLifecycle()
            AccountsScreen(
                state = state,
                onAccountClick = { account -> navController.navigate(Routes.transactions(account)) },
                onRetry = viewModel::load,
                onLogout = viewModel::logout,
            )
        }

        composable(
            route = Routes.TRANSACTIONS,
            arguments = listOf(
                navArgument("accountId") { type = NavType.LongType },
                navArgument("currency") {
                    type = NavType.StringType
                    defaultValue = "USD"
                },
                navArgument("name") {
                    type = NavType.StringType
                    defaultValue = "Transactions"
                },
            ),
        ) { entry ->
            val arguments = entry.arguments ?: return@composable
            val accountId = arguments.getLong("accountId")
            val currency = arguments.getString("currency") ?: "USD"
            val name = arguments.getString("name") ?: "Transactions"
            val viewModel: TransactionsViewModel =
                viewModel(factory = viewModelFactory { initializer { TransactionsViewModel(repository, accountId) } })
            val state by viewModel.state.collectAsStateWithLifecycle()
            TransactionsScreen(
                title = name,
                currency = currency,
                state = state,
                onLoadMore = viewModel::loadMore,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
