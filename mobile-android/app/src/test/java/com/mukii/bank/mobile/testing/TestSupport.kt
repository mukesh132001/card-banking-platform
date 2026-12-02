package com.mukii.bank.mobile.testing

import com.mukii.bank.mobile.data.AppError
import com.mukii.bank.mobile.data.BankRepository
import com.mukii.bank.mobile.data.api.AccountSummary
import com.mukii.bank.mobile.data.api.TransactionPage
import com.mukii.bank.mobile.data.api.TransactionView
import com.mukii.bank.mobile.data.auth.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.mockwebserver.MockResponse
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Runs viewModelScope on a test dispatcher. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)

    override fun finished(description: Description) = Dispatchers.resetMain()
}

/** An in-memory [BankRepository] for view model and screen tests. */
class FakeBankRepository : BankRepository {
    private val _session = MutableStateFlow<Session?>(null)
    override val session: StateFlow<Session?> = _session

    var loginError: AppError? = null
    var accountsError: AppError? = null
    var accounts: List<AccountSummary> = emptyList()
    var transactionsError: AppError? = null
    val pages = mutableMapOf<Int, TransactionPage>()
    val requestedPages = mutableListOf<Int>()
    var loggedOut = false

    override suspend fun login(email: String, password: String) {
        loginError?.let { throw it }
        _session.value = Session("access-token", "refresh-token")
    }

    override suspend fun accounts(): List<AccountSummary> {
        accountsError?.let { throw it }
        return accounts
    }

    override suspend fun transactions(accountId: Long, page: Int, size: Int): TransactionPage {
        requestedPages += page
        transactionsError?.let { throw it }
        return pages[page] ?: TransactionPage(emptyList(), page, size, totalElements = 0, totalPages = 0)
    }

    override fun logout() {
        loggedOut = true
        _session.value = null
    }
}

object Fixtures {

    fun account(id: Long = 1, balance: String = "5309.01", type: String = "CHECKING", status: String = "ACTIVE") =
        AccountSummary(
            id = id,
            maskedNumber = "****4821",
            type = type,
            currency = "USD",
            balance = balance,
            status = status,
            openedAt = "2024-01-15T09:00:00Z",
        )

    fun transaction(id: Long, signedAmount: String, merchant: String) = TransactionView(
        id = id,
        postedAt = "2026-11-02T14:23:00Z",
        direction = if (signedAmount.startsWith("-")) "DEBIT" else "CREDIT",
        amount = signedAmount.removePrefix("-"),
        signedAmount = signedAmount,
        description = merchant,
        merchant = merchant,
    )

    fun page(page: Int, totalPages: Int, vararg items: TransactionView) = TransactionPage(
        content = items.toList(),
        page = page,
        size = items.size,
        totalElements = 0,
        totalPages = totalPages,
    )
}

/** Canned account-service responses for MockWebServer. */
object Responses {

    fun json(body: String, code: Int = 200): MockResponse = MockResponse()
        .setResponseCode(code)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    fun tokens(access: String, refresh: String): MockResponse = json(
        buildJsonObject {
            put("accessToken", access)
            put("tokenType", "Bearer")
            put("expiresIn", 900)
            put("refreshToken", refresh)
        }.toString(),
    )

    /** An RFC 7807 error, the way account-service's ApiExceptionHandler writes them. */
    fun problem(status: Int, title: String, detail: String? = null): MockResponse = MockResponse()
        .setResponseCode(status)
        .setHeader("Content-Type", "application/problem+json")
        .setBody(
            buildJsonObject {
                put("title", title)
                put("status", status)
                if (detail != null) put("detail", detail)
            }.toString(),
        )

    const val ONE_ACCOUNT =
        """[{"id":1,"maskedNumber":"****4821","type":"CHECKING","currency":"USD","balance":"5309.01","status":"ACTIVE","openedAt":"2024-01-15T09:00:00Z"}]"""
}
