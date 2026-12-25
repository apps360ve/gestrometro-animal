package com.gestrometro.animal.actualizacion

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.gestrometro.animal.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Datos de la versión nueva publicada en version.json. */
data class InfoActualizacion(
    val versionCode: Int,
    val versionName: String,
    val urlApk: String,
    val sha256: String,
    val notas: String
)

class ErrorActualizacion(mensaje: String) : Exception(mensaje)

/**
 * Busca, descarga y abre la instalación de una versión nueva publicada en una carpeta pública.
 * Solo se usa en la versión «directo». Protecciones: solo HTTPS y solo desde la carpeta oficial,
 * la descarga se verifica con SHA-256 y Android exige que el APK nuevo esté firmado con la misma clave.
 */
object Actualizador {

    private val base: String get() = BuildConfig.URL_ACTUALIZACIONES
    private const val TIEMPO_ESPERA_MS = 15_000

    /** Devuelve la versión nueva, o null si ya tienes la última. */
    suspend fun buscar(): InfoActualizacion? = withContext(Dispatchers.IO) {
        try {
            val texto = leerTexto(base + "version.json?t=" + System.currentTimeMillis())
            val j = JSONObject(texto)
            val info = InfoActualizacion(
                versionCode = j.getInt("versionCode"),
                versionName = j.optString("versionName", ""),
                urlApk = j.getString("apk"),
                sha256 = j.getString("sha256").trim().lowercase(),
                notas = j.optString("notas", "").trim()
            )
            if (!info.urlApk.startsWith(base)) {
                throw ErrorActualizacion("La actualización publicada no viene de la carpeta oficial. No se descargará.")
            }
            if (info.versionCode > BuildConfig.VERSION_CODE) info else null
        } catch (e: ErrorActualizacion) {
            throw e
        } catch (e: JSONException) {
            throw ErrorActualizacion("El archivo de versiones publicado no es válido. Intenta más tarde.")
        } catch (e: IOException) {
            throw ErrorActualizacion("No se pudo consultar. Revisa tu conexión a internet e intenta de nuevo.")
        }
    }

    private fun leerTexto(direccion: String): String {
        val conexion = (URL(direccion).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIEMPO_ESPERA_MS
            readTimeout = TIEMPO_ESPERA_MS
            instanceFollowRedirects = false
        }
        try {
            if (conexion.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("HTTP ${conexion.responseCode}")
            }
            return conexion.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conexion.disconnect()
        }
    }

    /** Descarga el APK a la caché de la app y verifica su SHA-256. [alProgresar] recibe un valor de 0 a 1. */
    suspend fun descargar(context: Context, info: InfoActualizacion, alProgresar: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            if (!info.urlApk.startsWith(base)) {
                throw ErrorActualizacion("La actualización publicada no viene de la carpeta oficial. No se descargará.")
            }
            val carpeta = File(context.cacheDir, "actualizaciones").apply { mkdirs() }
            carpeta.listFiles()?.forEach { it.delete() } // limpia descargas anteriores
            val destino = File(carpeta, "gestrometro-animal-${info.versionCode}.apk")
            val resumen = MessageDigest.getInstance("SHA-256")
            val conexion = (URL(info.urlApk).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIEMPO_ESPERA_MS
                readTimeout = TIEMPO_ESPERA_MS
                instanceFollowRedirects = false
            }
            try {
                try {
                    if (conexion.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${conexion.responseCode}")
                    val total = conexion.contentLengthLong
                    var leidos = 0L
                    conexion.inputStream.use { entrada ->
                        destino.outputStream().use { salida ->
                            val buffer = ByteArray(32 * 1024)
                            while (true) {
                                ensureActive()
                                val n = entrada.read(buffer)
                                if (n < 0) break
                                salida.write(buffer, 0, n)
                                resumen.update(buffer, 0, n)
                                leidos += n
                                if (total > 0) alProgresar((leidos.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                    }
                } catch (e: IOException) {
                    destino.delete()
                    throw ErrorActualizacion("No se pudo descargar la actualización. Revisa tu conexión e intenta de nuevo.")
                }
            } finally {
                conexion.disconnect()
            }
            val hex = resumen.digest().joinToString("") { "%02x".format(it) }
            if (hex != info.sha256) {
                destino.delete()
                throw ErrorActualizacion("La descarga está incompleta o dañada. Intenta de nuevo.")
            }
            destino
        }

    /** ¿Permitió el usuario que esta app instale otras apps (incluida ella misma)? */
    fun puedeInstalar(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Abre el ajuste del sistema donde se permite instalar desde esta app. */
    fun abrirPermisoDeInstalacion(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** Abre el instalador del sistema; Android pide la confirmación del usuario. */
    fun instalar(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
