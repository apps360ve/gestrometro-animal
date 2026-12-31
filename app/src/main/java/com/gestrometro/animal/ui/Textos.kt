package com.gestrometro.animal.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Idioma
import com.gestrometro.animal.domain.Especies

/** "1 día" / "5 días" en el idioma de la app. */
@Composable
fun textoDias(n: Long): String = pluralStringResource(R.plurals.dias_n, n.toInt(), n.toInt())

/**
 * Nombre de la especie en el idioma de la app. En la base de datos y en el Excel el nombre se guarda
 * siempre en español (para que las copias de seguridad sirvan en cualquier idioma); aquí solo se traduce
 * lo que se muestra en pantalla.
 */
@Composable
fun nombreEspecieUi(nombreGuardado: String): String {
    val id = Especies.porNombre(nombreGuardado)?.id ?: return nombreGuardado
    return nombreEspecieDeId(id, nombreGuardado)
}

@Composable
fun nombreEspecieDeId(id: String, porDefecto: String): String {
    val res = when (id) {
        "vaca" -> R.string.especie_vaca
        "caballo" -> R.string.especie_caballo
        "burra" -> R.string.especie_burra
        "cerda" -> R.string.especie_cerda
        "oveja" -> R.string.especie_oveja
        "cabra" -> R.string.especie_cabra
        "coneja" -> R.string.especie_coneja
        "perra" -> R.string.especie_perra
        "gata" -> R.string.especie_gata
        "hamster" -> R.string.especie_hamster
        "bufala" -> R.string.especie_bufala
        "cuy" -> R.string.especie_cuy
        "alpaca" -> R.string.especie_alpaca
        Especies.ID_PERSONALIZADA -> R.string.especie_personalizada
        else -> return porDefecto
    }
    return stringResource(res)
}

/** Texto de un control veterinario (nombre o detalle) en el idioma elegido. */
@Composable
fun textoHito(textoEs: String): String {
    val contexto = androidx.compose.ui.platform.LocalContext.current
    return androidx.compose.runtime.remember(textoEs, Idioma.efectivo(contexto)) {
        com.gestrometro.animal.data.TraduccionesHito.traducir(contexto, textoEs)
    }
}
