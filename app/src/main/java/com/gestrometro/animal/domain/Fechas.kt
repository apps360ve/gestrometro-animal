package com.gestrometro.animal.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val LOCALE_ES: Locale = Locale.forLanguageTag("es")

private val FORMATO_LARGO = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", LOCALE_ES)
private val FORMATO_CORTO = DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ES)

fun LocalDate.largo(): String = format(FORMATO_LARGO).replaceFirstChar { it.titlecase(LOCALE_ES) }

fun LocalDate.corto(): String = format(FORMATO_CORTO)

private val FORMATO_MES_ANIO = DateTimeFormatter.ofPattern("MMM yyyy", LOCALE_ES)

/** "Jueves", "Martes"… */
fun LocalDate.diaSemana(): String =
    dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, LOCALE_ES).replaceFirstChar { it.titlecase(LOCALE_ES) }

/** "mar 2027" */
fun LocalDate.mesAnio(): String = format(FORMATO_MES_ANIO)

/** Timestamp (ms) del inicio del día en la zona horaria del teléfono. */
fun LocalDate.aMillis(): Long = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun Long.aFecha(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

fun textoDias(n: Long): String = if (n == 1L) "1 día" else "$n días"
