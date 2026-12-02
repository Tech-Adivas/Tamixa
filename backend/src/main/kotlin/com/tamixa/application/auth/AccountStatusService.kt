package com.tamixa.application.auth

import com.tamixa.application.port.ParentRepositoryPort
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

/**
 * Whether an access token may still act for its account (S-02d/S-02e, 2026-12-02). Checked on every authenticated
 * request by the JWT filter, independent of Redis revocation (which fails open when Redis is down):
 *
 * - the account still exists (deleted accounts and changed emails stop working),
 * - it is not suspended,
 * - its current role is the role the token was issued with (demoted or promoted users must sign in again).
 *
 * Lookups are cached per email for [ttlMs] so the database is hit about once per user per window. Admin changes call
 * [evict] so they apply at once on this instance; other instances catch up within the window.
 */
@Service
class AccountStatusService(
    private val parents: ParentRepositoryPort,
    @Value("\${app.auth.account-status-cache-ms:30000}") private val ttlMs: Long = 30_000,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private data class Entry(val role: String?, val suspended: Boolean, val loadedAt: Long)

    private val cache = ConcurrentHashMap<String, Entry>()

    /** True only when the account exists, is not suspended and still has [tokenRole]. Fails closed on errors. */
    fun allows(email: String, tokenRole: String): Boolean {
        val entry = try {
            current(email)
        } catch (e: Exception) {
            log.warn("Account status lookup failed; denying request: {}", e.javaClass.simpleName)
            return false
        }
        return entry.role != null && !entry.suspended && entry.role == tokenRole
    }

    /** Forget the cached status for [email] (call after suspend, role or email change, deletion). */
    fun evict(email: String) {
        cache.remove(key(email))
    }

    private fun current(email: String): Entry {
        val now = System.currentTimeMillis()
        val k = key(email)
        cache[k]?.takeIf { now - it.loadedAt < ttlMs }?.let { return it }
        val parent = parents.findByEmail(email)
        val entry = Entry(role = parent?.role?.name, suspended = parent?.suspendedAt != null, loadedAt = now)
        cache[k] = entry
        return entry
    }

    /** Exact email: accounts are looked up case-sensitively, so "A@x" and "a@x" can be two accounts (review F1). */
    private fun key(email: String) = email
}
