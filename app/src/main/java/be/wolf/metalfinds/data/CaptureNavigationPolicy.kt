package be.wolf.metalfinds.data

object CaptureNavigationPolicy {
    /**
     * Returns the find id that should be opened after camera capture is saved.
     * - existing find capture => same find id
     * - new find capture => newly created find id
     */
    fun nextFindId(requestedFindId: String?, persistedFindId: String): String {
        return requestedFindId?.takeIf { it.isNotBlank() } ?: persistedFindId
    }
}
