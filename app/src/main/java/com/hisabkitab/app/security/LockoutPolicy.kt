package com.hisabkitab.app.security

import com.hisabkitab.app.models.LockoutRecord
import com.hisabkitab.app.models.SecurityConstants

object LockoutPolicy {

    /**
     * Progressive failed-PIN lockout policy:
     * - 1..4 attempts: 0 ms (error only)
     * - 5th attempt: 30 seconds
     * - 6th attempt: 1 minute
     * - 7th attempt: 5 minutes
     * - 8th attempt: 15 minutes
     * - 9th attempt: 1 hour
     * - 10th attempt: 4 hours
     * - 11th attempt: 12 hours
     * - 12+ attempts: 24 hours (maximum cap; never permanent lockout)
     */
    fun durationForFailureCount(failedAttempts: Int): Long = when {
        failedAttempts <= SecurityConstants.FREE_ATTEMPTS_BEFORE_LOCKOUT -> 0L
        failedAttempts == 5 -> 30_000L
        failedAttempts == 6 -> 60_000L
        failedAttempts == 7 -> 300_000L
        failedAttempts == 8 -> 900_000L
        failedAttempts == 9 -> 3_600_000L
        failedAttempts == 10 -> 14_400_000L
        failedAttempts == 11 -> 43_200_000L
        else -> SecurityConstants.MAX_LOCKOUT_MILLIS
    }.coerceIn(0L, SecurityConstants.MAX_LOCKOUT_MILLIS)

    fun recordFailure(
        current: LockoutRecord,
        clock: SecurityClock
    ): LockoutRecord {
        val nextFailures = if (current.failedAttempts >= Int.MAX_VALUE) {
            Int.MAX_VALUE
        } else {
            current.failedAttempts + 1
        }
        val duration = durationForFailureCount(nextFailures)
        if (duration <= 0L) {
            return LockoutRecord(failedAttempts = nextFailures)
        }
        val nowWall = clock.wallTimeMillis()
        val nowElapsed = clock.elapsedRealtimeMillis()
        val boot = clock.bootCount()
        return LockoutRecord(
            failedAttempts = nextFailures,
            lockoutDurationMillis = duration,
            lockoutStartedWallMillis = nowWall,
            lockoutEndsWallMillis = safeAddMillis(nowWall, duration),
            lockoutStartedElapsedMillis = nowElapsed,
            lockoutEndsElapsedMillis = safeAddMillis(nowElapsed, duration),
            lockoutBootCount = boot
        )
    }

    fun computeRemainingMillis(
        record: LockoutRecord,
        clock: SecurityClock
    ): Long {
        val duration = record.lockoutDurationMillis.coerceIn(0L, SecurityConstants.MAX_LOCKOUT_MILLIS)
        if (duration <= 0L) return 0L

        val nowElapsed = clock.elapsedRealtimeMillis()
        val nowWall = clock.wallTimeMillis()
        val currentBoot = clock.bootCount()

        val sameBootSession = currentBoot == record.lockoutBootCount &&
            nowElapsed >= record.lockoutStartedElapsedMillis

        return if (sameBootSession) {
            (record.lockoutEndsElapsedMillis - nowElapsed).coerceIn(0L, duration)
        } else {
            // Device rebooted (elapsedRealtime reset): verify via wall clock while blocking rollback bypass
            if (nowWall < record.lockoutStartedWallMillis) {
                duration
            } else {
                (record.lockoutEndsWallMillis - nowWall).coerceIn(0L, duration)
            }
        }
    }

    /**
     * When a reboot occurred during an active lockout, re-anchor the remaining duration onto the
     * new boot's monotonic clock so subsequent checks remain immune to clock tampering.
     */
    fun normalizeAfterBootIfNeeded(
        record: LockoutRecord,
        clock: SecurityClock
    ): LockoutRecord {
        if (record.lockoutDurationMillis <= 0L) return record
        val remaining = computeRemainingMillis(record, clock)
        if (remaining <= 0L) {
            // Lockout window elapsed; keep failedAttempts so the NEXT wrong attempt escalates
            return record.copy(
                lockoutDurationMillis = 0L,
                lockoutStartedWallMillis = 0L,
                lockoutEndsWallMillis = 0L,
                lockoutStartedElapsedMillis = 0L,
                lockoutEndsElapsedMillis = 0L
            )
        }
        val currentBoot = clock.bootCount()
        val nowElapsed = clock.elapsedRealtimeMillis()
        val nowWall = clock.wallTimeMillis()
        if (currentBoot != record.lockoutBootCount || nowElapsed < record.lockoutStartedElapsedMillis) {
            return LockoutRecord(
                failedAttempts = record.failedAttempts,
                lockoutDurationMillis = remaining.coerceAtMost(SecurityConstants.MAX_LOCKOUT_MILLIS),
                lockoutStartedWallMillis = nowWall,
                lockoutEndsWallMillis = safeAddMillis(nowWall, remaining),
                lockoutStartedElapsedMillis = nowElapsed,
                lockoutEndsElapsedMillis = safeAddMillis(nowElapsed, remaining),
                lockoutBootCount = currentBoot
            )
        }
        return record
    }

    fun safeAddMillis(base: Long, delta: Long): Long {
        if (delta <= 0L) return base
        return if (base > Long.MAX_VALUE - delta) Long.MAX_VALUE else base + delta
    }
}
