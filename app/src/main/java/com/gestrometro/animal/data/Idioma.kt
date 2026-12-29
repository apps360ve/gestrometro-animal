package com.gestrometro.animal.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Idioma de la app. Por defecto («auto») usa el del teléfono si es uno de los 4 compatibles;
 * si no, usa inglés. El usuario puede elegir otro en Configuración.
 */
object Idioma {
    const val AUTO = "auto"
    val SOPORTADOS = listOf("es", "en", "pt", "fr")

    private const val ARCHIVO = "ajustes"
    private const val K_IDIOMA = "idioma"

    fun elegido(context: Context): String =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getString(K_IDIOMA, AUTO) ?: AUTO

    fun guardar(context: Context, codigo: String) {
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putString(K_IDIOMA, codigo).apply()
    }

    /** Código real en uso: el elegido o, en automático, el del teléfono (inglés si no es compatible). */
    fun efectivo(context: Context): String {
        val e = elegido(context)
        if (e in SOPORTADOS) return e
        val telefono = Configuration(context.resources.configuration).locales.get(0)?.language ?: "en"
        return if (telefono in SOPORTADOS) telefono else "en"
    }

    /** Contexto con el idioma aplicado; también fija el Locale por defecto para fechas y números. */
    fun envolver(base: Context): Context {
        val locale = Locale.forLanguageTag(efectivo(base))
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
