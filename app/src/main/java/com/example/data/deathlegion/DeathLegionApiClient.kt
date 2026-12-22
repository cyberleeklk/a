package com.example.data.deathlegion

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

data class DeathLegionHttpResult(
    val ok: Boolean,
    val statusCode: Int?,
    val body: String,
    val durationMs: Long,
    val connectionState: ConnectionState,
    val errorMessage: String? = null,
)

/**
 * Reusable HTTPS-only client for official Death Legion external APIs.
 *
 * By default, [baseUrl] is empty so the app honestly reports NOT_CONFIGURED
 * instead of pretending unavailable endpoints are connected. Never embeds
 * private API keys, client secrets, or signing credentials.
 */
class DeathLegionApiClient(
    val baseUrl: String = "",
    private val apiVersion: String = "2026-12",
    private val tokenProvider: suspend () -> String? = { null },
    private val httpClient: OkHttpClient = defaultClient(),
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && baseUrl.startsWith("https://")

    suspend fun get(
        relativePath: String,
        requireAuth: Boolean = true,
        maxRetries: Int = 1,
    ): DeathLegionHttpResult = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext DeathLegionHttpResult(
                ok = false,
                statusCode = null,
                body = "",
                durationMs = 0L,
                connectionState = ConnectionState.NOT_CONFIGURED,
                errorMessage = "Endpoint base URL is not configured.",
            )
        }
        val cleanPath = if (relativePath.startsWith("/")) relativePath else "/$relativePath"
        val fullUrl = baseUrl.trimEnd('/') + cleanPath
        if (!fullUrl.startsWith("https://")) {
            return@withContext DeathLegionHttpResult(
                ok = false,
                statusCode = null,
                body = "",
                durationMs = 0L,
                connectionState = ConnectionState.PERMISSION_DENIED,
                errorMessage = "Only HTTPS requests are permitted.",
            )
        }

        val token = if (requireAuth) tokenProvider() else null
        if (requireAuth && token.isNullOrBlank()) {
            return@withContext DeathLegionHttpResult(
                ok = false,
                statusCode = 401,
                body = "",
                durationMs = 0L,
                connectionState = ConnectionState.AUTH_REQUIRED,
                errorMessage = "Sign in is required for this endpoint.",
            )
        }

        val requestBuilder = Request.Builder()
            .url(fullUrl)
            .header("Accept", "application/json")
            .header("X-API-Version", apiVersion)
            .get()
        if (!token.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        for (attempt in 0..maxRetries) {
            val start = System.currentTimeMillis()
            try {
                val retryResult: DeathLegionHttpResult? = httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val elapsed = System.currentTimeMillis() - start
                    val code = response.code
                    val rawBody = response.body?.string().orEmpty().take(MAX_BODY_PREVIEW_CHARS)
                    val safeBody = redactSecrets(rawBody)
                    when {
                        response.isSuccessful -> DeathLegionHttpResult(
                            ok = true,
                            statusCode = code,
                            body = safeBody,
                            durationMs = elapsed,
                            connectionState = ConnectionState.CONNECTED,
                        )
                        code == 401 -> DeathLegionHttpResult(
                            ok = false,
                            statusCode = code,
                            body = safeBody,
                            durationMs = elapsed,
                            connectionState = ConnectionState.AUTH_REQUIRED,
                            errorMessage = "Authentication required ($code).",
                        )
                        code == 403 -> DeathLegionHttpResult(
                            ok = false,
                            statusCode = code,
                            body = safeBody,
                            durationMs = elapsed,
                            connectionState = ConnectionState.PERMISSION_DENIED,
                            errorMessage = "Permission denied ($code).",
                        )
                        code >= 500 && attempt < maxRetries -> null
                        else -> DeathLegionHttpResult(
                            ok = false,
                            statusCode = code,
                            body = safeBody,
                            durationMs = elapsed,
                            connectionState = ConnectionState.UNAVAILABLE,
                            errorMessage = "Request failed ($code).",
                        )
                    }
                }
                if (retryResult != null) {
                    return@withContext retryResult
                }
                delay(250L * (attempt + 1))
            } catch (_: SocketTimeoutException) {
                val elapsed = System.currentTimeMillis() - start
                if (attempt >= maxRetries) {
                    return@withContext DeathLegionHttpResult(
                        ok = false,
                        statusCode = null,
                        body = "",
                        durationMs = elapsed,
                        connectionState = ConnectionState.UNAVAILABLE,
                        errorMessage = "Request timed out.",
                    )
                }
                delay(250L * (attempt + 1))
            } catch (_: IOException) {
                val elapsed = System.currentTimeMillis() - start
                return@withContext DeathLegionHttpResult(
                    ok = false,
                    statusCode = null,
                    body = "",
                    durationMs = elapsed,
                    connectionState = ConnectionState.UNAVAILABLE,
                    errorMessage = "Network unavailable.",
                )
            }
        }
        DeathLegionHttpResult(
            ok = false,
            statusCode = null,
            body = "",
            durationMs = 0L,
            connectionState = ConnectionState.UNAVAILABLE,
            errorMessage = "Request failed after retries.",
        )
    }

    companion object {
        private const val MAX_BODY_PREVIEW_CHARS = 4096

        fun redactSecrets(input: String): String =
            input
                .replace(Regex("(?i)(bearer\\s+)[a-zA-Z0-9._\\-]+"), "$1[REDACTED]")
                .replace(Regex("(?i)(\"(?:secret|token|password|api_key|apiKey)\"\\s*:\\s*\")[^\"]+"), "$1[REDACTED]")

        private fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
    }
}
