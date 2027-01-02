package com.gestrometro.animal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.Parto
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.corto
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class FiltroAnimales(@StringRes val textoRes: Int) {
    TODOS(R.string.animales_filtro_todos),
    GESTANDO(R.string.animales_filtro_gestando),
    PARIDAS(R.string.animales_filtro_paridas),
    ESPERANDO(R.string.animales_filtro_esperando);

    fun admite(a: Animal): Boolean = when (this) {
        TODOS -> true
        GESTANDO -> a.estadoGestacion
        PARIDAS -> !a.estadoGestacion && !a.esperandoMonta
        ESPERANDO -> a.esperandoMonta
    }
}

@Composable
fun AnimalesScreen(
    animales: List<Animal>,
    partos: List<Parto>,
    onParto: (Animal, LocalDate, Int, Int, Int, String?) -> Unit,
    filtro: FiltroAnimales,
    onFiltro: (FiltroAnimales) -> Unit,
    onAlternarRecordatorio: (Animal) -> Unit,
    onMarcarParida: (Animal, Boolean) -> Unit,
    onEliminar: (Animal) -> Unit,
    onEditar: (Animal) -> Unit,
    onAbrir: (Animal) -> Unit,
    modifier: Modifier = Modifier
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var porEliminar by remember { mutableStateOf<Animal?>(null) }
    var porParir by remember { mutableStateOf<Animal?>(null) }

    val visibles = animales.filter { a ->
        val coincide = busqueda.isBlank() || listOfNotNull(a.areteIdNombre, a.nombre, a.especie, a.corralNumero, a.etiquetas)
            .any { it.contains(busqueda.trim(), ignoreCase = true) }
        coincide && filtro.admite(a)
    }

    Column(modifier.fillMaxSize()) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            label = { Text(stringResource(R.string.animales_buscar_label)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
        )
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FiltroAnimales.entries.forEach { f ->
                val cuantos = animales.count { f.admite(it) }
                FilterChip(
                    selected = filtro == f,
                    onClick = { onFiltro(f) },
                    label = { Text(stringResource(f.textoRes) + " · " + cuantos, maxLines = 1, softWrap = false) }
                )
            }
        }

        if (visibles.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    when {
                        animales.isEmpty() -> stringResource(R.string.animales_vacio_sin_registros)
                        busqueda.isNotBlank() -> stringResource(R.string.animales_vacio_sin_resultados)
                        filtro == FiltroAnimales.GESTANDO -> stringResource(R.string.animales_vacio_gestacion)
                        filtro == FiltroAnimales.PARIDAS -> stringResource(R.string.animales_vacio_paridas)
                        filtro == FiltroAnimales.ESPERANDO -> stringResource(R.string.animales_vacio_esperando)
                        else -> stringResource(R.string.animales_vacio_general)
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val grupos = if (filtro == FiltroAnimales.TODOS) {
                    listOf(FiltroAnimales.GESTANDO, FiltroAnimales.PARIDAS, FiltroAnimales.ESPERANDO)
                        .map { g -> g to visibles.filter { g.admite(it) } }
                        .filter { it.second.isNotEmpty() }
                } else listOf(filtro to visibles)
                grupos.forEach { (grupo, lista) ->
                    if (filtro == FiltroAnimales.TODOS) {
                        item(key = "h-${grupo.name}") {
                            Text(
                                (stringResource(grupo.textoRes) + " · " + lista.size).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 2.dp, top = 4.dp)
                            )
                        }
                    }
                    items(lista, key = { it.id }) { animal ->
                        TarjetaAnimal(
                            animal = animal,
                            ultimoParto = partos.firstOrNull { it.animalId == animal.id },
                            onAlternarRecordatorio = { onAlternarRecordatorio(animal) },
                            onMarcarParida = {
                                if (animal.estadoGestacion) porParir = animal else onMarcarParida(animal, false)
                            },
                            onAbrir = { onAbrir(animal) },
                            onEditar = { onEditar(animal) },
                            onEliminar = { porEliminar = animal }
                        )
                    }
                }
            }
        }
    }

    porParir?.let { animal ->
        DialogoParto(
            titulo = animal.titulo,
            onGuardar = { f, m, h, x, n -> onParto(animal, f, m, h, x, n); porParir = null },
            onCerrar = { porParir = null }
        )
    }

    porEliminar?.let { animal ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text(stringResource(R.string.animales_eliminar_titulo, animal.titulo)) },
            text = { Text(stringResource(R.string.animales_eliminar_mensaje)) },
            confirmButton = {
                TextButton(onClick = { onEliminar(animal); porEliminar = null }) { Text(stringResource(R.string.animales_eliminar)) }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text(stringResource(R.string.animales_cancelar)) } }
        )
    }
}

@Composable
private fun TarjetaAnimal(
    animal: Animal,
    ultimoParto: Parto?,
    onAlternarRecordatorio: () -> Unit,
    onMarcarParida: () -> Unit,
    onAbrir: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    val hoy = LocalDate.now()
    val parto = animal.fechaProbableParto.aFecha()
    val restantes = ChronoUnit.DAYS.between(hoy, parto)

    Card(
        onClick = onAbrir,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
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
                        Text(
                            if (ultimoParto != null) stringResource(
                                R.string.animales_parida_resumen, ultimoParto.fechaParto.aFecha().corto(),
                                ultimoParto.total, ultimoParto.machos, ultimoParto.hembras, ultimoParto.muertas
                            ) else stringResource(R.string.animales_parida_fue, parto.corto()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (animal.estadoGestacion) {
                    IconButton(onClick = onAlternarRecordatorio) {
                        Icon(
                            imageVector = if (animal.recordatorioActivo) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                            contentDescription = stringResource(
                                if (animal.recordatorioActivo) R.string.animales_recordatorio_desactivar else R.string.animales_recordatorio_activar
                            ),
                            tint = if (animal.recordatorioActivo) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val servicioTexto = when (animal.tipoServicio) {
                Animal.TIPO_INSEMINACION -> stringResource(R.string.animales_servicio_inseminacion)
                Animal.TIPO_MONTA -> stringResource(R.string.animales_servicio_monta)
                else -> animal.tipoServicio
            }
            val detalles = listOfNotNull(
                animal.raza?.let { stringResource(R.string.animales_raza, it) },
                servicioTexto.takeIf { animal.tipoServicio != Animal.TIPO_NO_ESPECIFICADO }
                    ?.let { if (animal.servicioCon != null) "$it · ${animal.servicioCon}" else it },
                animal.peso?.let { stringResource(R.string.animales_peso, it.toString()) },
                animal.condicionCorporal?.let { stringResource(R.string.animales_condicion, it) },
                animal.etiquetas?.let { stringResource(R.string.animales_etiquetas, it) }
            )
            if (detalles.isNotEmpty()) {
                Text(detalles.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
            animal.notas?.let { Text(stringResource(R.string.animales_notas, it), style = MaterialTheme.typography.bodySmall) }
            animal.complicaciones?.let { Text(stringResource(R.string.animales_complicaciones, it), style = MaterialTheme.typography.bodySmall) }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (animal.esperandoMonta || (!animal.estadoGestacion)) {
                    TextButton(onClick = onAbrir) { Text(stringResource(R.string.ficha_registrar_monta)) }
                } else {
                    TextButton(onClick = onMarcarParida) {
                        Text(stringResource(if (animal.estadoGestacion) R.string.animales_marcar_parida else R.string.animales_volver_gestacion))
                    }
                }
                IconButton(onClick = onEditar) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.animales_editar_cd, animal.titulo))
                }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.animales_eliminar_cd, animal.titulo))
                }
            }
        }
    }
}
