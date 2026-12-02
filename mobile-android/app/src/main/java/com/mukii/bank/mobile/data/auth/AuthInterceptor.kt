package com.mukii.bank.mobile.data.auth

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds "Authorization: Bearer <access token>" to calls to our own API. It never sends the token to the public
 * auth endpoints or to any other host, so it can't leak through a redirect or a third-party URL.
 */
class AuthInterceptor(
    private val session: SessionManager,
    private val apiBaseUrl: HttpUrl,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = session.accessToken()
        if (token == null || request.header(AUTHORIZATION) != null || !shouldAuthorize(request.url, apiBaseUrl)) {
            return chain.proceed(request)
        }
        return chain.proceed(request.newBuilder().header(AUTHORIZATION, "Bearer $token").build())
    }

    companion object {
        const val AUTHORIZATION = "Authorization"

        /** Public endpoints: they never need the access token, so they never get it. */
        val PUBLIC_AUTH_PATHS = setOf("/api/auth/login", "/api/auth/signup", "/api/auth/refresh", "/api/auth/logout")

        fun shouldAuthorize(url: HttpUrl, apiBaseUrl: HttpUrl): Boolean =
            url.scheme == apiBaseUrl.scheme &&
                url.host == apiBaseUrl.host &&
                url.port == apiBaseUrl.port &&
                url.encodedPath.startsWith("/api/") &&
                url.encodedPath !in PUBLIC_AUTH_PATHS
    }
}
