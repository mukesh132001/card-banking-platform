package com.mukii.bank.mobile.data.auth

import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * OkHttp calls this when our API answers 401. It refreshes the tokens once and retries the request with the new
 * access token. If the refresh fails too, it returns null, so the 401 reaches the caller; by then
 * [SessionManager] has already signed the user out.
 */
class TokenAuthenticator(private val session: SessionManager) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request
        if (request.url.encodedPath in AuthInterceptor.PUBLIC_AUTH_PATHS) return null // a failed login is just a failed login
        if (response.priorResponse != null) return null // already retried once with a fresh token
        val rejected = request.header(AuthInterceptor.AUTHORIZATION)?.removePrefix("Bearer ") ?: return null
        val fresh = session.refreshBlocking(rejected) ?: return null
        return request.newBuilder().header(AuthInterceptor.AUTHORIZATION, "Bearer $fresh").build()
    }
}
