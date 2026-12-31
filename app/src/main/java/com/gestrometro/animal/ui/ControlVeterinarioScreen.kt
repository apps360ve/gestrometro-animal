package com.gestrometro.animal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.ControlVet
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.Hito
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.corto
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private enum class VistaControl { PENDIENTES, REALIZADOS }

private data class ItemControl(
    val animal: Animal,
    val emoji: String,
    val hito: Hito,
    val prevista: LocalDate,
    val realizada: LocalDate?
)

/**
 * Control veterinario: lo que cada animal en gestación necesita (según su fecha de monta) y un botón ✓
 * para marcar lo que ya se hizo. La fecha queda guardada en el registro del animal y en el respaldo de Excel.
 */
@Composable
fun ControlVeterinarioScreen(
    animales: List<Animal>,
    controles: List<ControlVet>,
    onMarcar: (animalId: Long, clave: String, fecha: LocalDate) -> Unit,
    onQuitar: (animalId: Long, clave: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val hoy = remember { LocalDate.now() }
    var vista by rememberSaveable { mutableStateOf(VistaControl.PENDIENTES) }
    var porMarcar by remember { mutableStateOf<ItemControl?>(null) }
    var porQuitar by remember { mutableStateOf<ItemControl?>(null) }

    val todos = remember(animales, controles) {
        val hechos = controles.associate { (it.animalId to it.clave) to it.fechaRealizada.aFecha() }
        animales.flatMap { a ->
            val monta = a.fechaMonta.aFecha()
            val parto = a.fechaProbableParto.aFecha()
            val promedio = ChronoUnit.DAYS.between(monta, parto).toInt()
            val emoji = Especies.emojiDe(a.especie)
            Especies.hitosDe(a.especie, promedio).map { h ->
                ItemControl(a, emoji, h, h.fecha(monta, parto), hechos[a.id to h.clave])
            }
        }
    }
    val pendientes = remember(todos) {
        todos.filter { it.realizada == null && it.animal.estadoGestacion }.sortedBy { it.prevista }
    }
    val realizados = remember(todos) {
        todos.filter { it.realizada != null }.sortedByDescending { it.realizada }
    }
    val lista = if (vista == VistaControl.PENDIENTES) pendientes else realizados

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = vista == VistaControl.PENDIENTES,
                onClick = { vista = VistaControl.PENDIENTES },
                label = { Text(stringResource(R.string.control_pendientes_chip, pendientes.size)) }
            )
            FilterChip(
                selected = vista == VistaControl.REALIZADOS,
                onClick = { vista = VistaControl.REALIZADOS },
                label = { Text(stringResource(R.string.control_realizados_chip, realizados.size)) }
            )
        }

        if (lista.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    when {
                        vista == VistaControl.REALIZADOS ->
                            stringResource(R.string.control_vacio_realizados)
                        animales.none { it.estadoGestacion } ->
                            stringResource(R.string.control_vacio_sin_gestacion)
                        else -> stringResource(R.string.control_vacio_al_dia)
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        stringResource(R.string.control_ayuda),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(lista, key = { "${it.animal.id}_${it.hito.clave}" }) { item ->
                    FilaControl(
                        item = item,
                        hoy = hoy,
                        onClick = { if (item.realizada == null) porMarcar = item else porQuitar = item }
                    )
                }
            }
        }
    }

    porMarcar?.let { item ->
        var fecha by remember(item) { mutableStateOf(hoy) }
        AlertDialog(
            onDismissRequest = { porMarcar = null },
            title = { Text(stringResource(R.string.control_marcar_titulo)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${textoHito(item.hito.nombre)}\n${item.animal.titulo}", fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.control_que_dia), style = MaterialTheme.typography.bodyMedium)
                    SelectorFecha(fecha = fecha, hoy = hoy, onFecha = { fecha = it })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onMarcar(item.animal.id, item.hito.clave, fecha)
                    porMarcar = null
                }) { Text(stringResource(R.string.control_guardar)) }
            },
            dismissButton = { TextButton(onClick = { porMarcar = null }) { Text(stringResource(R.string.control_cancelar)) } }
        )
    }

    porQuitar?.let { item ->
        AlertDialog(
            onDismissRequest = { porQuitar = null },
            title = { Text(stringResource(R.string.control_quitar_titulo)) },
            text = {
                Text(
                    stringResource(
                        R.string.control_quitar_mensaje,
                        textoHito(item.hito.nombre),
                        item.animal.titulo,
                        item.realizada?.corto().orEmpty()
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onQuitar(item.animal.id, item.hito.clave)
                    porQuitar = null
                }) { Text(stringResource(R.string.control_quitar_boton)) }
            },
            dismissButton = { TextButton(onClick = { porQuitar = null }) { Text(stringResource(R.string.control_cancelar)) } }
        )
    }
}

@Composable
private fun FilaControl(item: ItemControl, hoy: LocalDate, onClick: () -> Unit) {
    val hecho = item.realizada != null
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(item.emoji, style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(textoHito(item.hito.nombre), fontWeight = FontWeight.SemiBold)
                Text(textoHito(item.hito.detalle), style = MaterialTheme.typography.bodySmall)
                Text(
                    stringResource(R.string.control_prevista, item.animal.titulo, item.prevista.corto()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.realizada != null) {
                    Text(
                        stringResource(R.string.control_realizado_el, item.realizada.corto()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    val dias = ChronoUnit.DAYS.between(hoy, item.prevista)
                    Text(
                        when {
                            dias < 0 -> stringResource(R.string.control_atrasado, -dias)
                            dias == 0L -> stringResource(R.string.control_hoy)
                            dias == 1L -> stringResource(R.string.control_manana)
                            else -> stringResource(R.string.control_en_dias, dias)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (dias < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            IconButton(onClick = onClick) {
                Icon(
                    imageVector = if (hecho) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = stringResource(if (hecho) R.string.control_cd_quitar else R.string.control_cd_marcar),
                    tint = if (hecho) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
