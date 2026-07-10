package id.djawa.hrdtools.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class IntegrityPolicyTest {
    @Test fun statusUsesConfiguredLimit() {
        assertEquals("REVIEW", IntegrityPolicy.status(1, 2))
        assertEquals("INVALID", IntegrityPolicy.status(2, 2))
        assertEquals("VALID", IntegrityPolicy.status(0, 3, completed = true))
    }

    @Test fun monotonicClockWinsWhenAvailable() {
        val remaining = IntegrityPolicy.remainingMillis(
            wallDeadlineAt = 99_000,
            elapsedStartedAt = 1_000,
            elapsedDeadlineAt = 61_000,
            wallNow = 90_000,
            elapsedNow = 31_000
        )
        assertEquals(30_000, remaining)
    }

    @Test fun wallClockIsFallbackAfterReboot() {
        val remaining = IntegrityPolicy.remainingMillis(
            wallDeadlineAt = 99_000,
            elapsedStartedAt = 40_000,
            elapsedDeadlineAt = 100_000,
            wallNow = 90_000,
            elapsedNow = 2_000
        )
        assertEquals(9_000, remaining)
    }
}
