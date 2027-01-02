package com.gestrometro.animal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.clearAndSetSemantics
import coil.compose.AsyncImage
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.CicloMonta
import com.gestrometro.animal.data.Parto
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material3.OutlinedTextField
import com.gestrometro.animal.data.ControlVet
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.corto
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Registro de un animal: estado, cuidados y controles de su gestación actual, botón «Repitió celo»
 * (o «Registrar nueva monta» si está esperando) e historial de montas anteriores.
 */
@Composable
fun FichaAnimalScreen(
    animal: Animal,
    controles: List<ControlVet>,
    ciclos: List<CicloMonta>,
    partos: List<Parto>,
    onParto: (LocalDate, Int, Int, Int, String?) -> Unit,
    onMarcar: (clave: String, fecha: LocalDate) -> Unit,
    onQuitar: (clave: String) -> Unit,
    onRepitioCelo: (LocalDate) -> Unit,
    onNuevaMonta: (LocalDate, String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val hoy = remember { LocalDate.now() }
    var dialogoCelo by remember { mutableStateOf(false) }
    var dialogoMonta by remember { mutableStateOf(false) }
    var dialogoParto by remember { mutableStateOf(false) }
    var porMarcar by remember { mutableStateOf<String?>(null) }

    val monta = animal.fechaMonta.aFecha()
    val parto = animal.fechaProbableParto.aFecha()
    val promedio = ChronoUnit.DAYS.between(monta, parto).toInt().coerceAtLeast(1)
    val hitos = remember(animal.especie, promedio) { Especies.hitosDe(animal.especie, promedio) }
    val hechos = controles.filter { it.animalId == animal.id }.associate { it.clave to it.fechaRealizada.aFecha() }
    val propios = ciclos.filter { it.animalId == animal.id }.sortedByDescending { it.fechaMonta }
    val propiosPartos = partos.filter { it.animalId == animal.id }.sortedByDescending { it.fechaParto }
    val restantes = ChronoUnit.DAYS.between(hoy, parto)
    val diaActual = ChronoUnit.DAYS.between(monta, hoy).toInt().coerceIn(0, promedio)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 640.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ---------- Encabezado ----------
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (animal.fotoUri != null) {
                            AsyncImage(
                                model = animal.fotoUri,
                                contentDescription = stringResource(R.string.animales_foto_de, animal.titulo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            FotoEspecie(
                                especieId = Especies.porNombre(animal.especie)?.id,
                                emoji = Especies.emojiDe(animal.especie),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(animal.titulo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            nombreEspecieUi(animal.especie) +
                                (animal.corralNumero?.let { " · " + stringResource(R.string.animales_corral, it) } ?: ""),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        animal.raza?.let { Text(stringResource(R.string.animales_raza, it), style = MaterialTheme.typography.bodySmall) }
                        if (animal.estadoGestacion) {
                            Text(
                                when {
                                    restantes > 0 -> stringResource(R.string.animales_parto_faltan, parto.corto(), textoDias(restantes))
                                    restantes == 0L -> stringResource(R.string.animales_parto_hoy, parto.corto())
                                    else -> stringResource(R.string.animales_parto_pasaron, parto.corto(), textoDias(-restantes))
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else if (animal.esperandoMonta) {
                            Text(
                                stringResource(R.string.animales_esperando_monta),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(stringResource(R.string.animales_parida_fue, parto.corto()), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (animal.estadoGestacion) {
                    LinearProgressIndicator(
                        progress = { diaActual.toFloat() / promedio },
                        modifier = Modifier.fillMaxWidth(),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    Text(
                        stringResource(R.string.ficha_progreso, diaActual, promedio, monta.corto()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { dialogoParto = true }, modifier = Modifier.fillMaxWidth()) {
                        MadreYCria(Especies.emojiDe(animal.especie))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ficha_registrar_parto))
                    }
                    OutlinedButton(onClick = { dialogoCelo = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ficha_repitio_celo))
                    }
                } else if (animal.esperandoMonta) {
                    val celo = propios.firstOrNull()?.fechaRepitioCelo?.aFecha()
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            if (celo != null) stringResource(R.string.ficha_espera_titulo, celo.corto())
                            else stringResource(R.string.animales_esperando_monta),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            stringResource(R.string.ficha_espera_texto),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Button(onClick = { dialogoMonta = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ficha_registrar_monta))
                    }
                } else {
                    Button(onClick = { dialogoMonta = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ficha_registrar_monta))
                    }
                }
            }
        }

        // ---------- Historial de partos ----------
        TarjetaPlegable(
            titulo = stringResource(R.string.ficha_partos),
            icono = Icons.Filled.ChildCare,
            iconoPersonalizado = { Text(Especies.emojiDe(animal.especie), fontSize = androidx.compose.ui.unit.TextUnit(18f, androidx.compose.ui.unit.TextUnitType.Sp)) },
            insignia = propiosPartos.size.toString(),
            abiertaInicial = propiosPartos.isNotEmpty()
        ) {
            if (propiosPartos.isEmpty()) {
                Text(
                    stringResource(R.string.ficha_partos_vacio),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(stringResource(R.string.ficha_partos_acumulado), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        R.string.ficha_cifra_crias to propiosPartos.sumOf { it.total },
                        R.string.ficha_cifra_machos to propiosPartos.sumOf { it.machos },
                        R.string.ficha_cifra_hembras to propiosPartos.sumOf { it.hembras },
                        R.string.ficha_cifra_muertas to propiosPartos.sumOf { it.muertas }
                    ).forEach { (etiqueta, n) ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(n.toString(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(etiqueta), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
                propiosPartos.forEach { p ->
                    Column {
                        Text(stringResource(R.string.ficha_parto_titulo, p.fechaParto.aFecha().corto()), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.ficha_parto_detalle, p.total, p.machos, p.hembras, p.muertas),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            stringResource(R.string.ficha_parto_monta, p.fechaMonta.aFecha().corto()) +
                                (p.servicioCon?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        p.notas?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }

        // ---------- Cuidados y controles (solo con gestación en curso) ----------
        if (animal.estadoGestacion) {
            TarjetaPlegable(
                titulo = stringResource(R.string.ficha_cuidados),
                icono = Icons.Filled.MedicalServices,
                resumen = stringResource(R.string.ficha_cuidados_resumen, hitos.count { it.clave in hechos }, hitos.size),
                abiertaInicial = true
            ) {
                hitos.sortedBy { it.fecha(monta, parto) }.forEach { h ->
                    val hecho = hechos[h.clave]
                    val prevista = h.fecha(monta, parto)
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            if (hecho != null) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (hecho != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp).size(22.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(textoHito(h.nombre), fontWeight = FontWeight.SemiBold)
                            Text(textoHito(h.detalle), style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (hecho != null) stringResource(R.string.ficha_realizado, hecho.corto())
                                else stringResource(R.string.ficha_pendiente, prevista.corto()),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hecho != null) MaterialTheme.colorScheme.primary
                                else if (prevista.isBefore(hoy)) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (hecho != null) {
                            TextButton(onClick = { onQuitar(h.clave) }) { Text(stringResource(R.string.ficha_quitar)) }
                        } else {
                            OutlinedButton(onClick = { porMarcar = h.clave }) { Text(stringResource(R.string.ficha_marcar)) }
                        }
                    }
                }
            }
        }

        // ---------- Historial de montas ----------
        TarjetaPlegable(
            titulo = stringResource(R.string.ficha_historial),
            icono = Icons.Filled.History,
            insignia = propios.size.toString(),
            abiertaInicial = false
        ) {
            if (propios.isEmpty()) {
                Text(
                    stringResource(R.string.ficha_historial_vacio),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            propios.forEach { c ->
                Column {
                    Text(stringResource(R.string.ficha_ciclo_titulo, c.fechaMonta.aFecha().corto()) + (c.servicioCon?.let { " · $it" } ?: ""), fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.ficha_ciclo_detalle, c.fechaRepitioCelo.aFecha().corto(), c.controlesHechos, c.controlesTotal),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // ---------- Diálogos ----------
    if (dialogoCelo) {
        var fecha by remember { mutableStateOf(hoy) }
        AlertDialog(
            onDismissRequest = { dialogoCelo = false },
            title = { Text(stringResource(R.string.ficha_dlg_celo_titulo)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.ficha_dlg_celo_texto, animal.titulo), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.ficha_dlg_celo_fecha), style = MaterialTheme.typography.labelLarge)
                    SelectorFecha(fecha = fecha, hoy = hoy, onFecha = { fecha = it })
                }
            },
            confirmButton = {
                TextButton(onClick = { onRepitioCelo(fecha); dialogoCelo = false }) { Text(stringResource(R.string.ficha_guardar)) }
            },
            dismissButton = { TextButton(onClick = { dialogoCelo = false }) { Text(stringResource(R.string.animales_cancelar)) } }
        )
    }

    if (dialogoParto) {
        DialogoParto(
            titulo = animal.titulo,
            onGuardar = { f, m, h, x, n -> onParto(f, m, h, x, n); dialogoParto = false },
            onCerrar = { dialogoParto = false }
        )
    }

    if (dialogoMonta) {
        var fecha by remember { mutableStateOf(hoy) }
        var tipo by remember { mutableStateOf(Animal.TIPO_MONTA) }
        var con by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { dialogoMonta = false },
            title = { Text(stringResource(R.string.ficha_dlg_monta_titulo)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.ficha_dlg_monta_texto), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.ficha_tipo_servicio), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = tipo == Animal.TIPO_MONTA,
                            onClick = { tipo = Animal.TIPO_MONTA },
                            label = { Text(stringResource(R.string.animales_servicio_monta), maxLines = 1) }
                        )
                        FilterChip(
                            selected = tipo == Animal.TIPO_INSEMINACION,
                            onClick = { tipo = Animal.TIPO_INSEMINACION },
                            label = { Text(stringResource(R.string.animales_servicio_inseminacion), maxLines = 1) }
                        )
                    }
                    OutlinedTextField(
                        value = con,
                        onValueChange = { con = it },
                        label = { Text(stringResource(R.string.form_servicio_con)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(stringResource(R.string.ficha_fecha_servicio), style = MaterialTheme.typography.labelLarge)
                    SelectorFecha(fecha = fecha, hoy = hoy, onFecha = { fecha = it })
                }
            },
            confirmButton = {
                TextButton(onClick = { onNuevaMonta(fecha, tipo, con); dialogoMonta = false }) { Text(stringResource(R.string.ficha_registrar)) }
            },
            dismissButton = { TextButton(onClick = { dialogoMonta = false }) { Text(stringResource(R.string.animales_cancelar)) } }
        )
    }

    porMarcar?.let { clave ->
        var fecha by remember { mutableStateOf(hoy) }
        AlertDialog(
            onDismissRequest = { porMarcar = null },
            title = { Text(stringResource(R.string.ficha_marcar_titulo)) },
            text = { SelectorFecha(fecha = fecha, hoy = hoy, onFecha = { fecha = it }) },
            confirmButton = {
                TextButton(onClick = { onMarcar(clave, fecha); porMarcar = null }) { Text(stringResource(R.string.ficha_guardar)) }
            },
            dismissButton = { TextButton(onClick = { porMarcar = null }) { Text(stringResource(R.string.animales_cancelar)) } }
        )
    }
}

/** Icono de parto: el animal de la especie con su cría al lado. Es decorativo (no lo lee TalkBack). */
@Composable
private fun MadreYCria(emoji: String) {
    Row(Modifier.clearAndSetSemantics {}, verticalAlignment = Alignment.Bottom) {
        Text(emoji, fontSize = 22.sp)
        Text(emoji, fontSize = 13.sp)
    }
}
