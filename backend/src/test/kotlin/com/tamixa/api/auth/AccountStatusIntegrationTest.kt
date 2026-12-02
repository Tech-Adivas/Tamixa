package com.tamixa.api.auth

import com.tamixa.IntegrationTestBase
import com.tamixa.api.ApiVersion
import com.tamixa.api.admin.dto.UpdateParentRequest
import com.tamixa.application.admin.AdminService
import com.tamixa.domain.Role
import com.tamixa.infrastructure.jwt.JwtService
import com.tamixa.infrastructure.persistence.ChildEntity
import com.tamixa.infrastructure.persistence.ChildJpaRepository
import com.tamixa.infrastructure.persistence.ParentEntity
import com.tamixa.infrastructure.persistence.ParentJpaRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import java.time.LocalDate
import java.util.UUID

/**
 * S-02d / S-02e (2026-12-02): an access token stops working as soon as its account is suspended, deleted, renamed or
 * given another role — even with Redis revocation switched off (this test profile uses the no-op revocation adapter,
 * so only the per-request account-status check can stop the token). Each case first proves the same token works.
 */
class AccountStatusIntegrationTest : IntegrationTestBase() {

    @Autowired private lateinit var rest: TestRestTemplate
    @Autowired private lateinit var parents: ParentJpaRepository
    @Autowired private lateinit var children: ChildJpaRepository
    @Autowired private lateinit var adminService: AdminService
    @Autowired private lateinit var jwt: JwtService

    private lateinit var email: String
    private var parentId = 0L
    private var childId = 0L
    private lateinit var token: String

    @BeforeEach
    fun account() {
        email = "status-${UUID.randomUUID().toString().take(8)}@example.test"
        val p = parents.save(ParentEntity(email = email, passwordHash = "x", role = Role.PARENT))
        parentId = p.id
        childId = children.save(ChildEntity(parent = p, name = "Kid", dateOfBirth = LocalDate.of(2018, 5, 5))).id
        token = jwt.generateAccessToken(email, "PARENT")
    }

    private fun ownStreak(t: String) = rest.exchange(
        "${ApiVersion.V1}/reading-streaks/$childId", HttpMethod.GET,
        HttpEntity<Any>(jsonHeaders().apply { setBearerAuth(t) }), String::class.java,
    ).statusCode

    @Test
    fun `suspension stops an existing access token at once`() {
        assertThat(ownStreak(token)).isEqualTo(HttpStatus.OK)
        adminService.suspendParent("admin@example.test", parentId)
        assertThat(ownStreak(token)).isEqualTo(HttpStatus.UNAUTHORIZED)
        // Lifting the suspension lets the same, unexpired token work again (the check follows the account).
        adminService.unsuspendParent("admin@example.test", parentId)
        assertThat(ownStreak(token)).isEqualTo(HttpStatus.OK)
    }

    @Test
    fun `a role change stops tokens carrying the old role`() {
        assertThat(ownStreak(token)).isEqualTo(HttpStatus.OK)
        adminService.updateAdminRole("admin@example.test", parentId, Role.SUPPORT)
        assertThat(ownStreak(token)).isEqualTo(HttpStatus.UNAUTHORIZED)
    }

    @Test
    fun `an email change stops tokens for the old email`() {
        assertThat(ownStreak(token)).isEqualTo(HttpStatus.OK)
        adminService.updateParent("admin@example.test", parentId, UpdateParentRequest(email = "renamed-$email"))
        assertThat(ownStreak(token)).isEqualTo(HttpStatus.UNAUTHORIZED)
        // A token for the new email works.
        assertThat(ownStreak(jwt.generateAccessToken("renamed-$email", "PARENT"))).isEqualTo(HttpStatus.OK)
    }

    private fun me(t: String) = rest.exchange(
        "${ApiVersion.V1}/auth/me", HttpMethod.GET,
        HttpEntity<Any>(jsonHeaders().apply { setBearerAuth(t) }), String::class.java,
    ).statusCode

    @Test
    fun `deleting the account stops its tokens`() {
        // Checked through /auth/me: reading a streak would create a child-linked row, and admin deleteParent cannot
        // yet delete a parent whose child has such rows (separate finding S-17).
        assertThat(me(token)).isEqualTo(HttpStatus.OK)
        adminService.deleteParent("admin@example.test", parentId)
        assertThat(me(token)).isEqualTo(HttpStatus.UNAUTHORIZED)
    }
}
