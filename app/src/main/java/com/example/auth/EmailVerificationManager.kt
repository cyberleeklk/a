package com.example.auth

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages the real 60-second resend cooldown for email verification and password reset emails,
 * preventing rapid duplicate requests and driving animated countdown UI state.
 */
class EmailVerificationManager(
    private val scope: CoroutineScope,
    private val cooldownDurationSeconds: Int = 60,
) {
    private val _verificationCooldown = MutableStateFlow(0)
    val verificationCooldown: StateFlow<Int> = _verificationCooldown.asStateFlow()

    private val _resetCooldown = MutableStateFlow(0)
    val resetCooldown: StateFlow<Int> = _resetCooldown.asStateFlow()

    private var verifyTimerJob: Job? = null
    private var resetTimerJob: Job? = null

    fun startVerificationCooldown() {
        verifyTimerJob?.cancel()
        _verificationCooldown.value = cooldownDurationSeconds
        verifyTimerJob = scope.launch {
            while (_verificationCooldown.value > 0) {
                delay(1000L)
                _verificationCooldown.value = (_verificationCooldown.value - 1).coerceAtLeast(0)
            }
        }
    }

    fun startResetCooldown() {
        resetTimerJob?.cancel()
        _resetCooldown.value = cooldownDurationSeconds
        resetTimerJob = scope.launch {
            while (_resetCooldown.value > 0) {
                delay(1000L)
                _resetCooldown.value = (_resetCooldown.value - 1).coerceAtLeast(0)
            }
        }
    }

    fun clearVerificationCooldown() {
        verifyTimerJob?.cancel()
        _verificationCooldown.value = 0
    }

    fun clearAll() {
        verifyTimerJob?.cancel()
        resetTimerJob?.cancel()
        _verificationCooldown.value = 0
        _resetCooldown.value = 0
    }
}
