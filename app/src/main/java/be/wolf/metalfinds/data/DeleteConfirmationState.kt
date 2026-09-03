package be.wolf.metalfinds.data

/**
 * Small state holder for destructive action confirmation dialogs.
 */
data class DeleteConfirmationState(
    val pendingFindId: String? = null
) {
    val isVisible: Boolean get() = pendingFindId != null

    fun request(findId: String): DeleteConfirmationState = copy(pendingFindId = findId)

    fun cancel(): DeleteConfirmationState = copy(pendingFindId = null)

    fun consumeConfirmed(): Pair<String?, DeleteConfirmationState> =
        pendingFindId to copy(pendingFindId = null)
}
