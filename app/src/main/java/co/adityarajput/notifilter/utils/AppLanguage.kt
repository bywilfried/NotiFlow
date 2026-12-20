package co.adityarajput.notifilter.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.core.content.edit
import co.adityarajput.notifilter.Constants.APP_LANGUAGE
import co.adityarajput.notifilter.Constants.SETTINGS
import java.util.Locale

const val LANGUAGE_SYSTEM = ""
const val LANGUAGE_ENGLISH = "en"
const val LANGUAGE_FRENCH = "fr"
const val LANGUAGE_SPANISH = "es"
const val LANGUAGE_GERMAN = "de"
const val LANGUAGE_ITALIAN = "it"
const val LANGUAGE_PORTUGUESE = "pt-PT"
const val LANGUAGE_DUTCH = "nl"
const val LANGUAGE_CHINESE_CN = "zh-CN"
const val LANGUAGE_CHINESE_HK = "zh-HK"
const val LANGUAGE_CHINESE_TW = "zh-TW"

fun Context.appLanguage(): String =
    getSharedPreferences(SETTINGS, Context.MODE_PRIVATE)
        .getString(APP_LANGUAGE, LANGUAGE_SYSTEM)
        .orEmpty()

fun Context.withAppLanguage(): Context {
    val languageTag = appLanguage()

    if (languageTag.isBlank()) {
        resources.configuration.locales[0]?.let(Locale::setDefault)
        return this
    }

    val locale = Locale.forLanguageTag(languageTag)
    Locale.setDefault(locale)

    val configuration = Configuration(resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    return createConfigurationContext(configuration)
}

fun Context.setAppLanguage(languageTag: String) {
    getSharedPreferences(SETTINGS, Context.MODE_PRIVATE)
        .edit { putString(APP_LANGUAGE, languageTag) }
    findActivity()?.recreate()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
