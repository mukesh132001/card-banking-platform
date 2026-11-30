package com.mukii.bank.mobile

import com.mukii.bank.mobile.data.BankRepository
import com.mukii.bank.mobile.data.ErrorMapper
import com.mukii.bank.mobile.data.Network
import com.mukii.bank.mobile.data.RemoteBankRepository
import com.mukii.bank.mobile.data.auth.SessionManager
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient

/** Wires the app together by hand. With one repository and three screens, a DI framework would add more than it saves. */
class AppContainer(apiBaseUrl: String) {

    private val baseUrl = apiBaseUrl.toHttpUrl()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val authApi = Network.authApi(baseUrl, httpClient)
    private val sessionManager = SessionManager(authApi)
    private val bankApi = Network.bankApi(baseUrl, Network.bankClient(httpClient, sessionManager, baseUrl))

    val repository: BankRepository =
        RemoteBankRepository(authApi, bankApi, sessionManager, ErrorMapper(Network.json), appScope)
}
