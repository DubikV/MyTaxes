package com.gmail.vanyadubik.homeassistant.commonui.language

import com.gmail.vanyadubik.homeassistant.domen.model.AppLanguage
import java.util.Locale

// Captured on the first call, before the locale is overridden
private val systemLocale: Locale = Locale.getDefault()

private var appliedLanguage: AppLanguage? = null

actual fun applyAppLanguage(language: AppLanguage) {
    appliedLanguage = language
    Locale.setDefault(language.code?.let { Locale.forLanguageTag(it) } ?: systemLocale)
}

/** Android resets the default locale on a configuration change (a rotation), so the selected language is set again. */
fun reapplyAppLanguage() {
    appliedLanguage?.let(::applyAppLanguage)
}
