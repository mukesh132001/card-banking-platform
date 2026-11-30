package com.mukii.bank.mobile.data.auth

import com.mukii.bank.mobile.data.api.AuthApi
import com.mukii.bank.mobile.data.api.RefreshRequest
import com.mukii.bank.mobile.data.api.TokenResponse
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The signed-in user's tokens. */
data class Session(val accessToken: String, val refreshToken: String)

/**
 * Holds the tokens and swaps them for new ones when the access token expires.
 *
 * - Both tokens live in memory only, so closing the app signs you out. Keeping the refresh token across restarts
 *   needs Android Keystore-backed storage; that is the next step (see README).
 * - [refreshBlocking] is single-flight. If several requests get a 401 at the same time, one refresh call goes out
 *   and the rest reuse its result. Each refresh token works only once on the server, and reusing one revokes the
 *   user's whole session, so a second refresh would sign the user out.
 */
class SessionManager(private val authApi: AuthApi) {

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    private val refreshLock = Any()

    fun accessToken(): String? = _session.value?.accessToken

    fun refreshToken(): String? = _session.value?.refreshToken

    fun store(tokens: TokenResponse) {
        _session.value = Session(tokens.accessToken, tokens.refreshToken)
    }

    fun clear() {
        _session.value = null
    }

    /**
     * Returns a fresh access token after [rejectedToken] got a 401, or null if the user has to log in again.
     * Called on OkHttp's thread, so it blocks.
     */
    fun refreshBlocking(rejectedToken: String): String? = synchronized(refreshLock) {
        val current = _session.value ?: return null
        if (current.accessToken != rejectedToken) {
            // Another request refreshed while this one waited for the lock: use its token.
            return current.accessToken
        }
        val response = try {
            authApi.refresh(RefreshRequest(current.refreshToken)).execute()
        } catch (e: IOException) {
            return null // offline: keep the session so the user can try again
        }
        val tokens = response.body()
        if (!response.isSuccessful || tokens == null) {
            if (response.code() in 400..499) {
                clear() // expired, revoked or reused: the session is over
            }
            return null
        }
        store(tokens)
        tokens.accessToken
    }
}
