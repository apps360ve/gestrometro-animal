package com.gestrometro.animal.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.gestrometro.animal.CalcState
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.Preferencias
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.PerfilGestacion
import com.gestrometro.animal.domain.Resultado
import com.gestrometro.animal.domain.calcular
import com.gestrometro.animal.domain.corto
import com.gestrometro.animal.domain.diaSemana
import com.gestrometro.animal.domain.mesAnio
import com.gestrometro.animal.domain.largo
import java.time.LocalDate

@Composable
fun CalculadoraScreen(
    calc: CalcState,
    animales: List<Animal>,
    onCambioCalc: ((CalcState) -> CalcState) -> Unit,
    onGuardarEnRebano: () -> Unit,
    onRegistroRapido: (arete: String, alerta: Boolean, perfil: PerfilGestacion, resultado: Resultado) -> Unit,
    onAlternarRecordatorio: (Animal) -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val hoy = remember { LocalDate.now() }
    val perfil = calc.perfil()
    val resultado = perfil?.let { calcular(it, calc.monta, hoy) }
    val registrado = animales.firstOrNull { it.id == calc.animalRegistradoId }

    var mostrarDialogo by remember { mutableStateOf(false) }
    var accionPendiente by remember { mutableStateOf<(() -> Unit)?>(null) }

    val msgSinPermiso = stringResource(R.string.calc_sin_permiso_notificaciones)
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (!concedido) {
            Toast.makeText(
                contexto,
                msgSinPermiso,
                Toast.LENGTH_LONG
            ).show()
        }
        accionPendiente?.invoke()
        accionPendiente = null
    }

    fun alPulsarCampanita() {
        val accion: () -> Unit = {
            if (registrado != null) {
                onAlternarRecordatorio(registrado)
            } else {
                mostrarDialogo = true
            }
        }
        val necesitaPermiso = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (necesitaPermiso) {
            accionPendiente = accion
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            accion()
        }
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
        // ---------- Entradas ----------
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.calc_datos_hembra), style = MaterialTheme.typography.titleMedium)
                val especieElegida = Especies.porId(calc.especieId)
                FotoEspecie(
                    especieId = especieElegida.id,
                    emoji = especieElegida.emoji,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp),
                    tamanoEmoji = 44.sp
                )
                Text(
                    stringResource(
                        R.string.calc_foto_referencial,
                        nombreEspecieDeId(especieElegida.id, especieElegida.nombre)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                EspecieSelector(calc, onCambioCalc)
                Text(stringResource(R.string.calc_fecha_monta), style = MaterialTheme.typography.labelLarge)
                SelectorFecha(
                    fecha = calc.monta,
                    hoy = hoy,
                    onFecha = { f -> onCambioCalc { it.copy(montaEpochDay = f.toEpochDay()) } }
                )
                if (perfil != null) {
                    Text(
                        stringResource(
                            R.string.calc_gestacion_de,
                            nombreEspecieUi(perfil.nombre).lowercase(),
                            perfil.promedio,
                            perfil.minimo,
                            perfil.maximo
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (perfil == null || resultado == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(
                    stringResource(R.string.calc_completa_personalizada),
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            TarjetaResultado(
                perfil = perfil,
                resultado = resultado,
                recordatorioActivo = registrado?.recordatorioActivo == true,
                onCampanita = ::alPulsarCampanita,
                onGuardarEnRebano = onGuardarEnRebano
            )
            HitosSugeridos(perfil, calc.monta, resultado, hoy)
        }

        Text(
            stringResource(R.string.calc_referencia_aviso),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(32.dp))
    }

    if (mostrarDialogo && perfil != null && resultado != null) {
        DialogoRegistroRapido(
            diasAnticipacion = Preferencias.diasAnticipacion(contexto),
            onCancelar = { mostrarDialogo = false },
            onGuardar = { arete, alerta ->
                onRegistroRapido(arete, alerta, perfil, resultado)
                mostrarDialogo = false
            }
        )
    }
}

@Composable
private fun TarjetaResultado(
    perfil: PerfilGestacion,
    resultado: Resultado,
    recordatorioActivo: Boolean,
    onCampanita: () -> Unit,
    onGuardarEnRebano: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.calc_fecha_probable_parto),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCampanita) {
                    Icon(
                        imageVector = if (recordatorioActivo) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                        contentDescription = if (recordatorioActivo) {
                            stringResource(R.string.calc_desactivar_recordatorio)
                        } else {
                            stringResource(R.string.calc_activar_recordatorio)
                        },
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColumnaFecha(
                    etiqueta = stringResource(R.string.calc_minima),
                    fecha = resultado.fechaMinima,
                    dias = perfil.minimo,
                    destacada = false,
                    modifier = Modifier.weight(1f)
                )
                ColumnaFecha(
                    etiqueta = stringResource(R.string.calc_exacta),
                    fecha = resultado.fechaPromedio,
                    dias = perfil.promedio,
                    destacada = true,
                    modifier = Modifier.weight(1.25f)
                )
                ColumnaFecha(
                    etiqueta = stringResource(R.string.calc_maxima),
                    fecha = resultado.fechaMaxima,
                    dias = perfil.maximo,
                    destacada = false,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                stringResource(
                    R.string.calc_explicacion_fechas,
                    perfil.promedio,
                    perfil.minimo,
                    perfil.maximo
                ),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            val textoRestante = when {
                resultado.diasRestantes > 0 ->
                    stringResource(R.string.calc_faltan, textoDias(resultado.diasRestantes))
                resultado.diasRestantes == 0L -> stringResource(R.string.calc_hoy_es_parto)
                else -> stringResource(R.string.calc_pasaron, textoDias(-resultado.diasRestantes))
            }
            Text(
                textoRestante,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            LinearProgressIndicator(
                progress = { resultado.progreso },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Round
            )
            Text(
                stringResource(
                    R.string.calc_progreso,
                    resultado.diaActual,
                    perfil.promedio,
                    (resultado.progreso * 100).toInt()
                ),
                style = MaterialTheme.typography.bodyMedium
            )

            if (resultado.superaMaximo) {
                Text(
                    stringResource(R.string.calc_supera_maximo),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(onClick = onGuardarEnRebano, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.calc_guardar_en_rebano))
            }
        }
    }
}

@Composable
private fun ColumnaFecha(
    etiqueta: String,
    fecha: LocalDate,
    dias: Int,
    destacada: Boolean,
    modifier: Modifier = Modifier
) {
    // Escala con el ancho de pantalla: más chica en teléfonos pequeños, algo mayor en pantallas anchas.
    val factor = (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 360f).coerceIn(0.85f, 1.2f)
    val fondo = if (destacada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val texto = if (destacada) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(fondo)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = texto, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(fecha.diaSemana(), style = MaterialTheme.typography.labelSmall, color = texto)
        Text(
            fecha.dayOfMonth.toString(),
            fontSize = (if (destacada) 28f else 22f).times(factor).sp,
            fontWeight = FontWeight.ExtraBold,
            color = texto
        )
        Text(fecha.mesAnio(), style = MaterialTheme.typography.bodySmall, color = texto, textAlign = TextAlign.Center)
        Text(
            textoDias(dias.toLong()),
            style = MaterialTheme.typography.labelSmall,
            color = texto.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HitosSugeridos(perfil: PerfilGestacion, monta: LocalDate, resultado: Resultado, hoy: LocalDate) {
    val lista = Especies.hitosPara(perfil)
    TarjetaPlegable(
        titulo = stringResource(R.string.calc_cuidados_titulo),
        icono = Icons.Filled.MedicalServices,
        resumen = stringResource(R.string.calc_cuidados_subtitulo_corto, nombreEspecieUi(perfil.nombre).lowercase()),
        insignia = lista.size.toString(),
        abiertaInicial = false
    ) {
            Especies.hitosPara(perfil)
                .map { it to it.fecha(monta, resultado.fechaPromedio) }
                .sortedBy { it.second }
                .forEach { (hito, fecha) ->
                    val pasado = !fecha.isAfter(hoy)
                    val descripcionHito = if (hito.desdeMonta) {
                        stringResource(R.string.calc_hito_tras_monta, textoDias(hito.dias.toLong()))
                    } else {
                        stringResource(R.string.calc_hito_antes_parto, textoDias(hito.dias.toLong()))
                    }
                    val lineaFecha = stringResource(
                        if (pasado) R.string.calc_hito_fecha_pasada else R.string.calc_hito_fecha,
                        descripcionHito,
                        fecha.corto()
                    )
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            if (pasado) Icons.Filled.Schedule else Icons.Filled.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 10.dp, top = 2.dp).size(18.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(textoHito(hito.nombre), fontWeight = FontWeight.SemiBold)
                            Text(textoHito(hito.detalle), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                lineaFecha,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
    }
}

@Composable
private fun DialogoRegistroRapido(
    diasAnticipacion: Int,
    onCancelar: () -> Unit,
    onGuardar: (arete: String, alerta: Boolean) -> Unit
) {
    var arete by remember { mutableStateOf("") }
    var alerta by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.calc_registrar_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = arete,
                    onValueChange = { arete = it },
                    label = { Text(stringResource(R.string.calc_arete_nombre)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.calc_alerta_parto), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.calc_aviso_antes, textoDias(diasAnticipacion.toLong())),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(checked = alerta, onCheckedChange = { alerta = it })
                }
                Icon(
                    imageVector = if (alerta) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(arete, alerta) }, enabled = arete.isNotBlank()) {
                Text(stringResource(R.string.calc_guardar))
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.calc_cancelar)) } }
    )
}
