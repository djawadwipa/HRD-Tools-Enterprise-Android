package id.djawa.hrdtools.domain

/** Pure policy functions so proctoring decisions remain deterministic and unit-testable. */
object IntegrityPolicy {
    fun status(violations: Int, maxViolations: Int, completed: Boolean = false): String {
        val safeMax = maxViolations.coerceAtLeast(1)
        return when {
            violations >= safeMax -> "INVALID"
            violations > 0 -> "REVIEW"
            completed -> "VALID"
            else -> "ACTIVE"
        }
    }

    fun remainingMillis(
        wallDeadlineAt: Long,
        elapsedStartedAt: Long,
        elapsedDeadlineAt: Long,
        wallNow: Long,
        elapsedNow: Long
    ): Long {
        val monotonicIsUsable = elapsedStartedAt in 1..elapsedNow && elapsedDeadlineAt >= elapsedStartedAt
        return (if (monotonicIsUsable) elapsedDeadlineAt - elapsedNow else wallDeadlineAt - wallNow)
            .coerceAtLeast(0L)
    }
}
