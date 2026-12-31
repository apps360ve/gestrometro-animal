package com.gestrometro.animal.data

import android.content.Context
import com.gestrometro.animal.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Contador anónimo de instalaciones (solo versión «directo»). Cada instalación genera un identificador
 * aleatorio propio de la app (no es el IMEI, ni el ID de Android, ni ningún dato del teléfono). Se envía
 * como máximo una vez al día junto con la versión y el idioma. Al desinstalar la app, el identificador se pierde.
 */
object Instalacion {
    private const val PREFS = "instalacion"
    private const val CLAVE_ID = "id"
    private const val CLAVE_ULTIMO = "ultimo_envio"
    private const val UN_DIA = 24L * 60 * 60 * 1000

    fun registrarSiHaceFalta(contexto: Context) {
        if (!BuildConfig.ACTUALIZADOR) return
        val app = contexto.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ahora = System.currentTimeMillis()
        if (ahora - prefs.getLong(CLAVE_ULTIMO, 0L) < UN_DIA) return
        val id = prefs.getString(CLAVE_ID, null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString(CLAVE_ID, it).apply()
        }
        Thread {
            try {
                val json = JSONObject()
                    .put("id", id)
                    .put("version", BuildConfig.VERSION_NAME)
                    .put("idioma", Idioma.efectivo(app))
                val c = (URL(BuildConfig.URL_INSTALACIONES).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                c.outputStream.use { it.write(json.toString().toByteArray(Charsets.UTF_8)) }
                if (c.responseCode == 200) prefs.edit().putLong(CLAVE_ULTIMO, ahora).apply()
                c.disconnect()
            } catch (_: Exception) {
                // Sin conexión: se intentará de nuevo la próxima vez que se abra la app.
            }
        }.start()
    }
}
