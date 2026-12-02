package com.mukii.bank.mobile.data.api

import kotlinx.serialization.Serializable

// JSON bodies for account-service. Field names match AuthDtos, AccountSummary, TransactionView and PageResponse there.

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class TokenResponse(
    val accessToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long = 0,
    val refreshToken: String,
)

@Serializable
data class MeResponse(
    val userId: Long,
    val email: String,
    val role: String? = null,
    val customerId: Long? = null,
)

/**
 * One of the customer's accounts. Money arrives as an exact decimal string ("5309.01") and stays a string until
 * [com.mukii.bank.mobile.ui.Money] formats it with BigDecimal, so it is never rounded through a Double.
 * Enums (type, status) are kept as strings so a new value on the server can't crash an older app.
 */
@Serializable
data class AccountSummary(
    val id: Long,
    val maskedNumber: String,
    val type: String,
    val currency: String,
    val balance: String,
    val status: String,
    val openedAt: String? = null,
)

@Serializable
data class TransactionView(
    val id: Long,
    val postedAt: String,
    val direction: String,
    val amount: String,
    val signedAmount: String,
    val description: String? = null,
    val merchant: String? = null,
    val category: String? = null,
    val balanceAfter: String? = null,
)

/** PageResponse<TransactionView>: one page of transactions, newest first. */
@Serializable
data class TransactionPage(
    val content: List<TransactionView>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
)

/** RFC 7807 problem detail, which is how account-service reports every error. */
@Serializable
data class ProblemDetail(
    val type: String? = null,
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    val instance: String? = null,
)
