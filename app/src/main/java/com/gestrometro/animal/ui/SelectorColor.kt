package com.gestrometro.animal.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Preferencias
import com.gestrometro.animal.ui.theme.VerdePredeterminado

private class ColorPreset(@StringRes val nombre: Int, val color: Color, val predeterminado: Boolean = false)

private val PRESETS = listOf(
    ColorPreset(R.string.color_verde, VerdePredeterminado, predeterminado = true),
    ColorPreset(R.string.color_azul, Color(0xFF1565C0)),
    ColorPreset(R.string.color_morado, Color(0xFF6A1B9A)),
    ColorPreset(R.string.color_rosa, Color(0xFFD81B60)),
    ColorPreset(R.string.color_rojo, Color(0xFFC62828)),
    ColorPreset(R.string.color_naranja, Color(0xFFEF6C00)),
    ColorPreset(R.string.color_amarillo, Color(0xFFFDD835)),
    ColorPreset(R.string.color_grafito, Color(0xFF37474F))
)

/**
 * Contenido de la tarjeta «Apariencia»: modo (sistema / claro / nocturno) y color de la app.
 * [colorActual] null = verde predeterminado. Los cambios se aplican al instante.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SelectorApariencia(
    modoActual: Int,
    onCambiarModo: (Int) -> Unit,
    colorActual: Int?,
    onCambiarColor: (Int?) -> Unit
) {
    // ---- Modo de pantalla (menú desplegable) ----
    Text(stringResource(R.string.color_modo_pantalla), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    CampoMenu(
        opciones = listOf(
            Preferencias.MODO_SISTEMA.toString() to stringResource(R.string.color_modo_sistema),
            Preferencias.MODO_CLARO.toString() to stringResource(R.string.color_modo_claro),
            Preferencias.MODO_OSCURO.toString() to stringResource(R.string.color_modo_nocturno)
        ),
        seleccionada = modoActual.toString(),
        onElegir = { onCambiarModo(it.toInt()) }
    )
    Text(
        when (modoActual) {
            Preferencias.MODO_CLARO -> stringResource(R.string.color_desc_claro)
            Preferencias.MODO_OSCURO -> stringResource(R.string.color_desc_nocturno)
            else -> stringResource(R.string.color_desc_sistema)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    // ---- Color de la app: una sola fila de puntos ----
    Text(stringResource(R.string.color_color_app), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    var abierto by remember { mutableStateOf(false) }
    val presetActual = PRESETS.firstOrNull { if (it.predeterminado) colorActual == null else colorActual == it.color.toArgb() }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        PRESETS.forEach { p ->
            val seleccionado = p === presetActual && !abierto
            Punto(
                nombre = stringResource(p.nombre),
                fondo = Brush.linearGradient(listOf(p.color, p.color)),
                anillo = p.color,
                seleccionado = seleccionado,
                onClick = { abierto = false; onCambiarColor(if (p.predeterminado) null else p.color.toArgb()) }
            )
        }
        Punto(
            nombre = stringResource(R.string.color_personalizado),
            fondo = Brush.sweepGradient(listOf(Color(0xFFF44336), Color(0xFFFFC107), Color(0xFF4CAF50), Color(0xFF03A9F4), Color(0xFF673AB7), Color(0xFFE91E63), Color(0xFFF44336))),
            anillo = MaterialTheme.colorScheme.onSurfaceVariant,
            seleccionado = abierto || (presetActual == null && colorActual != null),
            onClick = { abierto = !abierto }
        )
    }
    val nombreActual = presetActual?.let { stringResource(it.nombre) } ?: stringResource(R.string.color_personalizado)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.color_seleccionado, nombreActual), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { abierto = false; onCambiarColor(null) }, enabled = colorActual != null) {
            Text(stringResource(R.string.color_restablecer))
        }
    }

    // ---- Color personalizado (plegable) ----
    AnimatedVisibility(visible = abierto) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val hsvInicial = remember(colorActual) {
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(colorActual ?: VerdePredeterminado.toArgb(), hsv)
                hsv
            }
            var tono by remember(colorActual) { mutableFloatStateOf(hsvInicial[0]) }
            var saturacion by remember(colorActual) { mutableFloatStateOf(hsvInicial[1].coerceAtLeast(0.4f)) }
            var brillo by remember(colorActual) { mutableFloatStateOf(hsvInicial[2].coerceIn(0.3f, 1f)) }
            val personalizado = Color.hsv(tono.coerceIn(0f, 360f), saturacion.coerceIn(0f, 1f), brillo.coerceIn(0f, 1f))
            val arcoiris = remember { Brush.horizontalGradient(List(7) { Color.hsv(it * 60f, 1f, 1f) }) }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(personalizado)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.color_vista_previa),
                    color = if (personalizado.luminance() > 0.5f) Color.Black else Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
            Text(stringResource(R.string.color_tono), style = MaterialTheme.typography.labelMedium)
            Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(arcoiris)
                )
                Slider(
                    value = tono, onValueChange = { tono = it }, valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    )
                )
            }
            Text(stringResource(R.string.color_intensidad), style = MaterialTheme.typography.labelMedium)
            Slider(value = saturacion, onValueChange = { saturacion = it }, valueRange = 0.4f..1f)
            Text(stringResource(R.string.color_luminosidad), style = MaterialTheme.typography.labelMedium)
            Slider(value = brillo, onValueChange = { brillo = it }, valueRange = 0.3f..1f)
            Button(onClick = { onCambiarColor(personalizado.toArgb()) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.color_aplicar))
            }
        }
    }
}

@Composable
private fun Punto(nombre: String, fondo: Brush, anillo: Color, seleccionado: Boolean, onClick: () -> Unit) {
    val descripcion = stringResource(R.string.color_desc_muestra, nombre)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = descripcion }
            .then(if (seleccionado) Modifier.border(2.dp, anillo, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(if (seleccionado) 26.dp else 30.dp)
                .clip(CircleShape)
                .background(fondo)
        )
    }
}

/** Resumen de una línea de la tarjeta «Apariencia», p. ej. «Verde · Sistema». */
@Composable
fun resumenApariencia(modoActual: Int, colorActual: Int?): String {
    val color = PRESETS.firstOrNull { if (it.predeterminado) colorActual == null else colorActual == it.color.toArgb() }
        ?.let { stringResource(it.nombre) } ?: stringResource(R.string.color_personalizado)
    val modo = stringResource(
        when (modoActual) {
            Preferencias.MODO_CLARO -> R.string.color_modo_claro
            Preferencias.MODO_OSCURO -> R.string.color_modo_nocturno
            else -> R.string.color_modo_sistema
        }
    )
    return "$color · $modo"
}
