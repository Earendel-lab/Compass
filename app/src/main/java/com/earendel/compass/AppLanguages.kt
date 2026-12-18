package com.earendel.compass

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale

object AppLanguages {

    val tags = listOf(
        "", "en", "ar", "bg", "bs", "cs", "da", "de", "el", "es", "et", "eu", "fa", "fi", "fr", "gl",
        "hi", "hr", "hu", "id", "it", "he", "ja", "ln", "mk", "nb", "nl", "pl", "ps", "pt", "pt-BR",
        "ru", "sr", "sv", "ta", "tr", "uk", "uz", "vi", "zh-CN", "zh-TW"
    )

    fun selected(): String {
        val current = AppCompatDelegate.getApplicationLocales()[0] ?: return ""
        return tags.firstOrNull { it == current.toLanguageTag() }
            ?: tags.firstOrNull { it.isNotEmpty() && Locale.forLanguageTag(it).language == current.language }
            ?: ""
    }

    fun name(context: Context, tag: String): String {
        if (tag.isEmpty()) return context.getString(R.string.language_system)
        val locale = Locale.forLanguageTag(tag)
        return locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
    }
}
