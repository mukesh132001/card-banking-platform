package com.mukii.bank.mobile.data.api

import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** The public auth endpoints. Called on a client that never attaches an access token. */
interface AuthApi {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): TokenResponse

    /** Blocking on purpose: OkHttp's Authenticator calls it from its own background thread. */
    @POST("api/auth/refresh")
    fun refresh(@Body body: RefreshRequest): Call<TokenResponse>

    @POST("api/auth/logout")
    suspend fun logout(@Body body: RefreshRequest): Response<Unit>
}

/** Endpoints that need the signed-in customer's access token. */
interface BankApi {

    @GET("api/auth/me")
    suspend fun me(): MeResponse

    @GET("api/accounts")
    suspend fun accounts(): List<AccountSummary>

    @GET("api/accounts/{accountId}/transactions")
    suspend fun transactions(
        @Path("accountId") accountId: Long,
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): TransactionPage
}
