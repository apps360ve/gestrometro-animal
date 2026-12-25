package com.gestrometro.animal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gestrometro.animal.BuildConfig
import com.gestrometro.animal.actualizacion.ActualizacionViewModel
import com.gestrometro.animal.actualizacion.EstadoActualizacion

private fun textoVersion(nombre: String, codigo: Int) =
    if (nombre.isBlank()) "versión $codigo" else "versión $nombre"

/** Avisos de la actualización (hay versión nueva, descargando, ya estás al día, error…). */
@Composable
fun DialogoActualizacion(vm: ActualizacionViewModel) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    when (val e = estado) {
        EstadoActualizacion.Inactivo -> Unit

        EstadoActualizacion.Buscando -> AlertDialog(
            onDismissRequest = vm::cerrar,
            title = { Text("Buscando actualización") },
            text = { LinearProgressIndicator(Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = vm::cerrar) { Text("Cancelar") } }
        )

        EstadoActualizacion.AlDia -> AlertDialog(
            onDismissRequest = vm::cerrar,
            title = { Text("Ya tienes la última versión") },
            text = { Text("Gestrómetro Animal ${BuildConfig.VERSION_NAME} está al día.") },
            confirmButton = { TextButton(onClick = vm::cerrar) { Text("Entendido") } }
        )

        is EstadoActualizacion.Disponible -> AlertDialog(
            onDismissRequest = { vm.masTarde(e.info) },
            title = { Text("Hay una actualización") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Nueva ${textoVersion(e.info.versionName, e.info.versionCode)} " +
                            "(tienes la ${BuildConfig.VERSION_NAME}).",
                        fontWeight = FontWeight.SemiBold
                    )
                    if (e.info.notas.isNotBlank()) Text(e.info.notas)
                    Text(
                        "Tus animales y registros se conservan. Android te pedirá confirmar la instalación.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { vm.descargarEInstalar(e.info) }) { Text("Descargar e instalar") }
            },
            dismissButton = { TextButton(onClick = { vm.masTarde(e.info) }) { Text("Más tarde") } }
        )

        is EstadoActualizacion.NecesitaPermiso -> AlertDialog(
            onDismissRequest = vm::cerrar,
            title = { Text("Permitir la instalación") },
            text = {
                Text(
                    "Para instalar la actualización, Android necesita que permitas a Gestrómetro Animal " +
                        "instalar aplicaciones. Toca «Abrir ajustes», activa la opción, vuelve a la app " +
                        "y toca «Continuar»."
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = vm::abrirPermiso) { Text("Abrir ajustes") }
                    Button(onClick = { vm.descargarEInstalar(e.info) }) { Text("Continuar") }
                }
            },
            dismissButton = { TextButton(onClick = vm::cerrar) { Text("Cancelar") } }
        )

        is EstadoActualizacion.Descargando -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Descargando actualización") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (e.progreso > 0f) {
                        LinearProgressIndicator(progress = { e.progreso }, modifier = Modifier.fillMaxWidth())
                        Text("${(e.progreso * 100).toInt()} %")
                    } else {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = { TextButton(onClick = vm::cerrar) { Text("Cancelar") } }
        )

        is EstadoActualizacion.Error -> AlertDialog(
            onDismissRequest = vm::cerrar,
            title = { Text("No se pudo actualizar") },
            text = { Text(e.mensaje) },
            confirmButton = { TextButton(onClick = { vm.cerrar(); vm.buscar(manual = true) }) { Text("Reintentar") } },
            dismissButton = { TextButton(onClick = vm::cerrar) { Text("Cerrar") } }
        )
    }
}

/** Contenido de la tarjeta «Actualización de la app» en Configuración. */
@Composable
fun ContenidoActualizacion(vm: ActualizacionViewModel) {
    val auto by vm.buscarAuto.collectAsStateWithLifecycle()
    Text(
        "Versión instalada: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold
    )
    Button(onClick = { vm.buscar(manual = true) }, modifier = Modifier.fillMaxWidth()) {
        Text("Buscar actualización")
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Buscar al abrir la app",
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            style = MaterialTheme.typography.bodyMedium
        )
        Switch(checked = auto, onCheckedChange = vm::cambiarBuscarAuto)
    }
    Text(
        "Solo se consulta un archivo público con el número de la última versión. " +
            "No se envía ningún dato tuyo ni de tus animales. Android siempre te pide confirmar la instalación.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
