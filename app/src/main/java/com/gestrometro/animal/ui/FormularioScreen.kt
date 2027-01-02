package com.gestrometro.animal.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gestrometro.animal.CalcState
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.Preferencias
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.aMillis
import com.gestrometro.animal.domain.calcular
import com.gestrometro.animal.domain.corto
import com.gestrometro.animal.domain.largo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun FormularioScreen(
    calc: CalcState,
    onCambioCalc: ((CalcState) -> CalcState) -> Unit,
    onGuardar: (Animal) -> Unit,
    editar: Animal? = null,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val hoy = remember { LocalDate.now() }

    val k = editar?.id
    var arete by rememberSaveable(k) { mutableStateOf(editar?.areteIdNombre ?: "") }
    var nombre by rememberSaveable(k) { mutableStateOf(editar?.nombre ?: "") }
    var tipoServicio by rememberSaveable(k) { mutableStateOf(editar?.tipoServicio ?: Animal.TIPO_NO_ESPECIFICADO) }
    var raza by rememberSaveable(k) { mutableStateOf(editar?.raza ?: "") }
    var servicioCon by rememberSaveable(k) { mutableStateOf(editar?.servicioCon ?: "") }
    var corral by rememberSaveable(k) { mutableStateOf(editar?.corralNumero ?: "") }
    var peso by rememberSaveable(k) { mutableStateOf(editar?.peso?.toString() ?: "") }
    var condicion by rememberSaveable(k) { mutableStateOf(editar?.condicionCorporal) }
    var notas by rememberSaveable(k) { mutableStateOf(editar?.notas ?: "") }
    var etiquetas by rememberSaveable(k) { mutableStateOf(editar?.etiquetas ?: "") }
    var complicaciones by rememberSaveable(k) { mutableStateOf(editar?.complicaciones ?: "") }
    var recordatorio by rememberSaveable(k) { mutableStateOf(editar?.recordatorioActivo ?: true) }
    var enGestacion by rememberSaveable(k) { mutableStateOf(editar?.estadoGestacion ?: true) }
    var diasAviso by rememberSaveable(k) {
        mutableStateOf(
            (editar?.diasAnticipacionRecordatorio ?: Preferencias.diasAnticipacion(contexto)).toString()
        )
    }
    var foto by rememberSaveable(k) { mutableStateOf(editar?.fotoUri) }
    var fotoCamaraPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var intentoGuardar by rememberSaveable { mutableStateOf(false) }

    var abiertaIdentidad by rememberSaveable { mutableStateOf(true) }
    var abiertaFisico by rememberSaveable { mutableStateOf(true) }
    var abiertaNotas by rememberSaveable { mutableStateOf(true) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) foto = fotoCamaraPendiente
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            alcance.launch {
                val copia = withContext(Dispatchers.IO) { Fotos.copiarDesdeGaleria(contexto, uri) }
                if (copia != null) foto = copia.toString()
            }
        }
    }

    val perfil = calc.perfil()
    val resultado = perfil?.let { calcular(it, calc.monta, hoy) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ---------- Identidad y Registro ----------
        SeccionColapsable(stringResource(R.string.form_seccion_identidad), abiertaIdentidad, { abiertaIdentidad = !abiertaIdentidad }) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (foto != null) {
                        AsyncImage(
                            model = foto,
                            contentDescription = stringResource(R.string.form_foto_animal),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        FotoEspecie(perfil?.id, perfil?.emoji ?: "🐾", Modifier.fillMaxSize(), 40.sp)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val archivo = Fotos.nuevoArchivo(contexto)
                        val uri = Fotos.uriDe(contexto, archivo)
                        fotoCamaraPendiente = uri.toString()
                        camara.launch(uri)
                    }) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.form_camara))
                    }
                    OutlinedButton(onClick = {
                        galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.form_galeria))
                    }
                }
            }

            OutlinedTextField(
                value = arete,
                onValueChange = { arete = it },
                label = { Text(stringResource(R.string.form_arete)) },
                isError = intentoGuardar && arete.isBlank(),
                supportingText = {
                    if (intentoGuardar && arete.isBlank()) Text(stringResource(R.string.form_arete_error))
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text(stringResource(R.string.form_nombre)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            EtiquetaValor(stringResource(R.string.form_fecha_registro), (editar?.fechaRegistro?.takeIf { it > 0 }?.aFecha() ?: hoy).largo())

            EspecieSelector(calc, onCambioCalc)

            OutlinedTextField(
                value = raza,
                onValueChange = { raza = it },
                label = { Text(stringResource(R.string.form_raza)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Desplegable(
                etiqueta = stringResource(R.string.form_tipo_servicio),
                opciones = Animal.TIPOS_SERVICIO,
                seleccionada = tipoServicio,
                onSeleccion = { tipoServicio = it },
                textoDe = { valor ->
                    when (valor) {
                        Animal.TIPO_INSEMINACION -> stringResource(R.string.form_servicio_inseminacion)
                        Animal.TIPO_MONTA -> stringResource(R.string.form_servicio_monta)
                        Animal.TIPO_NO_ESPECIFICADO -> stringResource(R.string.form_servicio_no_especificado)
                        else -> valor
                    }
                }
            )

            OutlinedTextField(
                value = servicioCon,
                onValueChange = { servicioCon = it },
                label = { Text(stringResource(R.string.form_servicio_con)) },
                supportingText = { Text(stringResource(R.string.form_servicio_con_ayuda)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.form_fecha_monta), style = MaterialTheme.typography.labelLarge)
            SelectorFecha(
                fecha = calc.monta,
                hoy = hoy,
                onFecha = { f -> onCambioCalc { it.copy(montaEpochDay = f.toEpochDay()) } }
            )

            if (resultado != null) {
                Text(
                    stringResource(R.string.form_fecha_probable_parto, resultado.fechaPromedio.largo()),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    stringResource(
                        R.string.form_ventana,
                        resultado.fechaMinima.corto(),
                        resultado.fechaMaxima.corto()
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text(
                    stringResource(R.string.form_completa_personalizada),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (editar != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.form_en_gestacion), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.form_en_gestacion_ayuda), style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = enGestacion, onCheckedChange = { enGestacion = it })
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.form_recordatorio_parto), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.form_notificacion_hora), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = recordatorio, onCheckedChange = { recordatorio = it })
            }
            if (recordatorio) {
                OutlinedTextField(
                    value = diasAviso,
                    onValueChange = { v -> diasAviso = v.filter { it.isDigit() }.take(2) },
                    label = { Text(stringResource(R.string.form_dias_anticipacion)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ---------- Ubicación y Físico ----------
        SeccionColapsable(stringResource(R.string.form_seccion_ubicacion), abiertaFisico, { abiertaFisico = !abiertaFisico }) {
            OutlinedTextField(
                value = corral,
                onValueChange = { corral = it },
                label = { Text(stringResource(R.string.form_corral)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = peso,
                onValueChange = { v -> peso = v.filter { it.isDigit() || it == '.' || it == ',' }.take(7) },
                label = { Text(stringResource(R.string.form_peso)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Text(stringResource(R.string.form_condicion_corporal), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { n ->
                    FilterChip(
                        selected = condicion == n,
                        onClick = { condicion = if (condicion == n) null else n },
                        label = { Text("$n") }
                    )
                }
            }
        }

        // ---------- Notas y Etiquetas ----------
        SeccionColapsable(stringResource(R.string.form_seccion_notas), abiertaNotas, { abiertaNotas = !abiertaNotas }) {
            OutlinedTextField(
                value = etiquetas,
                onValueChange = { etiquetas = it },
                label = { Text(stringResource(R.string.form_etiquetas)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notas,
                onValueChange = { notas = it },
                label = { Text(stringResource(R.string.form_notas)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = complicaciones,
                onValueChange = { complicaciones = it },
                label = { Text(stringResource(R.string.form_complicaciones)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = {
                intentoGuardar = true
                if (arete.isNotBlank() && perfil != null && resultado != null) onGuardar(
                    (editar ?: Animal(areteIdNombre = "", especie = "", fechaMonta = 0, fechaProbableParto = 0)).copy(
                        areteIdNombre = arete.trim(),
                        nombre = nombre.trim().ifBlank { null },
                        especie = perfil.nombre,
                        fechaMonta = calc.monta.aMillis(),
                        fechaProbableParto = resultado.fechaPromedio.aMillis(),
                        tipoServicio = tipoServicio,
                        raza = raza.trim().ifBlank { null },
                        servicioCon = servicioCon.trim().ifBlank { null },
                        corralNumero = corral.trim().ifBlank { null },
                        peso = peso.replace(',', '.').toDoubleOrNull(),
                        condicionCorporal = condicion,
                        fotoUri = foto,
                        notas = notas.trim().ifBlank { null },
                        etiquetas = etiquetas.trim().ifBlank { null },
                        complicaciones = complicaciones.trim().ifBlank { null },
                        estadoGestacion = if (editar != null) enGestacion else true,
                        recordatorioActivo = recordatorio,
                        diasAnticipacionRecordatorio = (diasAviso.toIntOrNull() ?: Preferencias.DIAS_POR_DEFECTO)
                            .coerceIn(1, 60),
                        fechaRegistro = editar?.fechaRegistro ?: hoy.aMillis()
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(if (editar != null) R.string.form_guardar_cambios else R.string.form_guardar))
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SeccionColapsable(
    titulo: String,
    abierta: Boolean,
    onAlternar: () -> Unit,
    contenido: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = onAlternar) {
                    Icon(
                        if (abierta) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = stringResource(if (abierta) R.string.form_contraer_seccion else R.string.form_expandir_seccion)
                    )
                }
            }
            if (abierta) contenido()
        }
    }
}
