package com.mukii.bank.mobile.data.auth

import com.mukii.bank.mobile.data.auth.AuthInterceptor.Companion.shouldAuthorize
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthInterceptorTest {

    private val api = "http://10.0.2.2:8080/".toHttpUrl()

    @Test
    fun `sends the token to our own API, including who-am-I`() {
        assertTrue(shouldAuthorize("http://10.0.2.2:8080/api/accounts".toHttpUrl(), api))
        assertTrue(shouldAuthorize("http://10.0.2.2:8080/api/accounts/7/transactions?page=0".toHttpUrl(), api))
        assertTrue(shouldAuthorize("http://10.0.2.2:8080/api/auth/me".toHttpUrl(), api))
    }

    @Test
    fun `never sends it to the public auth endpoints`() {
        for (endpoint in listOf("login", "signup", "refresh", "logout")) {
            assertFalse(endpoint, shouldAuthorize("http://10.0.2.2:8080/api/auth/$endpoint".toHttpUrl(), api))
        }
    }

    @Test
    fun `never sends it to another host, port or scheme`() {
        assertFalse(shouldAuthorize("https://evil.example.com/api/accounts".toHttpUrl(), api))
        assertFalse(shouldAuthorize("http://10.0.2.2:9090/api/accounts".toHttpUrl(), api))
        assertFalse(shouldAuthorize("https://10.0.2.2:8080/api/accounts".toHttpUrl(), api))
    }

    @Test
    fun `only sends it to the API, not other paths on the same server`() {
        assertFalse(shouldAuthorize("http://10.0.2.2:8080/actuator/health".toHttpUrl(), api))
    }
}
