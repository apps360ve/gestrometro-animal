package com.gestrometro.animal.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.CicloMonta
import com.gestrometro.animal.data.ControlVet
import com.gestrometro.animal.data.Parto
import com.gestrometro.animal.data.TraduccionesHito
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.corto
import java.io.OutputStream
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Qué secciones lleva la ficha en PDF (los datos del animal siempre van). */
data class OpcionesFicha(
    val controles: Boolean = true,
    val montas: Boolean = true,
    val partos: Boolean = true,
    val notas: Boolean = true
)

// Hoja tamaño carta en puntos (1/72 de pulgada).
private const val ANCHO = 612
private const val ALTO = 792
private const val MARGEN = 48f
private const val UTIL = ANCHO - 2 * MARGEN
private val VERDE = Color.rgb(0x2E, 0x7D, 0x32)
private val GRIS = Color.rgb(0x66, 0x66, 0x66)

/**
 * Ficha técnica / historia médica del animal como archivo PDF tamaño carta, con texto justificado.
 * Se dibuja directamente en el PDF: no depende del servicio de impresión del teléfono.
 */
object FichaPdf {

    fun escribir(
        c: Context,
        salida: OutputStream,
        a: Animal,
        especieUi: String,
        controles: List<ControlVet>,
        ciclos: List<CicloMonta>,
        partos: List<Parto>,
        o: OpcionesFicha
    ) {
        val doc = PdfDocument()
        try {
            val h = Hoja(doc)
            dibujar(h, c, a, especieUi, controles, ciclos, partos, o)
            h.cerrar()
            doc.writeTo(salida)
        } finally {
            doc.close()
        }
    }

    private fun servicio(c: Context, tipo: String, con: String?): String {
        val base = when (tipo) {
            Animal.TIPO_INSEMINACION -> c.getString(R.string.animales_servicio_inseminacion)
            Animal.TIPO_MONTA -> c.getString(R.string.animales_servicio_monta)
            else -> "—"
        }
        return if (con.isNullOrBlank()) base else "$base · $con"
    }

    private fun dibujar(
        h: Hoja,
        c: Context,
        a: Animal,
        especieUi: String,
        controles: List<ControlVet>,
        ciclos: List<CicloMonta>,
        partos: List<Parto>,
        o: OpcionesFicha
    ) {
        val propiosPartos = partos.filter { it.animalId == a.id }.sortedByDescending { it.fechaParto }
        val propiosCiclos = ciclos.filter { it.animalId == a.id }.sortedByDescending { it.fechaMonta }

        h.encabezado(c.getString(R.string.pr_subtitulo), c.getString(R.string.pr_emitida, LocalDate.now().corto()))
        h.parrafo(a.titulo, tinta(14f, negrita = true), despues = 6f)

        val estado = c.getString(
            when {
                a.estadoGestacion -> R.string.animales_filtro_gestando
                a.esperandoMonta -> R.string.animales_filtro_esperando
                else -> R.string.animales_filtro_paridas
            }
        )
        fun dato(et: Int, v: String?) = c.getString(et) to (if (v.isNullOrBlank()) "—" else v)
        h.datos(
            listOf(
                dato(R.string.pr_especie, especieUi),
                dato(R.string.pr_raza, a.raza),
                dato(R.string.pr_corral, a.corralNumero),
                dato(R.string.pr_estado, estado),
                dato(R.string.pr_peso, a.peso?.let { "$it kg" }),
                dato(R.string.pr_cc, a.condicionCorporal?.let { "$it/5" }),
                dato(R.string.pr_etiquetas, a.etiquetas),
                dato(R.string.pr_servicio_actual, servicio(c, a.tipoServicio, a.servicioCon)),
                dato(R.string.pr_monta_actual, a.fechaMonta.aFecha().corto())
            )
        )

        if (o.partos) {
            h.seccion(c.getString(R.string.pr_sec_resumen))
            h.cifras(
                listOf(
                    c.getString(R.string.pr_partos_n) to propiosPartos.size,
                    c.getString(R.string.ficha_cifra_crias) to propiosPartos.sumOf { it.total },
                    c.getString(R.string.ficha_cifra_machos) to propiosPartos.sumOf { it.machos },
                    c.getString(R.string.ficha_cifra_hembras) to propiosPartos.sumOf { it.hembras },
                    c.getString(R.string.ficha_cifra_muertas) to propiosPartos.sumOf { it.muertas }
                )
            )
            h.seccion(c.getString(R.string.ficha_partos))
            h.tabla(
                listOf(
                    c.getString(R.string.pr_h_parto),
                    c.getString(R.string.pr_h_monta),
                    c.getString(R.string.pr_h_servicio),
                    c.getString(R.string.pr_h_m),
                    c.getString(R.string.pr_h_h),
                    c.getString(R.string.ficha_cifra_muertas),
                    c.getString(R.string.pr_h_total)
                ),
                floatArrayOf(2f, 2f, 3.2f, 0.8f, 0.8f, 1.6f, 1.1f),
                propiosPartos.map { p ->
                    listOf(
                        p.fechaParto.aFecha().corto(), p.fechaMonta.aFecha().corto(),
                        servicio(c, p.tipoServicio, p.servicioCon),
                        "${p.machos}", "${p.hembras}", "${p.muertas}", "${p.total}"
                    )
                }
            )
        }

        if (o.montas) {
            val filas = ArrayList<List<String>>()
            if (a.estadoGestacion) {
                filas += listOf(
                    a.fechaMonta.aFecha().corto(), servicio(c, a.tipoServicio, a.servicioCon),
                    c.getString(R.string.pr_res_gestando, a.fechaProbableParto.aFecha().corto()), "—"
                )
            }
            propiosPartos.forEach { p ->
                filas += listOf(
                    p.fechaMonta.aFecha().corto(), servicio(c, p.tipoServicio, p.servicioCon),
                    c.getString(R.string.pr_res_parto, p.fechaParto.aFecha().corto()),
                    "${p.controlesHechos} / ${p.controlesTotal}"
                )
            }
            propiosCiclos.forEach { k ->
                filas += listOf(
                    k.fechaMonta.aFecha().corto(), servicio(c, k.tipoServicio, k.servicioCon),
                    c.getString(R.string.pr_res_celo, k.fechaRepitioCelo.aFecha().corto()),
                    "${k.controlesHechos} / ${k.controlesTotal}"
                )
            }
            h.seccion(c.getString(R.string.pr_sec_montas))
            h.tabla(
                listOf(
                    c.getString(R.string.pr_h_monta), c.getString(R.string.pr_h_servicio),
                    c.getString(R.string.pr_h_resultado), c.getString(R.string.pr_h_controles)
                ),
                floatArrayOf(2f, 3.4f, 4f, 1.7f),
                filas
            )
        }

        if (o.controles && a.estadoGestacion) {
            val monta = a.fechaMonta.aFecha()
            val parto = a.fechaProbableParto.aFecha()
            val dias = ChronoUnit.DAYS.between(monta, parto).toInt().coerceAtLeast(1)
            val hechos = controles.filter { it.animalId == a.id }.associate { it.clave to it.fechaRealizada.aFecha() }
            h.seccion(c.getString(R.string.pr_sec_controles))
            h.tabla(
                listOf(
                    c.getString(R.string.pr_h_control),
                    c.getString(R.string.pr_h_previsto),
                    c.getString(R.string.pr_h_realizado)
                ),
                floatArrayOf(5f, 2f, 2f),
                Especies.hitosDe(a.especie, dias).sortedBy { it.fecha(monta, parto) }.map { hito ->
                    listOf(
                        TraduccionesHito.traducir(c, hito.nombre),
                        hito.fecha(monta, parto).corto(),
                        hechos[hito.clave]?.corto() ?: "—"
                    )
                }
            )
        }

        if (o.notas) {
            val notas = listOfNotNull(a.notas, a.complicaciones?.let { c.getString(R.string.animales_complicaciones, it) })
                .joinToString("\n")
            h.seccion(c.getString(R.string.pr_sec_obs), necesita = h.altoRecuadro(notas))
            h.recuadro(notas)
        }

        h.firmas(c.getString(R.string.pr_firma_vet), c.getString(R.string.pr_firma_resp), c.getString(R.string.pr_pie))
    }
}

private fun tinta(tamano: Float, negrita: Boolean = false, color: Int = Color.rgb(0x11, 0x11, 0x11)) =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = tamano
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (negrita) Typeface.BOLD else Typeface.NORMAL)
    }

private fun bloque(texto: String, pintura: TextPaint, ancho: Float, centrado: Boolean = false): StaticLayout =
    StaticLayout.Builder.obtain(texto, 0, texto.length, pintura, ancho.toInt().coerceAtLeast(1))
        .setAlignment(if (centrado) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
        .setJustificationMode(if (centrado) Layout.JUSTIFICATION_MODE_NONE else Layout.JUSTIFICATION_MODE_INTER_WORD)
        .setIncludePad(false)
        .build()

/** Lleva la posición vertical y crea páginas nuevas cuando algo no cabe. */
private class Hoja(private val doc: PdfDocument) {
    private var numero = 0
    private var pagina: PdfDocument.Page = nueva()
    private val lienzo: Canvas get() = pagina.canvas
    private var y = MARGEN

    private val linea = Paint().apply { color = Color.rgb(0x99, 0x99, 0x99); strokeWidth = 0.7f; style = Paint.Style.STROKE }

    private fun nueva(): PdfDocument.Page {
        numero++
        return doc.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, numero).create())
    }

    fun cerrar() = doc.finishPage(pagina)

    /** Pasa de página si no quedan [alto] puntos libres. Devuelve true si cambió de página. */
    private fun reservar(alto: Float): Boolean {
        if (y + alto <= ALTO - MARGEN || y <= MARGEN) return false
        doc.finishPage(pagina)
        pagina = nueva()
        y = MARGEN
        return true
    }

    private fun texto(b: StaticLayout, x: Float, arriba: Float) {
        lienzo.save()
        lienzo.translate(x, arriba)
        b.draw(lienzo)
        lienzo.restore()
    }

    fun encabezado(subtitulo: String, emitida: String) {
        val titulo = bloque("Gestrómetro Animal", tinta(17f, negrita = true, color = VERDE), UTIL)
        texto(titulo, MARGEN, y)
        y += titulo.height + 2
        val sub = bloque(subtitulo, tinta(9f, color = GRIS), UTIL * 0.62f)
        val fecha = tinta(9f, color = GRIS).apply { textAlign = Paint.Align.RIGHT }
        texto(sub, MARGEN, y)
        lienzo.drawText(emitida, ANCHO - MARGEN, y - fecha.ascent(), fecha)
        y += sub.height + 5
        lienzo.drawRect(MARGEN, y, ANCHO - MARGEN, y + 2.5f, Paint().apply { color = VERDE })
        y += 12
    }

    fun parrafo(t: String, pintura: TextPaint, despues: Float = 4f) {
        val b = bloque(t, pintura, UTIL)
        reservar(b.height.toFloat())
        texto(b, MARGEN, y)
        y += b.height + despues
    }

    fun datos(pares: List<Pair<String, String>>) {
        val col = UTIL / 3
        pares.chunked(3).forEach { fila ->
            val etiquetas = fila.map { bloque(it.first, tinta(7.5f, color = GRIS), col - 8) }
            val valores = fila.map { bloque(it.second, tinta(10f), col - 8) }
            val alto = fila.indices.maxOf { etiquetas[it].height + valores[it].height } + 6f
            reservar(alto)
            fila.indices.forEach {
                texto(etiquetas[it], MARGEN + it * col, y)
                texto(valores[it], MARGEN + it * col, y + etiquetas[it].height + 1)
            }
            y += alto
        }
    }

    /** [necesita]: alto del contenido que debe quedar en la misma hoja que el título. */
    fun seccion(titulo: String, necesita: Float = 45f) {
        reservar(30f + necesita) // el título no debe quedar solo al final de una hoja
        y += 9
        val b = bloque(titulo.uppercase(), tinta(9f, negrita = true, color = VERDE), UTIL)
        texto(b, MARGEN, y)
        y += b.height + 3
        lienzo.drawLine(MARGEN, y, ANCHO - MARGEN, y, linea)
        y += 6
    }

    fun cifras(valores: List<Pair<String, Int>>) {
        val col = UTIL / valores.size
        val alto = 36f
        reservar(alto)
        valores.forEachIndexed { i, (etiqueta, n) ->
            val x = MARGEN + i * col
            lienzo.drawRect(x, y, x + col, y + alto, linea)
            texto(bloque("$n", tinta(13f, negrita = true), col, centrado = true), x, y + 4)
            texto(bloque(etiqueta, tinta(8.5f), col, centrado = true), x, y + 22)
        }
        y += alto + 2
    }

    fun tabla(titulos: List<String>, pesos: FloatArray, filas: List<List<String>>) {
        if (filas.isEmpty()) {
            parrafo("—", tinta(10f))
            return
        }
        val total = pesos.sum()
        val anchos = pesos.map { UTIL * it / total }

        fun bloques(celdas: List<String>, negrita: Boolean) =
            celdas.mapIndexed { i, t -> bloque(t, tinta(9f, negrita), anchos[i] - 8) }

        fun pintar(b: List<StaticLayout>, fondo: Boolean) {
            val alto = b.maxOf { it.height } + 7f
            var x = MARGEN
            b.forEachIndexed { i, s ->
                if (fondo) lienzo.drawRect(x, y, x + anchos[i], y + alto, Paint().apply { color = Color.rgb(0xEA, 0xF3, 0xEA) })
                lienzo.drawRect(x, y, x + anchos[i], y + alto, linea)
                texto(s, x + 4, y + 3.5f)
                x += anchos[i]
            }
            y += alto
        }

        val cabecera = bloques(titulos, true)
        val cuerpo = filas.map { bloques(it, false) }
        reservar(cabecera.maxOf { it.height } + cuerpo.first().maxOf { it.height } + 14f)
        pintar(cabecera, true)
        cuerpo.forEach { fila ->
            if (reservar(fila.maxOf { it.height } + 7f)) pintar(cabecera, true)
            pintar(fila, false)
        }
    }

    fun altoRecuadro(t: String): Float =
        minOf(600f, maxOf(50f, bloque(t, tinta(10f), UTIL - 14).height + 12f))

    fun recuadro(t: String) {
        // El texto largo se reparte en varias hojas, línea por línea.
        val pintura = tinta(10f)
        val b = bloque(t, pintura, UTIL - 14)
        if (b.height <= 600) {
            val alto = maxOf(50f, b.height + 12f)
            reservar(alto)
            lienzo.drawRect(MARGEN, y, ANCHO - MARGEN, y + alto, linea)
            texto(b, MARGEN + 7, y + 6)
            y += alto
        } else {
            for (i in 0 until b.lineCount) {
                val renglon = t.substring(b.getLineStart(i), b.getLineEnd(i)).trimEnd()
                parrafo(renglon, pintura, despues = 1f)
            }
        }
    }

    fun firmas(veterinario: String, responsable: String, pie: String) {
        val notaPie = bloque(pie, tinta(7.5f, color = GRIS), UTIL, centrado = true)
        reservar(75f + notaPie.height)
        y += 46
        val ancho = (UTIL - 40) / 2
        listOf(veterinario, responsable).forEachIndexed { i, t ->
            val x = MARGEN + i * (ancho + 40)
            lienzo.drawLine(x, y, x + ancho, y, Paint().apply { color = Color.BLACK; strokeWidth = 0.8f })
            texto(bloque(t, tinta(9f), ancho, centrado = true), x, y + 4)
        }
        y += 30
        texto(notaPie, MARGEN, y)
        y += notaPie.height
    }
}
