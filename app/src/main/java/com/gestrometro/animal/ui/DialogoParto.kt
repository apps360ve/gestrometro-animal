package com.gestrometro.animal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.R
import java.time.LocalDate

/** Formulario para registrar el parto: fecha, crías machos / hembras / muertas y observaciones. */
@Composable
fun DialogoParto(
    titulo: String,
    onGuardar: (fecha: LocalDate, machos: Int, hembras: Int, muertas: Int, notas: String?) -> Unit,
    onCerrar: () -> Unit
) {
    val hoy = remember { LocalDate.now() }
    var fecha by remember { mutableStateOf(hoy) }
    var machos by remember { mutableIntStateOf(0) }
    var hembras by remember { mutableIntStateOf(0) }
    var muertas by remember { mutableIntStateOf(0) }
    var notas by remember { mutableStateOf("") }
    val total = machos + hembras + muertas

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(stringResource(R.string.parto_titulo)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.parto_texto, titulo), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.parto_fecha), style = MaterialTheme.typography.labelLarge)
                SelectorFecha(fecha = fecha, hoy = hoy, onFecha = { fecha = it })
                Contador(stringResource(R.string.parto_machos), machos) { machos = it }
                Contador(stringResource(R.string.parto_hembras), hembras) { hembras = it }
                Contador(stringResource(R.string.parto_muertas), muertas) { muertas = it }
                Text(
                    stringResource(R.string.parto_total, total, machos + hembras, muertas),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(10.dp)
                )
                OutlinedTextField(
                    value = notas,
                    onValueChange = { notas = it },
                    label = { Text(stringResource(R.string.parto_notas)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(fecha, machos, hembras, muertas, notas.ifBlank { null }) }) {
                Text(stringResource(R.string.parto_guardar))
            }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text(stringResource(R.string.animales_cancelar)) } }
    )
}

@Composable
private fun Contador(etiqueta: String, valor: Int, onCambio: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(etiqueta, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (valor > 0) onCambio(valor - 1) }) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.parto_menos, etiqueta))
            }
            Text(valor.toString(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { if (valor < 99) onCambio(valor + 1) }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.parto_mas, etiqueta))
            }
        }
    }
}
