package com.example

import com.example.auth.AuthProviderType
import com.example.auth.MultiProviderAuthCoordinator
import com.example.auth.ProviderAuthOutcome
import com.example.auth.ProviderConnectionState
import com.example.auth.SecurityHelpers
import com.example.data.deathlegion.DeathLegionApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V13V14SecurityTest {

    @Test
    fun maskEmail_masksShortTwoCharNormalAndInvalidEmails() {
        assertEquals("*@example.com", SecurityHelpers.maskEmail("a@example.com"))
        assertEquals("a*@example.com", SecurityHelpers.maskEmail("ab@example.com"))
        assertEquals("h*****a@gmail.com", SecurityHelpers.maskEmail("hexaponnaya@gmail.com"))
        assertEquals("a***e@domain.org", SecurityHelpers.maskEmail("  alice@domain.org "))
        assertEquals("***", SecurityHelpers.maskEmail("not-an-email"))
        assertEquals("***", SecurityHelpers.maskEmail("@example.com"))
        assertEquals("***", SecurityHelpers.maskEmail("user@"))
    }

    @Test
    fun normalizeEmailAndUsername_trimLowercaseAndSanitize() {
        assertEquals("user@example.com", SecurityHelpers.normalizeEmail("  User@Example.COM  "))
        assertEquals("death_legion-99.fan", SecurityHelpers.normalizeUsername("  Death_Legion-99.fan!@# "))
    }

    @Test
    fun assessAttemptRisk_usesCooldownsWithoutPenalizingNormalUsage() {
        val now = 1_000_000L

        val normal = SecurityHelpers.assessAttemptRisk(
            recentAttemptEpochMs = listOf(now - 10_000L, now - 40_000L, now - 120_000L),
            nowMs = now,
        )
        assertFalse(normal.shouldCooldown)
        assertEquals(0, normal.cooldownSeconds)

        val medium = SecurityHelpers.assessAttemptRisk(
            recentAttemptEpochMs = (1..8).map { now - (it * 30_000L) },
            nowMs = now,
        )
        assertTrue(medium.shouldCooldown)
        assertEquals(30, medium.cooldownSeconds)

        val high = SecurityHelpers.assessAttemptRisk(
            recentAttemptEpochMs = (1..5).map { now - (it * 5_000L) },
            nowMs = now,
        )
        assertTrue(high.shouldCooldown)
        assertEquals(60, high.cooldownSeconds)
    }

    @Test
    fun multiProviderCoordinator_honestlyReportsNotConfiguredWhenMissingCredentials() {
        val apiClient = DeathLegionApiClient(baseUrl = "")
        val coordinator = MultiProviderAuthCoordinator(
            dlApiClient = apiClient,
            googleWebClientId = "",
            facebookAppId = "",
        )

        assertFalse(coordinator.isGoogleConfigured)
        assertFalse(coordinator.isFacebookConfigured)
        assertFalse(coordinator.isDeathLegionConfigured)

        assertTrue(coordinator.attemptExternalSignIn(AuthProviderType.GOOGLE) is ProviderAuthOutcome.NotConfigured)
        assertTrue(coordinator.attemptExternalSignIn(AuthProviderType.FACEBOOK) is ProviderAuthOutcome.NotConfigured)
        assertTrue(coordinator.attemptExternalSignIn(AuthProviderType.DEATH_LEGION) is ProviderAuthOutcome.NotConfigured)

        val statuses = coordinator.buildProviderStatuses(
            activeFirebaseProviderIds = setOf("password"),
            emailVerified = true,
        )
        assertEquals(4, statuses.size)
        assertEquals(ProviderConnectionState.CONNECTED, statuses.first { it.type == AuthProviderType.EMAIL }.state)
        assertEquals(ProviderConnectionState.NOT_CONFIGURED, statuses.first { it.type == AuthProviderType.GOOGLE }.state)
        assertEquals(ProviderConnectionState.NOT_CONFIGURED, statuses.first { it.type == AuthProviderType.FACEBOOK }.state)
        assertEquals(ProviderConnectionState.NOT_CONFIGURED, statuses.first { it.type == AuthProviderType.DEATH_LEGION }.state)
    }
}
