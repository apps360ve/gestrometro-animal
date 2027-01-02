package com.gestrometro.animal.ui

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.CicloMonta
import com.gestrometro.animal.data.ControlVet
import com.gestrometro.animal.data.Parto
import com.gestrometro.animal.data.TraduccionesHito
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.corto
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Qué secciones lleva la hoja impresa (los datos del animal siempre van). */
data class OpcionesFicha(
    val controles: Boolean = true,
    val montas: Boolean = true,
    val partos: Boolean = true,
    val notas: Boolean = true
)

/**
 * Ficha técnica / historia médica del animal en hoja tamaño carta, con texto justificado.
 * Usa el diálogo de impresión de Android: desde ahí se imprime o se elige «Guardar como PDF».
 */
object FichaImpresion {

    fun imprimir(
        contexto: Context,
        animal: Animal,
        especieUi: String,
        controles: List<ControlVet>,
        ciclos: List<CicloMonta>,
        partos: List<Parto>,
        opciones: OpcionesFicha
    ) {
        // PrintManager exige una Activity: se busca dentro de los envoltorios del contexto.
        var actividad: Context = contexto
        while (actividad is android.content.ContextWrapper && actividad !is android.app.Activity) {
            actividad = actividad.baseContext
        }
        try {
            val html = construirHtml(contexto, animal, especieUi, controles, ciclos, partos, opciones)
            val web = WebView(actividad)
            webPendiente = web // evita que el recolector de basura lo elimine antes de terminar de cargar
            web.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    try {
                        val gestor = actividad.getSystemService(Context.PRINT_SERVICE) as PrintManager
                        val nombre = contexto.getString(R.string.pr_nombre_doc, animal.titulo)
                        val atributos = PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.NA_LETTER)
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build()
                        gestor.print(nombre, view.createPrintDocumentAdapter(nombre), atributos)
                    } catch (e: Throwable) {
                        avisarError(contexto, e)
                    }
                }
            }
            web.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        } catch (e: Throwable) {
            avisarError(contexto, e)
        }
    }

    private var webPendiente: WebView? = null

    private fun avisarError(contexto: Context, e: Throwable) {
        android.widget.Toast.makeText(
            contexto,
            contexto.getString(R.string.pr_error, e.javaClass.simpleName + (e.message?.let { ": $it" } ?: "")),
            android.widget.Toast.LENGTH_LONG
        ).show()
    }

    private fun esc(t: String?): String =
        (t ?: "").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("\n", "<br>")

    private fun vacio(t: String?): String = if (t.isNullOrBlank()) "—" else esc(t)

    private fun servicio(c: Context, tipo: String, con: String?): String {
        val base = when (tipo) {
            Animal.TIPO_INSEMINACION -> c.getString(R.string.animales_servicio_inseminacion)
            Animal.TIPO_MONTA -> c.getString(R.string.animales_servicio_monta)
            else -> "—"
        }
        return if (con.isNullOrBlank()) base else "$base · $con"
    }

    fun construirHtml(
        c: Context,
        a: Animal,
        especieUi: String,
        controles: List<ControlVet>,
        ciclos: List<CicloMonta>,
        partos: List<Parto>,
        o: OpcionesFicha
    ): String {
        val propiosPartos = partos.filter { it.animalId == a.id }.sortedByDescending { it.fechaParto }
        val propiosCiclos = ciclos.filter { it.animalId == a.id }.sortedByDescending { it.fechaMonta }
        val estado = c.getString(
            when {
                a.estadoGestacion -> R.string.animales_filtro_gestando
                a.esperandoMonta -> R.string.animales_filtro_esperando
                else -> R.string.animales_filtro_paridas
            }
        )
        val sb = StringBuilder()
        sb.append(
            """<!doctype html><html><head><meta charset="utf-8"><style>
            @page{size:letter;margin:0}
            body{font-family:Arial,Helvetica,sans-serif;font-size:11pt;line-height:1.45;color:#111;margin:0;padding:0.7in;text-align:justify}
            .top{display:flex;justify-content:space-between;align-items:flex-end;border-bottom:3px solid #2E7D32;padding-bottom:6px;margin-bottom:12px}
            .top b{font-size:17pt;color:#2E7D32}.top small{color:#555}
            h2{font-size:14pt;margin:0 0 6px}
            h5{margin:16px 0 5px;font-size:9.5pt;letter-spacing:.07em;text-transform:uppercase;color:#2E7D32;border-bottom:1px solid #ccc;padding-bottom:2px}
            table{width:100%;border-collapse:collapse;font-size:10pt;page-break-inside:auto}tr{page-break-inside:avoid}
            th,td{border:1px solid #999;padding:4px 6px;text-align:justify;vertical-align:top}th{background:#eaf3ea}
            .dt td{border:0;padding:2px 8px 2px 0;width:33%}.dt small{display:block;color:#666;font-size:8pt}
            .tot td{text-align:center;font-size:10pt}.tot b{display:block;font-size:14pt}
            .nota{border:1px dashed #999;min-height:0.7in;padding:5px 7px;text-align:justify}
            .firmas{display:flex;gap:40px;margin-top:0.6in}.firmas div{flex:1;border-top:1px solid #111;text-align:center;padding-top:4px;font-size:9.5pt}
            .pie{margin-top:18px;font-size:8pt;color:#777;text-align:center}
            </style></head><body>"""
        )
        sb.append("<div class=\"top\"><div><b>Gestrómetro Animal</b><br><small>${esc(c.getString(R.string.pr_subtitulo))}</small></div>")
        sb.append("<small>${esc(c.getString(R.string.pr_emitida, LocalDate.now().corto()))}</small></div>")
        sb.append("<h2>${esc(a.titulo)}</h2>")
        sb.append("<table class=\"dt\"><tr>")
        fun dato(et: Int, v: String?) = "<td><small>${esc(c.getString(et))}</small>${vacio(v)}</td>"
        sb.append(dato(R.string.pr_especie, especieUi)).append(dato(R.string.pr_raza, a.raza)).append(dato(R.string.pr_corral, a.corralNumero)).append("</tr><tr>")
        sb.append(dato(R.string.pr_estado, estado)).append(dato(R.string.pr_peso, a.peso?.let { "$it kg" })).append(dato(R.string.pr_cc, a.condicionCorporal?.let { "$it/5" })).append("</tr><tr>")
        sb.append(dato(R.string.pr_etiquetas, a.etiquetas))
        sb.append(dato(R.string.pr_servicio_actual, servicio(c, a.tipoServicio, a.servicioCon)))
        sb.append(dato(R.string.pr_monta_actual, a.fechaMonta.aFecha().corto()))
        sb.append("</tr></table>")

        if (o.partos) {
            sb.append("<h5>${esc(c.getString(R.string.pr_sec_resumen))}</h5><table class=\"tot\"><tr>")
            fun cifra(et: Int, n: Int) = "<td><b>$n</b>${esc(c.getString(et))}</td>"
            sb.append(cifra(R.string.pr_partos_n, propiosPartos.size))
            sb.append(cifra(R.string.ficha_cifra_crias, propiosPartos.sumOf { it.total }))
            sb.append(cifra(R.string.ficha_cifra_machos, propiosPartos.sumOf { it.machos }))
            sb.append(cifra(R.string.ficha_cifra_hembras, propiosPartos.sumOf { it.hembras }))
            sb.append(cifra(R.string.ficha_cifra_muertas, propiosPartos.sumOf { it.muertas }))
            sb.append("</tr></table>")
            sb.append("<h5>${esc(c.getString(R.string.ficha_partos))}</h5>")
            if (propiosPartos.isEmpty()) sb.append("<p>—</p>") else {
                sb.append("<table><tr><th>${esc(c.getString(R.string.pr_h_parto))}</th><th>${esc(c.getString(R.string.pr_h_monta))}</th><th>${esc(c.getString(R.string.pr_h_servicio))}</th>")
                sb.append("<th>${esc(c.getString(R.string.pr_h_m))}</th><th>${esc(c.getString(R.string.pr_h_h))}</th><th>${esc(c.getString(R.string.ficha_cifra_muertas))}</th><th>${esc(c.getString(R.string.pr_h_total))}</th></tr>")
                propiosPartos.forEach { p ->
                    sb.append("<tr><td>${esc(p.fechaParto.aFecha().corto())}</td><td>${esc(p.fechaMonta.aFecha().corto())}</td><td>${esc(servicio(c, p.tipoServicio, p.servicioCon))}</td>")
                    sb.append("<td>${p.machos}</td><td>${p.hembras}</td><td>${p.muertas}</td><td>${p.total}</td></tr>")
                }
                sb.append("</table>")
            }
        }

        if (o.montas) {
            sb.append("<h5>${esc(c.getString(R.string.pr_sec_montas))}</h5>")
            val filas = ArrayList<String>()
            propiosPartos.forEach { p ->
                filas += "<tr><td>${esc(p.fechaMonta.aFecha().corto())}</td><td>${esc(servicio(c, p.tipoServicio, p.servicioCon))}</td><td>${esc(c.getString(R.string.pr_res_parto, p.fechaParto.aFecha().corto()))}</td><td>${p.controlesHechos} / ${p.controlesTotal}</td></tr>"
            }
            propiosCiclos.forEach { k ->
                filas += "<tr><td>${esc(k.fechaMonta.aFecha().corto())}</td><td>${esc(servicio(c, k.tipoServicio, k.servicioCon))}</td><td>${esc(c.getString(R.string.pr_res_celo, k.fechaRepitioCelo.aFecha().corto()))}</td><td>${k.controlesHechos} / ${k.controlesTotal}</td></tr>"
            }
            if (a.estadoGestacion) {
                filas += "<tr><td>${esc(a.fechaMonta.aFecha().corto())}</td><td>${esc(servicio(c, a.tipoServicio, a.servicioCon))}</td><td>${esc(c.getString(R.string.pr_res_gestando, a.fechaProbableParto.aFecha().corto()))}</td><td>—</td></tr>"
            }
            if (filas.isEmpty()) sb.append("<p>—</p>") else {
                sb.append("<table><tr><th>${esc(c.getString(R.string.pr_h_monta))}</th><th>${esc(c.getString(R.string.pr_h_servicio))}</th><th>${esc(c.getString(R.string.pr_h_resultado))}</th><th>${esc(c.getString(R.string.pr_h_controles))}</th></tr>")
                filas.forEach { sb.append(it) }
                sb.append("</table>")
            }
        }

        if (o.controles && a.estadoGestacion) {
            val monta = a.fechaMonta.aFecha()
            val parto = a.fechaProbableParto.aFecha()
            val dias = ChronoUnit.DAYS.between(monta, parto).toInt().coerceAtLeast(1)
            val hechos = controles.filter { it.animalId == a.id }.associate { it.clave to it.fechaRealizada.aFecha() }
            sb.append("<h5>${esc(c.getString(R.string.pr_sec_controles))}</h5>")
            sb.append("<table><tr><th>${esc(c.getString(R.string.pr_h_control))}</th><th>${esc(c.getString(R.string.pr_h_previsto))}</th><th>${esc(c.getString(R.string.pr_h_realizado))}</th></tr>")
            Especies.hitosDe(a.especie, dias).sortedBy { it.fecha(monta, parto) }.forEach { h ->
                sb.append("<tr><td>${esc(TraduccionesHito.traducir(c, h.nombre))}</td><td>${esc(h.fecha(monta, parto).corto())}</td><td>${hechos[h.clave]?.let { esc(it.corto()) } ?: "—"}</td></tr>")
            }
            sb.append("</table>")
        }

        if (o.notas) {
            sb.append("<h5>${esc(c.getString(R.string.pr_sec_obs))}</h5>")
            val texto = listOfNotNull(a.notas, a.complicaciones?.let { c.getString(R.string.animales_complicaciones, it) }).joinToString("\n")
            sb.append("<div class=\"nota\">${esc(texto)}</div>")
        }

        sb.append("<div class=\"firmas\"><div>${esc(c.getString(R.string.pr_firma_vet))}</div><div>${esc(c.getString(R.string.pr_firma_resp))}</div></div>")
        sb.append("<div class=\"pie\">${esc(c.getString(R.string.pr_pie))}</div></body></html>")
        return sb.toString()
    }
}
