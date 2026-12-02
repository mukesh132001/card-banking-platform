package com.mukii.bank.mobile.data.auth

import com.mukii.bank.mobile.data.Network
import com.mukii.bank.mobile.data.api.BankApi
import com.mukii.bank.mobile.data.api.TokenResponse
import com.mukii.bank.mobile.testing.Responses
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

/** The real OkHttp wiring (interceptor + authenticator) against a fake account-service. */
class TokenRefreshTest {

    private val server = MockWebServer()
    private lateinit var session: SessionManager
    private lateinit var bankApi: BankApi

    @Before
    fun setUp() {
        server.start()
        val baseUrl = server.url("/")
        val client = OkHttpClient()
        session = SessionManager(Network.authApi(baseUrl, client))
        bankApi = Network.bankApi(baseUrl, Network.bankClient(client, session, baseUrl))
    }

    @After
    fun tearDown() = server.shutdown()

    private fun signIn(access: String = "access-1", refresh: String = "refresh-1") =
        session.store(TokenResponse(accessToken = access, refreshToken = refresh))

    @Test
    fun `adds the bearer token to API calls`() = runTest {
        signIn()
        server.enqueue(Responses.json("[]"))

        bankApi.accounts()

        assertEquals("Bearer access-1", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `on a 401 it refreshes once and retries with the new token`() = runTest {
        signIn(access = "expired", refresh = "refresh-1")
        server.enqueue(Responses.problem(401, "Unauthorized"))
        server.enqueue(Responses.tokens(access = "fresh", refresh = "refresh-2"))
        server.enqueue(Responses.json(Responses.ONE_ACCOUNT))

        val accounts = bankApi.accounts()

        assertEquals(1, accounts.size)
        assertEquals("Bearer expired", server.takeRequest().getHeader("Authorization"))
        val refresh = server.takeRequest()
        assertEquals("/api/auth/refresh", refresh.path)
        assertTrue(refresh.body.readUtf8().contains("refresh-1"))
        assertNull("the refresh call must not carry the old access token", refresh.getHeader("Authorization"))
        assertEquals("Bearer fresh", server.takeRequest().getHeader("Authorization"))
        assertEquals("refresh-2", session.refreshToken())
    }

    @Test
    fun `signs out when the refresh token is rejected too`() = runTest {
        signIn()
        server.enqueue(Responses.problem(401, "Unauthorized"))
        server.enqueue(Responses.problem(401, "Invalid refresh token", "Refresh token is invalid or expired. Please log in again."))

        val error = runCatching { bankApi.accounts() }.exceptionOrNull()

        assertTrue(error is HttpException && error.code() == 401)
        assertNull(session.session.value)
        assertEquals("no retry after a failed refresh", 2, server.requestCount)
    }

    @Test
    fun `keeps the session when the refresh fails because the server is down`() = runTest {
        signIn()
        server.enqueue(Responses.problem(401, "Unauthorized"))
        server.enqueue(Responses.problem(503, "Service unavailable"))

        runCatching { bankApi.accounts() }

        assertEquals("refresh-1", session.refreshToken())
    }

    @Test
    fun `several 401s at once share a single refresh`() {
        signIn(access = "expired", refresh = "refresh-1")
        val refreshCalls = AtomicInteger()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when {
                request.path == "/api/auth/refresh" -> {
                    refreshCalls.incrementAndGet()
                    Thread.sleep(200) // hold the refresh open so the other requests pile up behind it
                    Responses.tokens(access = "fresh", refresh = "refresh-2")
                }
                request.getHeader("Authorization") == "Bearer fresh" -> Responses.json("[]")
                else -> Responses.problem(401, "Unauthorized")
            }
        }

        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(4)
        val results = (1..4).map {
            pool.submit(
                Callable {
                    start.await()
                    runBlocking { bankApi.accounts().size }
                },
            )
        }
        start.countDown()
        results.forEach { assertEquals(0, it.get(10, TimeUnit.SECONDS)) }
        pool.shutdown()

        assertEquals(1, refreshCalls.get())
    }
}
