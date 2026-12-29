package com.gestrometro.animal.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private class Dato(val etiqueta: String, val valor: String, val copiable: Boolean = true, val copia: String = valor)

private val BINANCE = listOf(Dato("Binance ID", "87205556"))

private val AIRTM = listOf(Dato("Usuario", "alexyp"))

private val USA = listOf(
    Dato("Beneficiario", "Alexy Jose Perez Perez"),
    Dato("Dirección del beneficiario", "Buena Vista, Trujillo, Venezuela, Buena Vista, TRUJILLO 3101, VE"),
    Dato("Banco", "Lead Bank"),
    Dato("Tipo de cuenta", "Corriente (USD)"),
    Dato("Número de cuenta", "212547455664"),
    Dato("Routing", "101019644"),
    Dato("Dirección del banco", "1801 Main St., Kansas City, MO 64108")
)

private val PAGO_MOVIL = listOf(
    Dato("Banco", "Banco Venezolano de Crédito (0104)", copiable = false),
    Dato("Cédula", "V-27029576", copia = "27029576"),
    Dato("Teléfono", "0426-2785648", copia = "04262785648")
)

private const val PAGO_MOVIL_RAPIDO = "0104 04262785648 27029576"

/** Pantalla «Apoyar la app»: solo se muestra en la versión descargada fuera de Google Play. */
@Composable
fun DonacionesScreen(modifier: Modifier = Modifier) {
    val portapapeles = LocalClipboardManager.current
    val contexto = LocalContext.current
    fun copiar(texto: String) {
        portapapeles.setText(AnnotatedString(texto))
        Toast.makeText(contexto, "Copiado", Toast.LENGTH_SHORT).show()
    }

    var abierto by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("💛", fontSize = 64.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        TerminalMensaje()
        Button(
            onClick = { abierto = !abierto },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF2D35B), contentColor = Color(0xFF2B2B2B))
        ) {
            Text(if (abierto) "Ocultar formas de colaborar" else "Colaborar 🙌", style = MaterialTheme.typography.titleMedium)
        }
        AnimatedVisibility(visible = abierto) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "Elige la forma que te quede más cómoda. Toca «Copiar» y pega el dato en tu app de pagos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                TarjetaConfig("Binance Pay") { Datos(BINANCE, ::copiar) }
                TarjetaConfig("Airtm") { Datos(AIRTM, ::copiar) }
                TarjetaConfig("Cuenta en USD (EE. UU.)") { Datos(USA, ::copiar) }
                TarjetaConfig("Venezuela · Pago móvil") {
                    BotonCopiarTodo { copiar(PAGO_MOVIL_RAPIDO) }
                    Datos(PAGO_MOVIL, ::copiar)
                }
            }
        }

        Text(
            "Las donaciones son voluntarias y no dan acceso a funciones adicionales.\nDesarrollada por AP",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun TerminalMensaje() {
    val verde = Color(0xFF4ADE80)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0F1115))
    ) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF1B1E24)).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(Color(0xFFFF5F57), Color(0xFFFEBC2E), Color(0xFF28C840)).forEach {
                Box(Modifier.size(12.dp).clip(CircleShape).background(it))
            }
        }
        Text(
            "$ Detestamos la experiencia que causan los anuncios, y nos comprometemos a no ponerlos nunca en la app.\n\n" +
                "$ Mantener Gestrómetro Animal (actualizaciones y mejoras) lo pagamos nosotros mismos; no tenemos patrocinadores.\n\n" +
                "$ Si Gestrómetro Animal te sirve, colabora con lo que quieras y ayúdanos a mantenerla.",
            color = verde,
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp,
            lineHeight = 24.sp,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun BotonCopiarTodo(onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.ContentCopy, contentDescription = null)
        Text("  Copiar todo")
    }
}

@Composable
private fun Datos(datos: List<Dato>, copiar: (String) -> Unit) {
    datos.forEachIndexed { i, d ->
        if (i > 0) HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(d.etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(d.valor, style = MaterialTheme.typography.bodyLarge)
            }
            if (d.copiable) {
                FilledTonalButton(onClick = { copiar(d.copia) }) { Text("Copiar") }
            }
        }
    }
}
