package com.gestrometro.animal.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gestrometro.animal.BuildConfig
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Idioma
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

private const val MAX_CARACTERES = 500
private val TIPOS = listOf("sugerencia", "problema", "felicitacion")

private enum class EstadoEnvio { EDITANDO, ENVIANDO, ENVIADO, ERROR, LIMITE }

/**
 * Comentarios anónimos: no se pide nombre ni correo. Se envían a una función de Supabase que los reenvía
 * por correo al desarrollador (con una imagen opcional). Solo existe en la versión «directo» (con internet).
 */
@Composable
fun ComentariosScreen(modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var tipo by rememberSaveable { mutableIntStateOf(0) }
    var texto by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var imagenUri by rememberSaveable { mutableStateOf<String?>(null) }
    var estado by remember { mutableStateOf(EstadoEnvio.EDITANDO) }
    val miniatura = remember(imagenUri) { imagenUri?.let { cargarMiniatura(contexto, Uri.parse(it)) } }

    val elegirImagen = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) imagenUri = uri.toString()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (estado == EstadoEnvio.ENVIADO) {
            Text("💛", fontSize = 56.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.com_gracias),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.com_gracias2),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            FilledTonalButton(
                onClick = { texto = ""; imagenUri = null; estado = EstadoEnvio.EDITANDO },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.com_otro)) }
            return@Column
        }

        Text(stringResource(R.string.com_info), style = MaterialTheme.typography.bodyMedium)

        val etiquetas = listOf(
            stringResource(R.string.com_sugerencia),
            stringResource(R.string.com_problema),
            stringResource(R.string.com_felicitacion)
        )
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            etiquetas.forEachIndexed { i, e ->
                FilterChip(
                    selected = tipo == i,
                    onClick = { tipo = i },
                    modifier = Modifier.weight(1f),
                    label = {
                        Text(e, fontSize = 13.sp, maxLines = 1, softWrap = false, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                )
            }
        }

        if (miniatura != null) {
            Image(
                bitmap = miniatura.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            OutlinedButton(onClick = { imagenUri = null }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.com_quitar))
            }
        } else {
            FilledTonalButton(onClick = { elegirImagen.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text("📷 " + stringResource(R.string.com_adjuntar))
            }
        }
        Text(
            stringResource(R.string.com_nota_imagen),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = texto,
            onValueChange = { if (it.length <= MAX_CARACTERES) texto = it },
            placeholder = { Text(stringResource(R.string.com_hint)) },
            supportingText = { Text("${texto.length}/$MAX_CARACTERES", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp)
        )

        OutlinedTextField(
            value = correo,
            onValueChange = { if (it.length <= 120) correo = it.trim() },
            label = { Text(stringResource(R.string.com_correo)) },
            supportingText = { Text(stringResource(R.string.com_correo_nota)) },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        when (estado) {
            EstadoEnvio.ERROR -> Text(stringResource(R.string.com_error), color = MaterialTheme.colorScheme.error)
            EstadoEnvio.LIMITE -> Text(stringResource(R.string.com_limite), color = MaterialTheme.colorScheme.error)
            else -> {}
        }

        Button(
            onClick = {
                estado = EstadoEnvio.ENVIANDO
                val mensaje = texto.trim()
                val clave = TIPOS[tipo]
                val contacto = correo.takeIf { it.contains("@") && it.contains(".") }.orEmpty()
                val uri = imagenUri?.let { Uri.parse(it) }
                alcance.launch {
                    val codigo = withContext(Dispatchers.IO) { enviarComentario(contexto, clave, mensaje, uri, contacto) }
                    estado = when (codigo) {
                        200 -> EstadoEnvio.ENVIADO
                        429 -> EstadoEnvio.LIMITE
                        else -> EstadoEnvio.ERROR
                    }
                }
            },
            enabled = texto.trim().length >= 5 && estado != EstadoEnvio.ENVIANDO,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(if (estado == EstadoEnvio.ENVIANDO) R.string.com_enviando else R.string.com_enviar))
        }
    }
}

/** Reduce la foto (máx. 1280 px de lado, JPEG) para que el envío pese poco. Devuelve null si no se puede leer. */
private fun comprimirImagen(contexto: Context, uri: Uri): ByteArray? = try {
    val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    contexto.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
    var muestreo = 1
    while (limites.outWidth / muestreo > 2000 || limites.outHeight / muestreo > 2000) muestreo *= 2
    val opciones = BitmapFactory.Options().apply { inSampleSize = muestreo }
    val original = contexto.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
    if (original == null) null else {
        val escala = 1280f / maxOf(original.width, original.height)
        val bmp = if (escala < 1f) Bitmap.createScaledBitmap(
            original, (original.width * escala).toInt(), (original.height * escala).toInt(), true
        ) else original
        var calidad = 75
        var bytes: ByteArray
        do {
            val salida = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
            bytes = salida.toByteArray()
            calidad -= 10
        } while (bytes.size > 700_000 && calidad >= 25)
        bytes
    }
} catch (e: Exception) {
    null
}

private fun cargarMiniatura(contexto: Context, uri: Uri): Bitmap? = try {
    val o = BitmapFactory.Options().apply { inSampleSize = 4 }
    contexto.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
} catch (e: Exception) {
    null
}

/** Envía el comentario; devuelve el código HTTP (200 = enviado, 429 = demasiados envíos, otro = error). */
private fun enviarComentario(contexto: Context, tipo: String, mensaje: String, imagen: Uri?, correo: String): Int = try {
    val json = JSONObject()
        .put("tipo", tipo)
        .put("mensaje", mensaje)
        .put("version", BuildConfig.VERSION_NAME)
        .put("idioma", Idioma.efectivo(contexto))
    if (correo.isNotEmpty()) json.put("correo", correo)
    if (imagen != null) {
        comprimirImagen(contexto, imagen)?.let { json.put("imagen", Base64.encodeToString(it, Base64.NO_WRAP)) }
    }
    val conexion = (URL(BuildConfig.URL_COMENTARIOS).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 15_000
        readTimeout = 30_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
    }
    conexion.outputStream.use { it.write(json.toString().toByteArray(Charsets.UTF_8)) }
    val codigo = conexion.responseCode
    conexion.disconnect()
    codigo
} catch (e: Exception) {
    -1
}
