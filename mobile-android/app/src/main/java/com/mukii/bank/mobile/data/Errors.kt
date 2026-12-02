package com.mukii.bank.mobile.data

import com.mukii.bank.mobile.data.api.ProblemDetail
import java.io.IOException
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/** A failure the screens can show as-is. */
sealed class AppError(message: String) : Exception(message) {

    /** The server answered with an error. The message is the problem detail's text when there is one. */
    class Http(val status: Int, message: String) : AppError(message)

    /** The server couldn't be reached at all. */
    class Network : AppError("Can't reach the server. Check your connection and try again.")

    /** The refresh token was rejected, so the user has to log in again. */
    class SessionExpired : AppError("Your session has expired. Please log in again.")

    /** An admin login. The app is for customers; admins use the web portal. */
    class NotACustomer : AppError("This app is for customers. Admins can sign in on the web portal.")
}

/** Turns Retrofit and OkHttp failures into [AppError]s, using the server's own wording when it sent some. */
class ErrorMapper(private val json: Json) {

    fun map(t: Throwable): AppError = when (t) {
        is AppError -> t
        is HttpException -> fromHttp(t.code(), t.response()?.errorBody()?.string())
        is IOException -> AppError.Network()
        else -> AppError.Http(-1, "Something went wrong. Please try again.")
    }

    fun fromHttp(status: Int, body: String?): AppError {
        val problem = body
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { json.decodeFromString(ProblemDetail.serializer(), it) }.getOrNull() }
        val message = problem?.detail ?: problem?.title ?: defaultMessage(status)
        return AppError.Http(status, message)
    }

    private fun defaultMessage(status: Int): String = when (status) {
        401 -> "Please log in again."
        403 -> "You don't have access to that."
        404 -> "Not found."
        in 500..599 -> "Something went wrong on our side. Please try again."
        else -> "The request failed ($status)."
    }
}
