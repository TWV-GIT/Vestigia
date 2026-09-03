package be.wolf.metalfinds.data

object CameraCaptureResultPolicy {
    fun resolvedPhotoUri(success: Boolean, pendingPhotoUri: String?): String? {
        if (!success) return null
        val candidate = pendingPhotoUri?.trim().orEmpty()
        if (candidate.isBlank()) return null

        return when {
            candidate.startsWith("content://", ignoreCase = true) -> candidate
            candidate.startsWith("file://", ignoreCase = true) -> candidate
            candidate.startsWith("/") -> candidate
            else -> null
        }
    }
}
