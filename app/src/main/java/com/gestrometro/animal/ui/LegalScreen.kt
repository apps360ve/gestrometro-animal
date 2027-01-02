package com.gestrometro.animal.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.R

private const val CORREO_CONTACTO = "apps.360.ve@gmail.com"

@Composable
fun LegalScreen(onBorrarTodo: (alTerminar: () -> Unit) -> Unit, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val urlPolitica = stringResource(R.string.url_politica_privacidad)
    var confirmarBorrado by remember { mutableStateOf(false) }

    val version = remember {
        try {
            contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TarjetaConfig(stringResource(R.string.legal_privacidad_titulo)) {
            Text(
                stringResource(R.string.legal_privacidad_texto),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Justify,
                modifier = Modifier.fillMaxWidth()
            )
            Text(urlPolitica, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Button(
                onClick = { abrirEnlace(contexto, intentWeb(urlPolitica)) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.legal_privacidad_abrir)) }
        }

        TarjetaConfig(stringResource(R.string.legal_almacenamiento_titulo)) {
            Text(
                stringResource(R.string.legal_almacenamiento_texto),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Justify,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TarjetaConfig(stringResource(R.string.legal_borrar_titulo)) {
            Text(
                stringResource(R.string.legal_borrar_texto),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Justify,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { confirmarBorrado = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.legal_borrar_boton)) }
        }

        TarjetaConfig(stringResource(R.string.legal_aviso_titulo)) {
            Text(
                stringResource(R.string.legal_aviso_texto),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Justify,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TarjetaConfig(stringResource(R.string.legal_acerca_titulo)) {
            Text(stringResource(R.string.legal_acerca_app_version, version), fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.legal_acerca_desarrollada),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Justify,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = {
                abrirEnlace(
                    contexto,
                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$CORREO_CONTACTO"))
                        .putExtra(Intent.EXTRA_SUBJECT, "Gestrómetro Animal")
                )
            }) { Text(CORREO_CONTACTO) }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (confirmarBorrado) {
        val mensajeBorrado = stringResource(R.string.legal_borrado_toast)
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text(stringResource(R.string.legal_dialogo_titulo)) },
            text = {
                Text(stringResource(R.string.legal_dialogo_texto), textAlign = TextAlign.Justify)
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarBorrado = false
                    onBorrarTodo {
                        Toast.makeText(contexto, mensajeBorrado, Toast.LENGTH_LONG).show()
                    }
                }) { Text(stringResource(R.string.legal_dialogo_confirmar), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text(stringResource(R.string.legal_dialogo_cancelar)) } }
        )
    }
}
