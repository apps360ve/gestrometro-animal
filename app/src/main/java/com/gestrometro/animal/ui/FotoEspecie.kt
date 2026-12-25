package com.gestrometro.animal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ícono de la especie: un emoji sobre un fondo del color de la app.
 * No usa imágenes externas, así la app se mantiene liviana y funciona sin conexión.
 */
@Composable
fun FotoEspecie(
    @Suppress("UNUSED_PARAMETER") especieId: String?,
    emoji: String,
    modifier: Modifier = Modifier,
    tamanoEmoji: TextUnit = 28.sp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = tamanoEmoji)
    }
}
