package com.example.minicpm_v_demo

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LocaleManager {

    private const val PREFS_NAME = "minicpm_locale"
    private const val KEY_APP_LANGUAGE = "app_language"

    /**
     * Languages the UI is translated into. [tag] is the per-app locale that
     * gets applied; the empty tag of [SYSTEM] means "no per-app override",
     * i.e. follow the device language.
     *
     * Keep in sync with res/xml/locales_config.xml and the values-* folders.
     */
    enum class AppLanguage(val tag: String, private val nativeName: String?) {
        SYSTEM("", null),
        ZH("zh", "中文"),
        EN("en", "English"),
        JA("ja", "日本語");

        /**
         * Each language is listed by its own name so it can be found from
         * any UI language; only the "follow system" entry is translated.
         */
        fun displayName(context: Context): String =
            nativeName ?: context.getString(R.string.language_follow_system)

        companion object {
            fun fromTag(tag: String?): AppLanguage? =
                entries.firstOrNull { it.tag == tag }

            fun fromLocale(locale: Locale?): AppLanguage =
                entries.firstOrNull { it != SYSTEM && it.tag == locale?.language } ?: SYSTEM
        }
    }

    fun currentLanguage(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ keeps the per-app language in the system, where it
            // can also be changed from Settings > Apps > Language. Read it from
            // there so the in-app picker and the system setting always agree.
            val locales = systemLocaleManager(context)?.applicationLocales
            if (locales != null) {
                return if (locales.isEmpty) AppLanguage.SYSTEM else AppLanguage.fromLocale(locales[0])
            }
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromTag(prefs.getString(KEY_APP_LANGUAGE, null)) ?: AppLanguage.SYSTEM
    }

    /**
     * Identifies the language an Activity is showing: the chosen setting plus
     * the locale its resources actually resolved to. The second part changes
     * when the device language changes while "follow system" is selected,
     * which the setting alone would not reveal (the Activities handle locale
     * config changes themselves, so they are not recreated automatically).
     */
    fun localeKey(activity: Activity): String {
        val resolved = activity.resources.configuration.locales[0]?.toLanguageTag() ?: ""
        return "${currentLanguage(activity).tag}|$resolved"
    }

    fun applyOnAppStart(context: Context) {
        // On Android 13+ the system restores the per-app language by itself.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
        applyLocale(context, currentLanguage(context))
    }

    /**
     * Switch language and seamlessly restart the calling Activity.
     * Because both Activities declare configChanges="locale|layoutDirection",
     * the system won't auto-recreate them. We manually finish+start so we
     * have full control over the transition animation (no black flash).
     */
    fun setLanguageAndRestart(activity: Activity, lang: AppLanguage) {
        persist(activity, lang)
        applyLocale(activity, lang)
        activity.finish()
        activity.startActivity(Intent(activity, activity::class.java))
        @Suppress("DEPRECATION")
        activity.overridePendingTransition(0, 0)
    }

    /**
     * Seamlessly restart an Activity to pick up a locale change that
     * happened elsewhere (e.g. user switched language in the model
     * manager, now returning to the main chat screen).
     */
    fun recreateSeamlessly(activity: Activity) {
        activity.finish()
        activity.startActivity(Intent(activity, activity::class.java))
        @Suppress("DEPRECATION")
        activity.overridePendingTransition(0, 0)
    }

    private fun persist(context: Context, lang: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_LANGUAGE, lang.tag)
            .apply()
    }

    private fun applyLocale(context: Context, lang: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Set it on the system directly: AppCompat only forwards the call
            // once it has seen an Activity, and silently drops it otherwise.
            val manager = systemLocaleManager(context)
            if (manager != null) {
                manager.applicationLocales = LocaleList.forLanguageTags(lang.tag)
                return
            }
        }
        val locales = if (lang == AppLanguage.SYSTEM) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(lang.tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    private fun systemLocaleManager(context: Context): android.app.LocaleManager? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(android.app.LocaleManager::class.java)
        } else {
            null
        }
}
