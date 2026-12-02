package com.watchily.android.ui.locale

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AppLang(val tag: String) {
    EN("en"),
    ES("es"),
}

class LocaleStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _lang = MutableStateFlow(read())
    val lang: StateFlow<AppLang> = _lang.asStateFlow()

    fun read(): AppLang {
        val stored = prefs.getString(KEY, null)
        if (stored == null) {
            prefs.edit().putString(KEY, AppLang.EN.tag).apply()
            return AppLang.EN
        }
        return AppLang.entries.firstOrNull { it.tag == stored } ?: AppLang.EN
    }

    fun set(lang: AppLang) {
        prefs.edit().putString(KEY, lang.tag).apply()
        _lang.value = lang
        applyToProcess(lang)
    }

    fun applyCurrent() = applyToProcess(read())

    companion object {
        const val PREFS = "bingely_prefs"
        private const val KEY = "app_locale"

        fun applyToProcess(lang: AppLang) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang.tag))
        }

        /**
         * Wrap base context so the first Activity inflate already uses EN (default)
         * or the saved in-app locale — not the device language.
         */
        fun wrap(base: Context): Context {
            val prefs = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val tag = prefs.getString(KEY, null) ?: AppLang.EN.tag.also {
                prefs.edit().putString(KEY, it).apply()
            }
            val locale = Locale.forLanguageTag(tag)
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration)
            config.setLocales(LocaleList(locale))
            return base.createConfigurationContext(config)
        }
    }
}

val LocalAppLang = staticCompositionLocalOf { AppLang.EN }

@Composable
fun rememberAppLang(): AppLang {
    val context = LocalContext.current.applicationContext
    val store = (context as? com.watchily.android.WatchilyApp)?.localeStore
        ?: return AppLang.EN
    val lang by store.lang.collectAsState()
    return lang
}
