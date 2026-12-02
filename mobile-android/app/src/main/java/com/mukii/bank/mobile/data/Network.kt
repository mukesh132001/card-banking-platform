package com.mukii.bank.mobile.data

import com.mukii.bank.mobile.data.api.AuthApi
import com.mukii.bank.mobile.data.api.BankApi
import com.mukii.bank.mobile.data.auth.AuthInterceptor
import com.mukii.bank.mobile.data.auth.SessionManager
import com.mukii.bank.mobile.data.auth.TokenAuthenticator
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Builds the API clients. The app and the tests share it, so the tests run the real wiring. */
object Network {

    /** Ignores fields the server adds later, so a newer backend doesn't break an older app. */
    val json: Json = Json { ignoreUnknownKeys = true }

    /** Login, refresh and logout: no access token and no automatic refresh. */
    fun authApi(baseUrl: HttpUrl, client: OkHttpClient): AuthApi =
        retrofit(baseUrl, client).create(AuthApi::class.java)

    /** The client for signed-in calls: adds the access token and refreshes it on a 401. */
    fun bankClient(base: OkHttpClient, session: SessionManager, baseUrl: HttpUrl): OkHttpClient =
        base.newBuilder()
            .addInterceptor(AuthInterceptor(session, baseUrl))
            .authenticator(TokenAuthenticator(session))
            .build()

    fun bankApi(baseUrl: HttpUrl, client: OkHttpClient): BankApi =
        retrofit(baseUrl, client).create(BankApi::class.java)

    private fun retrofit(baseUrl: HttpUrl, client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
}
