package com.tamixa.api.auth

import com.tamixa.IntegrationTestBase
import com.tamixa.api.ApiVersion
import com.tamixa.application.port.TokenRevocationPort
import com.tamixa.domain.Role
import com.tamixa.infrastructure.jwt.JwtService
import com.tamixa.infrastructure.persistence.ParentEntity
import com.tamixa.infrastructure.persistence.ParentJpaRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.HttpEntity
import org.springframework.http.HttpStatus
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * S-02c (2026-12-02): logout must end the refresh token even when the access token is missing or expired, over real
 * HTTP. Uses an in-memory token-revocation store (same contract as the Redis adapter) because the test profile has
 * no Redis.
 */
@Import(LogoutRevocationIntegrationTest.InMemoryRevocation::class)
class LogoutRevocationIntegrationTest : IntegrationTestBase() {

    @TestConfiguration
    class InMemoryRevocation {
        @Bean
        @Primary
        fun inMemoryTokenRevocation(): TokenRevocationPort = object : TokenRevocationPort {
            private val tokens = ConcurrentHashMap.newKeySet<String>()
            private val users = ConcurrentHashMap<String, Long>()
            override fun revokeToken(token: String, expiresAt: Instant) { tokens.add(token) }
            override fun isRevoked(token: String) = token in tokens
            override fun revokeAllForUser(email: String, beforeTimestamp: Instant) { users[email] = beforeTimestamp.epochSecond }
            override fun isUserRevoked(email: String, issuedAt: Instant) = users[email]?.let { issuedAt.epochSecond <= it } ?: false
        }
    }

    @Autowired private lateinit var rest: TestRestTemplate
    @Autowired private lateinit var parents: ParentJpaRepository
    @Autowired private lateinit var jwt: JwtService

    private lateinit var email: String

    @BeforeEach
    fun account() {
        email = "logout-${UUID.randomUUID().toString().take(8)}@example.test"
        parents.save(ParentEntity(email = email, passwordHash = "x", role = Role.PARENT))
    }

    private fun refresh(rt: String) =
        rest.postForEntity("${ApiVersion.V1}/auth/refresh", HttpEntity(mapOf("refreshToken" to rt), jsonHeaders()), String::class.java).statusCode

    @Test
    fun `logout with only the refresh token (access token expired) ends that refresh token`() {
        val logoutToken = jwt.generateRefreshToken(email, "PARENT")
        val otherDevice = jwt.generateRefreshToken(email, "PARENT")
        assertThat(refresh(logoutToken)).`as`("works before logout").isEqualTo(HttpStatus.OK)

        // No Authorization header at all, as after the 15-minute access token has expired.
        val logout = rest.postForEntity(
            "${ApiVersion.V1}/auth/logout", HttpEntity(mapOf("refreshToken" to logoutToken), jsonHeaders()), String::class.java,
        )
        assertThat(logout.statusCode).isEqualTo(HttpStatus.OK)

        assertThat(refresh(logoutToken)).`as`("refused after logout").isEqualTo(HttpStatus.UNAUTHORIZED)
        assertThat(refresh(otherDevice)).`as`("another device's session is untouched").isEqualTo(HttpStatus.OK)
    }

    @Test
    fun `logout with a garbage or access token in the body revokes nothing and still answers 200`() {
        val keep = jwt.generateRefreshToken(email, "PARENT")
        val access = jwt.generateAccessToken(email, "PARENT")
        for (body in listOf(mapOf("refreshToken" to "not-a-jwt"), mapOf("refreshToken" to access), emptyMap<String, String>())) {
            val r = rest.postForEntity("${ApiVersion.V1}/auth/logout", HttpEntity(body, jsonHeaders()), String::class.java)
            assertThat(r.statusCode).isEqualTo(HttpStatus.OK)
        }
        assertThat(refresh(keep)).isEqualTo(HttpStatus.OK)
    }
}
