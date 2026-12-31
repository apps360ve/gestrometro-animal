package com.gestrometro.animal.data

import android.content.Context
import org.json.JSONObject

/**
 * Traduce los nombres y descripciones de los controles veterinarios (hitos). El texto en español del código
 * es la clave estable (se guarda en la base de datos y el Excel); aquí solo se traduce lo que se muestra.
 */
object TraduccionesHito {
    private val cache = HashMap<String, Map<String, String>>()

    @Synchronized
    private fun mapa(ctx: Context, idioma: String): Map<String, String> = cache.getOrPut(idioma) {
        try {
            val texto = ctx.assets.open("hitos_$idioma.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(texto)
            json.keys().asSequence().associateWith { json.getString(it) }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun traducir(ctx: Context, textoEs: String): String {
        val idioma = Idioma.efectivo(ctx)
        if (idioma == "es") return textoEs
        return mapa(ctx, idioma)[textoEs] ?: textoEs
    }
}
