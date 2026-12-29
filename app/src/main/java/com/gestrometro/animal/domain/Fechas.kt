package com.gestrometro.animal.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** Idioma actual de la app (lo fija [com.gestrometro.animal.data.Idioma.envolver]). */
private fun locale(): Locale = Locale.getDefault()

fun LocalDate.largo(): String {
    val l = locale()
    val f = if (l.language == "es") DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", l)
    else DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(l)
    return format(f).replaceFirstChar { it.titlecase(l) }
}

fun LocalDate.corto(): String = format(DateTimeFormatter.ofPattern("dd MMM yyyy", locale()))

/** "Jueves", "Tuesday"… */
fun LocalDate.diaSemana(): String =
    dayOfWeek.getDisplayName(TextStyle.FULL, locale()).replaceFirstChar { it.titlecase(locale()) }

/** "mar 2027" */
fun LocalDate.mesAnio(): String = format(DateTimeFormatter.ofPattern("MMM yyyy", locale()))

/** Timestamp (ms) del inicio del día en la zona horaria del teléfono. */
fun LocalDate.aMillis(): Long = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun Long.aFecha(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
