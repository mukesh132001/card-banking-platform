package com.mukii.bank.mobile.data

import com.mukii.bank.mobile.data.api.TokenResponse
import com.mukii.bank.mobile.data.auth.SessionManager
import com.mukii.bank.mobile.testing.Responses
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RemoteBankRepositoryTest {

    private val server = MockWebServer()
    private lateinit var sessions: SessionManager
    private lateinit var repository: RemoteBankRepository

    @Before
    fun setUp() {
        server.start()
        repository = repositoryFor(server.url("/"))
    }

    @After
    fun tearDown() = server.shutdown()

    private fun repositoryFor(baseUrl: HttpUrl): RemoteBankRepository {
        val client = OkHttpClient.Builder().connectTimeout(2, TimeUnit.SECONDS).build()
        val authApi = Network.authApi(baseUrl, client)
        sessions = SessionManager(authApi)
        val bankApi = Network.bankApi(baseUrl, Network.bankClient(client, sessions, baseUrl))
        return RemoteBankRepository(authApi, bankApi, sessions, ErrorMapper(Network.json), CoroutineScope(Dispatchers.IO))
    }

    private suspend fun failureOf(block: suspend () -> Unit): Throwable? =
        try {
            block()
            null
        } catch (e: Throwable) {
            e
        }

    @Test
    fun `a customer login stores the session`() = runTest {
        server.enqueue(Responses.tokens(access = "access-1", refresh = "refresh-1"))
        server.enqueue(Responses.json("""{"userId":1,"email":"alex.morgan@example.com","role":"CUSTOMER","customerId":1}"""))

        repository.login("  alex.morgan@example.com ", "alex-demo-password")

        assertEquals("access-1", sessions.accessToken())
        val login = server.takeRequest()
        assertEquals("/api/auth/login", login.path)
        assertTrue("email is trimmed", login.body.readUtf8().contains("\"alex.morgan@example.com\""))
    }

    @Test
    fun `a wrong password shows the server's message and leaves you signed out`() = runTest {
        server.enqueue(Responses.problem(401, "Login failed", "Invalid email or password"))

        val error = failureOf { repository.login("alex.morgan@example.com", "wrong-password") }

        assertTrue(error is AppError.Http)
        assertEquals("Invalid email or password", error?.message)
        assertNull(sessions.session.value)
    }

    @Test
    fun `a locked login shows when to try again`() = runTest {
        val detail = "Too many failed login attempts. Try again after 2026-11-30T15:00Z."
        server.enqueue(Responses.problem(423, "Account locked", detail))

        val error = failureOf { repository.login("alex.morgan@example.com", "wrong-password") }

        assertEquals(423, (error as AppError.Http).status)
        assertEquals(detail, error.message)
    }

    @Test
    fun `an admin login is turned away and its refresh token revoked`() = runTest {
        server.enqueue(Responses.tokens(access = "admin-access", refresh = "admin-refresh"))
        server.enqueue(Responses.json("""{"userId":3,"email":"admin@example.com","role":"ADMIN","customerId":null}"""))
        server.enqueue(MockResponse().setResponseCode(204))

        val error = failureOf { repository.login("admin@example.com", "admin-demo-password") }

        assertTrue(error is AppError.NotACustomer)
        assertNull(sessions.session.value)
        server.takeRequest() // login
        server.takeRequest() // me
        val revoke = server.takeRequest(5, TimeUnit.SECONDS)
        assertNotNull("logout should revoke the refresh token", revoke)
        assertEquals("/api/auth/logout", revoke!!.path)
        assertTrue(revoke.body.readUtf8().contains("admin-refresh"))
    }

    @Test
    fun `when the refresh token is rejected too, the session is over`() = runTest {
        sessions.store(TokenResponse(accessToken = "expired", refreshToken = "revoked"))
        server.enqueue(Responses.problem(401, "Unauthorized"))
        server.enqueue(Responses.problem(401, "Invalid refresh token", "Refresh token is invalid or expired. Please log in again."))

        val error = failureOf { repository.accounts() }

        assertTrue(error is AppError.SessionExpired)
        assertNull(sessions.session.value)
    }

    @Test
    fun `a server error uses the problem detail text`() = runTest {
        sessions.store(TokenResponse(accessToken = "access-1", refreshToken = "refresh-1"))
        server.enqueue(Responses.problem(500, "Internal error", "Something went wrong on our side. Please try again."))

        val error = failureOf { repository.accounts() }

        assertEquals(500, (error as AppError.Http).status)
        assertEquals("Something went wrong on our side. Please try again.", error.message)
    }

    @Test
    fun `no connection becomes a friendly network error`() = runTest {
        val offline = repositoryFor("http://127.0.0.1:1/".toHttpUrl()) // nothing listens on port 1
        sessions.store(TokenResponse(accessToken = "access-1", refreshToken = "refresh-1"))

        val error = failureOf { offline.accounts() }

        assertTrue(error is AppError.Network)
    }

    @Test
    fun `logout signs out right away and revokes the token`() = runTest {
        sessions.store(TokenResponse(accessToken = "access-1", refreshToken = "refresh-1"))
        server.enqueue(MockResponse().setResponseCode(204))

        repository.logout()

        assertNull(sessions.session.value)
        val revoke = server.takeRequest(5, TimeUnit.SECONDS)
        assertEquals("/api/auth/logout", revoke?.path)
    }
}
