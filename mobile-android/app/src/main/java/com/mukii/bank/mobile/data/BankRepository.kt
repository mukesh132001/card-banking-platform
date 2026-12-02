package com.mukii.bank.mobile.data

import com.mukii.bank.mobile.data.api.AccountSummary
import com.mukii.bank.mobile.data.api.AuthApi
import com.mukii.bank.mobile.data.api.BankApi
import com.mukii.bank.mobile.data.api.LoginRequest
import com.mukii.bank.mobile.data.api.RefreshRequest
import com.mukii.bank.mobile.data.api.TransactionPage
import com.mukii.bank.mobile.data.auth.Session
import com.mukii.bank.mobile.data.auth.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** What the screens need from the backend. Every failure is thrown as an [AppError]. */
interface BankRepository {
    val session: StateFlow<Session?>

    suspend fun login(email: String, password: String)

    suspend fun accounts(): List<AccountSummary>

    suspend fun transactions(accountId: Long, page: Int, size: Int): TransactionPage

    fun logout()
}

class RemoteBankRepository(
    private val authApi: AuthApi,
    private val bankApi: BankApi,
    private val sessions: SessionManager,
    private val errors: ErrorMapper,
    /** Outlives the screens, so a logout's revoke call isn't cancelled when the screen closes. */
    private val scope: CoroutineScope,
) : BankRepository {

    override val session: StateFlow<Session?> = sessions.session

    override suspend fun login(email: String, password: String) {
        val tokens = publicCall { authApi.login(LoginRequest(email.trim(), password)) }
        sessions.store(tokens)
        val me = try {
            signedInCall { bankApi.me() }
        } catch (e: AppError) {
            sessions.clear()
            throw e
        }
        if (me.role != CUSTOMER_ROLE) {
            logout()
            throw AppError.NotACustomer()
        }
    }

    override suspend fun accounts(): List<AccountSummary> = signedInCall { bankApi.accounts() }

    override suspend fun transactions(accountId: Long, page: Int, size: Int): TransactionPage =
        signedInCall { bankApi.transactions(accountId, page, size) }

    /** Signs out right away, then revokes the refresh token on the server in the background. */
    override fun logout() {
        val refreshToken = sessions.refreshToken()
        sessions.clear()
        if (refreshToken != null) {
            scope.launch {
                // If this fails, the local session is already gone and the token expires on its own.
                runCatching { authApi.logout(RefreshRequest(refreshToken)) }
            }
        }
    }

    private suspend fun <T> publicCall(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw errors.map(e)
    }

    /** Like [publicCall], but a 401 after the session was cleared means the refresh failed: log in again. */
    private suspend fun <T> signedInCall(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val error = errors.map(e)
        val sessionOver = error is AppError.Http && error.status == 401 && sessions.session.value == null
        throw if (sessionOver) AppError.SessionExpired() else error
    }

    companion object {
        const val CUSTOMER_ROLE = "CUSTOMER"
    }
}
