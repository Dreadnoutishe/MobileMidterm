package com.example.marscolonymanager.model

import java.time.Instant

internal sealed interface AccountAccess {
    data object Restoring : AccountAccess
    data object Guest : AccountAccess
    data class SignedIn(val userId: String, val expiresAt: Long) : AccountAccess
}

internal data class AccountProfile(
    val id: String,
    val callSign: String,
    val email: String,
    val joinedAt: Instant
)
