package be.wolf.metalfinds.data

enum class FindStatusBackgroundToken {
    WARNING_TINT,
    SUCCESS_TINT,
    ERROR_TINT,
    NEUTRAL_OUTLINE
}

object FindStatusBackgroundPolicy {
    fun backgroundFor(status: String?): FindStatusBackgroundToken {
        return backgroundFor(FindStatusColorPolicy.colorFor(status))
    }

    fun backgroundFor(colorToken: FindStatusColorToken): FindStatusBackgroundToken {
        return when (colorToken) {
            FindStatusColorToken.WARNING -> FindStatusBackgroundToken.WARNING_TINT
            FindStatusColorToken.SUCCESS -> FindStatusBackgroundToken.SUCCESS_TINT
            FindStatusColorToken.ERROR -> FindStatusBackgroundToken.ERROR_TINT
            FindStatusColorToken.NEUTRAL -> FindStatusBackgroundToken.NEUTRAL_OUTLINE
        }
    }
}
