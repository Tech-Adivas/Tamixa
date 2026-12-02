package com.tamixa.application.service

import com.tamixa.application.auth.AccountStatusService
import com.tamixa.application.port.ParentRepositoryPort
import com.tamixa.application.port.TeacherRepositoryPort
import com.tamixa.domain.Classroom
import com.tamixa.domain.Parent
import com.tamixa.domain.Role
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

/** S-06 classroom codes and the S-02d/e account-status check (unit level). */
class ClassroomCodeAndAccountStatusTest {

    private val classroom = Classroom(1, 1, "c", "TAKEN00000", null, null, Instant.EPOCH)

    @Test
    fun `classroom codes are 10 unambiguous characters and differ between calls`() {
        val repo = mock<TeacherRepositoryPort>()
        val service = TeacherService(repo)
        val codes = (1..200).map { service.generateClassroomCode() }
        codes.forEach { assertTrue(Regex("^[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{10}$").matches(it), it) }
        assertEquals(200, codes.toSet().size, "200 codes must all differ")
    }

    @Test
    fun `a code that already exists is regenerated`() {
        val repo = mock<TeacherRepositoryPort>()
        whenever(repo.findClassroomByCode(any())).thenReturn(classroom, classroom, null)
        val code = TeacherService(repo).generateClassroomCode()
        verify(repo, times(3)).findClassroomByCode(any())
        assertEquals(10, code.length)
    }

    private fun parent(role: Role = Role.PARENT, suspended: Boolean = false) =
        Parent(1, "a@x.test", "h", role, Instant.EPOCH, suspendedAt = if (suspended) Instant.EPOCH else null)

    @Test
    fun `account status allows only an existing, active account with the token's role`() {
        assertTrue(AccountStatusService(mock { on { findByEmail("a@x.test") } doReturn parent() }).allows("a@x.test", "PARENT"))
        assertFalse(AccountStatusService(mock { on { findByEmail("a@x.test") } doReturn parent(suspended = true) }).allows("a@x.test", "PARENT"))
        assertFalse(AccountStatusService(mock { on { findByEmail("a@x.test") } doReturn parent(Role.SUPPORT) }).allows("a@x.test", "PARENT"))
        assertFalse(AccountStatusService(mock { on { findByEmail("a@x.test") } doReturn null }).allows("a@x.test", "PARENT"))
    }

    @Test
    fun `account status fails closed on lookup errors and is cached until evicted`() {
        val failing = mock<ParentRepositoryPort> { on { findByEmail(any()) } doThrow RuntimeException("db down") }
        assertFalse(AccountStatusService(failing).allows("a@x.test", "PARENT"))

        val repo = mock<ParentRepositoryPort>()
        whenever(repo.findByEmail("a@x.test")).thenReturn(parent(), parent(suspended = true))
        val status = AccountStatusService(repo, ttlMs = 60_000)
        assertTrue(status.allows("a@x.test", "PARENT"))
        assertTrue(status.allows("a@x.test", "PARENT"), "cached")
        status.evict("a@x.test")
        assertFalse(status.allows("a@x.test", "PARENT"), "reloaded after evict")
    }

    @Test
    fun `accounts whose emails differ only by case never share a cached status (review F1)`() {
        val repo = mock<ParentRepositoryPort>()
        whenever(repo.findByEmail("Admin@x.test")).thenReturn(Parent(1, "Admin@x.test", "h", Role.SUPER_ADMIN, Instant.EPOCH))
        whenever(repo.findByEmail("admin@x.test")).thenReturn(Parent(2, "admin@x.test", "h", Role.PARENT, Instant.EPOCH, suspendedAt = Instant.EPOCH))
        val status = AccountStatusService(repo, ttlMs = 60_000)
        assertFalse(status.allows("admin@x.test", "PARENT"), "suspended lowercase twin")
        assertTrue(status.allows("Admin@x.test", "SUPER_ADMIN"), "mixed-case admin is unaffected by the twin")
        assertFalse(status.allows("admin@x.test", "PARENT"), "twin still refused after the admin was cached")
    }
}
