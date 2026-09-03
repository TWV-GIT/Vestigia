package be.wolf.metalfinds.data

enum class FindStatusColorToken {
    NEUTRAL,
    WARNING,
    SUCCESS,
    ERROR
}

object FindStatusColorPolicy {
    fun colorFor(status: String?): FindStatusColorToken {
        return when (status?.trim()?.lowercase()) {
            "draft" -> FindStatusColorToken.WARNING
            "ready" -> FindStatusColorToken.SUCCESS
            "submitted" -> FindStatusColorToken.NEUTRAL
            "error" -> FindStatusColorToken.ERROR
            else -> FindStatusColorToken.NEUTRAL
        }
    }
}
