package be.wolf.metalfinds.data

import android.content.Context

private const val PHOTO_SIZE_PREFS_NAME = "photo_size_prefs"
private const val LEGACY_PREFS_NAME = "metal_finds_prefs"
private const val KEY_PHOTO_SIZE = "photo_size"

internal enum class PhotoSizeOption(
    val storageValue: String,
    val maxLongEdgePx: Int?
) {
    ORIGINAL("original", null),
    LARGE("large", 4096),
    MEDIUM("medium", 2560),
    SMALL("small", 1600);

    companion object {
        fun fromStorageValue(value: String?): PhotoSizeOption =
            entries.firstOrNull { it.storageValue == value } ?: ORIGINAL
    }
}

internal object PhotoSizePreferences {
    fun get(context: Context): PhotoSizeOption {
        val prefs = context.getSharedPreferences(PHOTO_SIZE_PREFS_NAME, Context.MODE_PRIVATE)
        val currentValue = prefs.getString(KEY_PHOTO_SIZE, null)
        if (currentValue != null) {
            return PhotoSizeOption.fromStorageValue(currentValue)
        }

        val legacyPrefs = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        val migratedValue = resolveStoredValue(currentValue = null, legacyValue = legacyPrefs.getString(KEY_PHOTO_SIZE, null))
        prefs.edit().putString(KEY_PHOTO_SIZE, migratedValue).apply()
        return PhotoSizeOption.fromStorageValue(migratedValue)
    }

    fun set(context: Context, option: PhotoSizeOption) {
        context.getSharedPreferences(PHOTO_SIZE_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PHOTO_SIZE, option.storageValue)
            .apply()
    }

    internal fun resolveStoredValue(currentValue: String?, legacyValue: String?): String = when {
        !currentValue.isNullOrBlank() -> currentValue
        !legacyValue.isNullOrBlank() -> legacyValue
        else -> PhotoSizeOption.ORIGINAL.storageValue
    }
}
