package be.wolf.metalfinds.data

object AppDataResetConfirmationPolicy {
    const val REQUIRED_CONFIRMATION_TEXT = "DELETE"

    fun isTypedConfirmationValid(input: String): Boolean =
        input.trim() == REQUIRED_CONFIRMATION_TEXT

    fun isDestructiveActionEnabled(
        acknowledgeIrreversibleDelete: Boolean,
        typedConfirmation: String,
        isRunning: Boolean
    ): Boolean =
        acknowledgeIrreversibleDelete &&
            isTypedConfirmationValid(typedConfirmation) &&
            !isRunning
}
