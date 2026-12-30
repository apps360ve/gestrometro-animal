package com.gestrometro.animal.ui

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gestrometro.animal.R
import com.gestrometro.animal.domain.Especies
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Un dato de pago: [valor] es lo que se ve y [copia] lo que se copia (si [copiable]). */
private class Dato(
    @StringRes val etiqueta: Int,
    val valor: String,
    val copiable: Boolean = true,
    val copia: String = valor,
    @StringRes val valorRes: Int? = null
)

private val BINANCE = listOf(Dato(R.string.don_l_binance_id, "87205556"))
private val AIRTM = listOf(Dato(R.string.don_l_usuario, "alexyp"))
private val USA = listOf(
    Dato(R.string.don_l_beneficiario, "Alexy Jose Perez Perez"),
    Dato(R.string.don_l_banco, "Lead Bank"),
    Dato(R.string.don_l_tipo, "", valorRes = R.string.don_v_corriente, copia = "Corriente"),
    Dato(R.string.don_l_cuenta, "212547455664"),
    Dato(R.string.don_l_routing, "101019644")
)
private val PAGO_MOVIL = listOf(
    Dato(R.string.don_l_banco, "Banco Venezolano de Crédito (0104)", copiable = false),
    Dato(R.string.don_l_cedula, "V-27029576", copia = "27029576"),
    Dato(R.string.don_l_telefono, "0426-2785648", copia = "04262785648")
)
private const val PAGO_MOVIL_RAPIDO = "0104 04262785648 27029576"

private val FONDO_BURBUJA = Color(0xFFFFF8DC)
private val BORDE_BURBUJA = Color(0xFFEFDFA0)
private val TEXTO_BURBUJA = Color(0xFF2B2B2B)

/** Pantalla «Apoyar la app»: solo se muestra en la versión descargada fuera de Google Play. */
@Composable
fun DonacionesScreen(modifier: Modifier = Modifier) {
    val portapapeles = LocalClipboardManager.current
    val contexto = LocalContext.current
    val textoCopiado = stringResource(R.string.don_copiado)
    fun copiar(texto: String) {
        portapapeles.setText(AnnotatedString(texto))
        Toast.makeText(contexto, textoCopiado, Toast.LENGTH_SHORT).show()
    }

    var abierto by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CorazonGiratorio()
        Text(
            stringResource(R.string.don_gira),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        MensajeEscribiendose()

        Button(
            onClick = { abierto = !abierto },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF2D35B), contentColor = Color(0xFF2B2B2B))
        ) {
            Text(
                stringResource(if (abierto) R.string.don_ocultar else R.string.don_colaborar),
                style = MaterialTheme.typography.titleMedium
            )
        }
        AnimatedVisibility(visible = abierto) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    stringResource(R.string.don_elige),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                TarjetaConfig("Binance Pay") { Datos(BINANCE, ::copiar) }
                TarjetaConfig("Airtm") { Datos(AIRTM, ::copiar) }
                TarjetaConfig(stringResource(R.string.don_usd)) { Datos(USA, ::copiar) }
                TarjetaConfig(stringResource(R.string.don_pm)) {
                    FilledTonalButton(onClick = { copiar(PAGO_MOVIL_RAPIDO) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.don_copiar_todo))
                    }
                    Datos(PAGO_MOVIL, ::copiar)
                }
            }
        }

        Text(
            stringResource(R.string.don_nota) + "\nAP",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        )
    }
}

/** Corazón con los animales que calcula la app girando alrededor; se puede girar con el dedo. */
@Composable
private fun CorazonGiratorio() {
    val animales = remember { Especies.catalogo.map { it.emoji } }
    var giro by remember { mutableFloatStateOf(0f) }
    var velocidad by remember { mutableFloatStateOf(0.15f) }
    var arrastrando by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            androidx.compose.runtime.withFrameNanos { _ ->
                if (!arrastrando) {
                    giro += velocidad
                    velocidad = if (abs(velocidad) > 0.25f) velocidad * 0.97f else 0.15f
                }
            }
        }
    }

    val escala = 1f + min(abs(velocidad), 12f) * 0.012f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { arrastrando = true },
                    onDragEnd = { arrastrando = false },
                    onDragCancel = { arrastrando = false }
                ) { cambio, _ ->
                    val centro = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                    val antes = cambio.previousPosition - centro
                    val ahora = cambio.position - centro
                    var d = ((atan2(ahora.y, ahora.x) - atan2(antes.y, antes.x)) * 180f / PI.toFloat())
                    if (d > 180f) d -= 360f
                    if (d < -180f) d += 360f
                    giro += d
                    velocidad = d
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { velocidad = if (velocidad >= 0f) 9f else -9f })
            },
        contentAlignment = Alignment.Center
    ) {
        Text("💛", fontSize = 44.sp, modifier = Modifier.graphicsLayer { scaleX = escala; scaleY = escala })
        animales.forEachIndexed { i, emoji ->
            val angulo = (giro + i * 360f / animales.size) * PI.toFloat() / 180f
            Text(
                emoji,
                fontSize = 22.sp,
                modifier = Modifier.offset {
                    val radio = 58.dp.toPx()
                    IntOffset((cos(angulo) * radio).roundToInt(), (sin(angulo) * radio).roundToInt())
                }
            )
        }
    }
}

/** Burbuja de chat donde el mensaje de AP se va escribiendo letra por letra. */
@Composable
private fun MensajeEscribiendose() {
    val completo = stringResource(R.string.don_msg1) + "\n\n" +
        stringResource(R.string.don_msg2) + "\n\n" + stringResource(R.string.don_msg3)
    var terminado by rememberSaveable { mutableStateOf(false) }
    var pos by remember { mutableIntStateOf(if (terminado) completo.length else 0) }

    LaunchedEffect(completo) {
        if (terminado) { pos = completo.length; return@LaunchedEffect }
        pos = 0
        delay(1400)
        while (pos < completo.length) {
            val c = completo[pos]
            pos++
            delay(
                when (c) {
                    '.', '!', '?', '…' -> 420L
                    ',', ';', ':' -> 190L
                    '\n' -> 300L
                    else -> (26..60).random().toLong()
                }
            )
        }
        terminado = true
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) { Text("AP", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                Column {
                    Text("AP", fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.don_rol),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp))
                    .background(FONDO_BURBUJA)
                    .padding(16.dp)
                    .pointerInput(Unit) { detectTapGestures(onTap = { pos = completo.length; terminado = true }) }
            ) {
                val texto = when {
                    pos == 0 -> stringResource(R.string.don_escribiendo)
                    pos < completo.length -> completo.substring(0, pos) + "▍"
                    else -> completo
                }
                Text(
                    texto,
                    color = if (pos == 0) Color(0xFF8A6D00) else TEXTO_BURBUJA,
                    fontSize = if (pos == 0) 13.sp else 15.5.sp,
                    lineHeight = if (pos == 0) 18.sp else 25.sp
                )
            }
        }
    }
}

@Composable
private fun Datos(datos: List<Dato>, copiar: (String) -> Unit) {
    val textoCopiar = stringResource(R.string.don_copiar)
    datos.forEachIndexed { i, d ->
        if (i > 0) HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(d.etiqueta),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(d.valorRes?.let { stringResource(it) } ?: d.valor, style = MaterialTheme.typography.bodyLarge)
            }
            if (d.copiable) {
                FilledTonalButton(onClick = { copiar(d.copia) }) { Text(textoCopiar) }
            }
        }
    }
}
