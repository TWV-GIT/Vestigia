package be.wolf.metalfinds.data

object BackupExportFailurePolicy {
    private const val MISSING_ASSET_PREFIX = "Missing backup asset for "

    enum class Reason {
        MISSING_ASSET,
        OTHER
    }

    fun classify(throwable: Throwable?): Reason {
        val message = throwable?.message?.trim().orEmpty()
        return if (message.startsWith(MISSING_ASSET_PREFIX)) {
            Reason.MISSING_ASSET
        } else {
            Reason.OTHER
        }
    }
}
