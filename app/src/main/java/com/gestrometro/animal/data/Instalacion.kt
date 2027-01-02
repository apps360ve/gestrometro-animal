package com.gestrometro.animal.data

import android.content.Context
import com.gestrometro.animal.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Contador anónimo de instalaciones (solo versión «directo»). Se envía como máximo una vez al día una huella
 * irreversible del dispositivo (ver [huellaDispositivo]) junto con la versión y el idioma.
 */
object Instalacion {
    private const val PREFS = "instalacion"
    private const val CLAVE_ID = "id"
    private const val CLAVE_ULTIMO = "ultimo_envio"
    private const val UN_DIA = 24L * 60 * 60 * 1000

    /**
     * Huella irreversible del dispositivo: SHA-256 del ANDROID_ID con una sal propia de la app, en forma de UUID.
     * El ANDROID_ID original nunca sale del teléfono. Sobrevive a desinstalar y reinstalar (misma firma de la app);
     * cambia solo con un restablecimiento de fábrica. La MAC y el IMEI no son accesibles para apps normales.
     */
    @android.annotation.SuppressLint("HardwareIds")
    private fun huellaDispositivo(ctx: Context): String? = try {
        val androidId = android.provider.Settings.Secure.getString(ctx.contentResolver, android.provider.Settings.Secure.ANDROID_ID)
        if (androidId.isNullOrBlank() || androidId == "9774d56d682e549c") null else {
            val h = java.security.MessageDigest.getInstance("SHA-256").digest("gestrometro-animal:$androidId".toByteArray(Charsets.UTF_8))
            h[6] = ((h[6].toInt() and 0x0f) or 0x40).toByte()
            h[8] = ((h[8].toInt() and 0x3f) or 0x80).toByte()
            val x = h.take(16).joinToString("") { "%02x".format(it) }
            "${x.substring(0, 8)}-${x.substring(8, 12)}-${x.substring(12, 16)}-${x.substring(16, 20)}-${x.substring(20, 32)}"
        }
    } catch (_: Exception) {
        null
    }

    fun registrarSiHaceFalta(contexto: Context) {
        if (!BuildConfig.ACTUALIZADOR) return
        val app = contexto.applicationContext
        if (!Preferencias.contarInstalacion(app)) return
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ahora = System.currentTimeMillis()
        if (ahora - prefs.getLong(CLAVE_ULTIMO, 0L) < UN_DIA) return
        val id = huellaDispositivo(app) ?: (prefs.getString(CLAVE_ID, null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString(CLAVE_ID, it).apply()
        })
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
