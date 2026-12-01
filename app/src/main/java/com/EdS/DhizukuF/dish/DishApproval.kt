package com.EdS.DhizukuF.dish

import android.os.SystemClock
import java.util.concurrent.ConcurrentHashMap
import java.util.UUID

/**
 * In-process mailbox: RequestPermissionActivity publishes the user's decision here,
 * DishEngine reads it (both live in the Dhizuku process).
 */
object DishApproval {
    const val EXTRA_INTERNAL_REQUEST_TOKEN = "com.EdS.DhizukuF.extra.INTERNAL_REQUEST_TOKEN"
    val results = ConcurrentHashMap<Int, Boolean>()

    private data class InternalRequestToken(val uid: Int, val expiresAt: Long)

    private const val INTERNAL_TOKEN_LIFETIME_MS = 2 * 60 * 1000L
    private val internalRequestTokens = ConcurrentHashMap<String, InternalRequestToken>()

    fun createInternalRequestToken(uid: Int): String {
        val now = SystemClock.elapsedRealtime()
        internalRequestTokens.entries.removeAll { it.value.expiresAt <= now }
        val token = UUID.randomUUID().toString()
        internalRequestTokens[token] = InternalRequestToken(uid, now + INTERNAL_TOKEN_LIFETIME_MS)
        return token
    }

    fun consumeInternalRequestToken(uid: Int, token: String?): Boolean {
        if (token.isNullOrBlank()) return false
        val request = internalRequestTokens.remove(token) ?: return false
        return request.uid == uid && request.expiresAt > SystemClock.elapsedRealtime()
    }

    fun cancelInternalRequestToken(token: String) {
        internalRequestTokens.remove(token)
    }
}
