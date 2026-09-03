package be.wolf.metalfinds.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

enum class AppLanguage(val tag: String) {
    ENGLISH("en"),
    DUTCH("nl"),
    FRENCH("fr");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            return entries.firstOrNull { it.tag == tag } ?: ENGLISH
        }
    }
}

object LanguagePreferences {
    private const val PREFS_NAME = "metal_finds_prefs"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"

    fun get(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromTag(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.ENGLISH.tag))
    }

    fun set(context: Context, language: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_APP_LANGUAGE, language.tag).apply()
    }

    fun apply(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
    }

    internal fun shouldForceEnglishOnUpdate(
        hasTrackedVersionCode: Boolean,
        lastSeenVersionCode: Long,
        currentVersionCode: Long,
    ): Boolean {
        if (currentVersionCode <= 0L) return false
        return !hasTrackedVersionCode ||
            (lastSeenVersionCode == 0L) ||
            (lastSeenVersionCode in 1 until currentVersionCode)
    }

    fun applySaved(context: Context, currentVersionCode: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasTrackedVersionCode = prefs.contains(KEY_LAST_SEEN_VERSION_CODE)
        val lastSeenVersionCode = prefs.getLong(KEY_LAST_SEEN_VERSION_CODE, 0L)
        // Temporary release gating: on app update, force language back to English even
        // though localization support remains in place. To restore user-selected language
        // persistence across updates, remove this version-bump branch and just apply get(context).
        val language = if (
            shouldForceEnglishOnUpdate(
                hasTrackedVersionCode = hasTrackedVersionCode,
                lastSeenVersionCode = lastSeenVersionCode,
                currentVersionCode = currentVersionCode,
            )
        ) {
            prefs.edit()
                .putString(KEY_APP_LANGUAGE, AppLanguage.ENGLISH.tag)
                .putLong(KEY_LAST_SEEN_VERSION_CODE, currentVersionCode)
                .apply()
            AppLanguage.ENGLISH
        } else {
            if (lastSeenVersionCode != currentVersionCode) {
                prefs.edit().putLong(KEY_LAST_SEEN_VERSION_CODE, currentVersionCode).apply()
            }
            get(context)
        }
        apply(language)
    }
}
