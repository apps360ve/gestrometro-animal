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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gestrometro.animal.BuildConfig
import com.gestrometro.animal.R
import com.gestrometro.animal.actualizacion.ActualizacionViewModel
import com.gestrometro.animal.actualizacion.EstadoActualizacion

@Composable
private fun textoVersion(nombre: String, codigo: Int): String =
    if (nombre.isBlank()) stringResource(R.string.upd_version_codigo, codigo)
    else stringResource(R.string.upd_version_nombre, nombre)

/** Avisos de la actualización (hay versión nueva, descargando, ya estás al día, error…). */
@Composable
fun DialogoActualizacion(vm: ActualizacionViewModel) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    when (val e = estado) {
        EstadoActualizacion.Inactivo -> Unit

        EstadoActualizacion.Buscando -> AlertDialog(
            onDismissRequest = vm::cerrar,
            title = { Text(stringResource(R.string.upd_buscando_titulo)) },
            text = { LinearProgressIndicator(Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = vm::cerrar) { Text(stringResource(R.string.upd_cancelar)) } }
        )

        EstadoActualizacion.AlDia -> AlertDialog(
            onDismissRequest = vm::cerrar,
            title = { Text(stringResource(R.string.upd_aldia_titulo)) },
            text = { Text(stringResource(R.string.upd_aldia_texto, BuildConfig.VERSION_NAME)) },
            confirmButton = { TextButton(onClick = vm::cerrar) { Text(stringResource(R.string.upd_entendido)) } }
        )

        is EstadoActualizacion.Disponible -> AlertDialog(
            onDismissRequest = { vm.masTarde(e.info) },
            title = { Text(stringResource(R.string.upd_disponible_titulo)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(
                            R.string.upd_disponible_nueva,
                            textoVersion(e.info.versionName, e.info.versionCode),
                            BuildConfig.VERSION_NAME
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                    if (e.info.notas.isNotBlank()) Text(e.info.notas)
                    Text(
                        stringResource(R.string.upd_disponible_aviso),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { vm.descargarEInstalar(e.info) }) { Text(stringResource(R.string.upd_descargar_instalar)) }
            },
            dismissButton = { TextButton(onClick = { vm.masTarde(e.info) }) { Text(stringResource(R.string.upd_mas_tarde)) } }
        )

        is EstadoActualizacion.NecesitaPermiso -> AlertDialog(
            onDismissRequest = vm::cerrar,
            title = { Text(stringResource(R.string.upd_permiso_titulo)) },
            text = {
                Text(stringResource(R.string.upd_permiso_texto))
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = vm::abrirPermiso) { Text(stringResource(R.string.upd_abrir_ajustes)) }
                    Button(onClick = { vm.descargarEInstalar(e.info) }) { Text(stringResource(R.string.upd_continuar)) }
                }
            },
            dismissButton = { TextButton(onClick = vm::cerrar) { Text(stringResource(R.string.upd_cancelar)) } }
        )

        is EstadoActualizacion.Descargando -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.upd_descargando_titulo)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (e.progreso > 0f) {
                        LinearProgressIndicator(progress = { e.progreso }, modifier = Modifier.fillMaxWidth())
                        Text(stringResource(R.string.upd_progreso, (e.progreso * 100).toInt()))
                    } else {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = { TextButton(onClick = vm::cerrar) { Text(stringResource(R.string.upd_cancelar)) } }
        )

        is EstadoActualizacion.Error -> AlertDialog(
            onDismissRequest = vm::cerrar,
            title = { Text(stringResource(R.string.upd_error_titulo)) },
            text = { Text(e.mensaje) },
            confirmButton = { TextButton(onClick = { vm.cerrar(); vm.buscar(manual = true) }) { Text(stringResource(R.string.upd_reintentar)) } },
            dismissButton = { TextButton(onClick = vm::cerrar) { Text(stringResource(R.string.upd_cerrar)) } }
        )
    }
}

/** Contenido de la tarjeta «Actualización de la app» en Configuración. */
@Composable
fun ContenidoActualizacion(vm: ActualizacionViewModel) {
    val auto by vm.buscarAuto.collectAsStateWithLifecycle()
    Text(
        stringResource(R.string.upd_version_instalada, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold
    )
    Button(onClick = { vm.buscar(manual = true) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.upd_buscar))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.upd_buscar_al_abrir),
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            style = MaterialTheme.typography.bodyMedium
        )
        Switch(checked = auto, onCheckedChange = vm::cambiarBuscarAuto)
    }
    Text(
        stringResource(R.string.upd_privacidad_nota),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
