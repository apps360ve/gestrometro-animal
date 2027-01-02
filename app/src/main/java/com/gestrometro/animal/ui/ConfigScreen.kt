package com.gestrometro.animal.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gestrometro.animal.BuildConfig
import com.gestrometro.animal.actualizacion.ActualizacionViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import java.time.LocalDate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.gestrometro.animal.R
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import com.gestrometro.animal.data.Idioma
import com.gestrometro.animal.data.Preferencias

@Composable
fun ConfigScreen(
    onReprogramar: () -> Unit,
    onAbrirLegal: () -> Unit,
    colorActual: Int?,
    onCambiarColor: (Int?) -> Unit,
    modoActual: Int,
    onCambiarModo: (Int) -> Unit,
    idiomaActual: String,
    onCambiarIdioma: (String) -> Unit,
    ocupado: Boolean,
    onExportar: (destino: Uri, alTerminar: (String) -> Unit) -> Unit,
    onImportar: (origen: Uri, reemplazar: Boolean, alTerminar: (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val textoReprogramadas = stringResource(R.string.cfg_reprogramadas)
    val textoAjustesError = stringResource(R.string.cfg_ajustes_error)
    var dias by remember { mutableIntStateOf(Preferencias.diasAnticipacion(contexto)) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var archivoPorImportar by remember { mutableStateOf<Uri?>(null) }
    var reemplazar by remember { mutableStateOf(false) }

    val crearArchivo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_XLSX)) { uri ->
        if (uri != null) onExportar(uri) { mensaje = it }
    }
    val elegirArchivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            reemplazar = false
            archivoPorImportar = uri
        }
    }

    fun cambiarDias(nuevo: Int) {
        dias = nuevo.coerceIn(1, 30)
        Preferencias.guardarDiasAnticipacion(contexto, dias)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 640.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TarjetaPlegable(stringResource(R.string.cfg_alertas), Icons.Filled.Notifications) {
            Text(stringResource(R.string.cfg_dias_anticipacion), style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = { cambiarDias(dias - 1) }) { Text("−") }
                Text(textoDias(dias.toLong()), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { cambiarDias(dias + 1) }) { Text("+") }
            }
            Text(
                stringResource(R.string.cfg_alertas_nota),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    onReprogramar()
                    Toast.makeText(contexto, textoReprogramadas, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.cfg_reprogramar)) }
            OutlinedButton(
                onClick = {
                    try {
                        contexto.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                        Toast.makeText(contexto, textoAjustesError, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.cfg_ajustes_notif)) }
        }

        TarjetaPlegable(stringResource(R.string.cfg_respaldo), Icons.Filled.Inventory2) {
            Text(
                stringResource(R.string.cfg_respaldo_texto),
                style = MaterialTheme.typography.bodyMedium
            )
            if (ocupado) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { crearArchivo.launch("Gestrometro_respaldo_${LocalDate.now()}.xlsx") },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.cfg_exportar)) }
            OutlinedButton(
                onClick = { elegirArchivo.launch(arrayOf("*/*")) },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.cfg_importar)) }
            Text(
                stringResource(R.string.cfg_respaldo_nota),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TarjetaPlegable(
            stringResource(R.string.cfg_apariencia), Icons.Filled.Palette,
            resumen = resumenApariencia(modoActual, colorActual)
        ) {
            SelectorApariencia(modoActual, onCambiarModo, colorActual, onCambiarColor)
        }

        TarjetaPlegable(
            stringResource(R.string.cfg_idioma), Icons.Filled.Language,
            resumen = nombreIdioma(idiomaActual)
        ) {
            SelectorIdioma(idiomaActual, onCambiarIdioma)
        }

        if (BuildConfig.ACTUALIZADOR) {
            TarjetaPlegable(stringResource(R.string.cfg_actualizacion), Icons.Filled.SystemUpdate) {
                ContenidoActualizacion(viewModel<ActualizacionViewModel>())
            }
        }

        TarjetaPlegable(stringResource(R.string.pant_legal), Icons.Filled.Gavel) {
            Text(
                stringResource(R.string.cfg_legal_texto),
                style = MaterialTheme.typography.bodyMedium
            )
            if (BuildConfig.ACTUALIZADOR) {
                var contar by remember { mutableStateOf(Preferencias.contarInstalacion(contexto)) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(value = contar, role = Role.Switch) {
                            contar = it
                            Preferencias.guardarContarInstalacion(contexto, it)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.cfg_contar), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.cfg_contar_detalle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = contar, onCheckedChange = null)
                }
            }
            Button(onClick = onAbrirLegal, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cfg_legal_abrir)) }
        }
    }

    archivoPorImportar?.let { uri ->
        AlertDialog(
            onDismissRequest = { archivoPorImportar = null },
            title = { Text(stringResource(R.string.cfg_imp_titulo)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpcionImportar(
                        seleccionada = !reemplazar,
                        titulo = stringResource(R.string.cfg_imp_combinar),
                        detalle = stringResource(R.string.cfg_imp_combinar_det),
                        onClick = { reemplazar = false }
                    )
                    OpcionImportar(
                        seleccionada = reemplazar,
                        titulo = stringResource(R.string.cfg_imp_reemplazar),
                        detalle = stringResource(R.string.cfg_imp_reemplazar_det),
                        onClick = { reemplazar = true }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    archivoPorImportar = null
                    onImportar(uri, reemplazar) { mensaje = it }
                }) { Text(stringResource(if (reemplazar) R.string.cfg_imp_btn_reemplazar else R.string.cfg_imp_btn)) }
            },
            dismissButton = { TextButton(onClick = { archivoPorImportar = null }) { Text(stringResource(R.string.cfg_cancelar)) } }
        )
    }

    mensaje?.let { texto ->
        AlertDialog(
            onDismissRequest = { mensaje = null },
            title = { Text(stringResource(R.string.cfg_respaldo)) },
            text = { Text(texto) },
            confirmButton = { TextButton(onClick = { mensaje = null }) { Text(stringResource(R.string.cfg_entendido)) } }
        )
    }
}

private const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

@Composable
private fun OpcionImportar(seleccionada: Boolean, titulo: String, detalle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = seleccionada, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = seleccionada, onClick = null)
        Column(Modifier.padding(start = 8.dp)) {
            Text(titulo, fontWeight = FontWeight.SemiBold)
            Text(detalle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun TarjetaConfig(titulo: String, contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            contenido()
        }
    }
}

/** Abre un enlace o un correo; si el teléfono no tiene app para eso, avisa. */
internal fun abrirEnlace(contexto: android.content.Context, intent: Intent) {
    try {
        contexto.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(contexto, Idioma.envolver(contexto).getString(R.string.cfg_sin_app), Toast.LENGTH_LONG).show()
    }
}

internal fun intentWeb(url: String) = Intent(Intent.ACTION_VIEW, Uri.parse(url))

/** Nombres de cada idioma en su propio idioma (así se reconocen aunque la app esté en otro). */
private val NOMBRES_IDIOMA = listOf("es" to "Español", "en" to "English", "pt" to "Português", "fr" to "Français")

@Composable
private fun nombreIdioma(codigo: String): String =
    if (codigo == Idioma.AUTO) stringResource(R.string.cfg_idioma_auto)
    else NOMBRES_IDIOMA.firstOrNull { it.first == codigo }?.second ?: codigo

@Composable
private fun SelectorIdioma(actual: String, onCambiar: (String) -> Unit) {
    Text(stringResource(R.string.cfg_idioma_ayuda), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    val opciones = listOf(Idioma.AUTO to stringResource(R.string.cfg_idioma_auto)) + NOMBRES_IDIOMA
    CampoMenu(opciones = opciones, seleccionada = actual, onElegir = onCambiar)
}
