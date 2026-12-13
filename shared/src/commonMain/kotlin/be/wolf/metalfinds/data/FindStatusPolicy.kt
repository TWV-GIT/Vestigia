package be.wolf.metalfinds.data

/**
 * Allowed find status transitions for editing and reporting.
 */
object FindStatusPolicy {
    const val DRAFT = "draft"
    const val READY = "ready"
    const val EXPORTED = "exported"
    const val REVIEW = "review"
    const val CONFIRMED = "confirmed"
    const val ARCHIVED = "archived"

    private val transitions = mapOf(
        DRAFT to setOf(DRAFT, READY, REVIEW, ARCHIVED),
        READY to setOf(READY, DRAFT, REVIEW, ARCHIVED, EXPORTED),
        EXPORTED to setOf(EXPORTED, DRAFT),
        REVIEW to setOf(REVIEW, DRAFT, READY, CONFIRMED, ARCHIVED),
        CONFIRMED to setOf(CONFIRMED, ARCHIVED),
        ARCHIVED to setOf(ARCHIVED)
    )

    fun isAllowed(current: String, next: String): Boolean {
        val from = current.trim().lowercase()
        val to = next.trim().lowercase()
        val allowedTargets = transitions[from] ?: return false
        return to in allowedTargets
    }

    fun requireAllowed(current: String, next: String) {
        require(isAllowed(current, next)) {
            "Illegal status transition: '$current' -> '$next'"
        }
    }
}
