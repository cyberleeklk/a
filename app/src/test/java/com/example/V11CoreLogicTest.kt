package com.example

import com.example.data.deathlegion.AppReleaseInfo
import com.example.data.deathlegion.ConnectionState
import com.example.data.deathlegion.CredentialSecurityHelper
import com.example.data.deathlegion.DeathLegionApiClient
import com.example.data.deathlegion.UpdateManifestVerifier
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V11CoreLogicTest {

    @Test
    fun `unconfigured api client reports not configured honestly`() = runTest {
        val client = DeathLegionApiClient(baseUrl = "")
        assertFalse(client.isConfigured)
        val result = client.get("/health", requireAuth = false)
        assertFalse(result.ok)
        assertEquals(ConnectionState.NOT_CONFIGURED, result.connectionState)
    }

    @Test
    fun `secret redaction masks bearer tokens and json secrets`() {
        val raw = """{"token":"abc123SECRET","apiKey":"xyz999"} Bearer headerToken.123"""
        val redacted = DeathLegionApiClient.redactSecrets(raw)
        assertFalse(redacted.contains("abc123SECRET"))
        assertFalse(redacted.contains("xyz999"))
        assertFalse(redacted.contains("headerToken.123"))
        assertTrue(redacted.contains("[REDACTED]"))
    }

    @Test
    fun `credential generator stores sha256 hash and unique prefix without plaintext equality`() {
        val cred = CredentialSecurityHelper.generateCredential()
        assertTrue(cred.publicAppId.startsWith("dl_app_"))
        assertTrue(cred.oneTimeSecret.startsWith("dls_"))
        assertEquals(64, cred.keyHashSha256.length)
        assertNotEquals(cred.oneTimeSecret, cred.keyHashSha256)
        assertEquals(cred.keyHashSha256, CredentialSecurityHelper.sha256Hex(cred.oneTimeSecret))
    }

    @Test
    fun `callback url rejects insecure http`() {
        assertTrue(CredentialSecurityHelper.isValidCallbackUrl(""))
        assertTrue(CredentialSecurityHelper.isValidCallbackUrl("https://example.com/callback"))
        assertFalse(CredentialSecurityHelper.isValidCallbackUrl("http://example.com/callback"))
    }

    @Test
    fun `update manifest verifier rejects older builds and unverified direct apks`() {
        val validHash = "a".repeat(64)
        val older = AppReleaseInfo(
            versionName = "1.0",
            versionCode = 1L,
            apkUrl = "https://example.com/app.apk",
            packageId = "com.aistudio.deathanime.kxzrqp",
            sha256Hex = validHash,
            signingCertSha256 = validHash,
        )
        assertFalse(UpdateManifestVerifier.verify(older, "com.aistudio.deathanime.kxzrqp", 1).isVerified)

        val httpApk = older.copy(versionCode = 2L, apkUrl = "http://example.com/app.apk")
        assertFalse(UpdateManifestVerifier.verify(httpApk, "com.aistudio.deathanime.kxzrqp", 1).isVerified)

        val wrongPackage = older.copy(versionCode = 2L, packageId = "com.other.app")
        assertFalse(UpdateManifestVerifier.verify(wrongPackage, "com.aistudio.deathanime.kxzrqp", 1).isVerified)

        val missingHash = older.copy(versionCode = 2L, sha256Hex = "bad")
        assertFalse(UpdateManifestVerifier.verify(missingHash, "com.aistudio.deathanime.kxzrqp", 1).isVerified)

        val validDirect = older.copy(versionCode = 2L)
        assertTrue(UpdateManifestVerifier.verify(validDirect, "com.aistudio.deathanime.kxzrqp", 1).isVerified)

        val validStore = AppReleaseInfo(
            versionName = "1.1",
            versionCode = 2L,
            storeUrl = "https://play.google.com/store/apps/details?id=com.aistudio.deathanime.kxzrqp",
        )
        assertTrue(UpdateManifestVerifier.verify(validStore, "com.aistudio.deathanime.kxzrqp", 1).isVerified)
    }
}
