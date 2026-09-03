package be.wolf.metalfinds.data

object BatchApplyStatePolicy {
    fun canApply(selectionCount: Int, draft: String): Boolean =
        selectionCount > 0 && draft.trim().isNotBlank()

    fun canApplyAny(selectionCount: Int, vararg drafts: String): Boolean =
        selectionCount > 0 && drafts.any { it.trim().isNotBlank() }

    fun resetAfterApply(): String = ""
}
