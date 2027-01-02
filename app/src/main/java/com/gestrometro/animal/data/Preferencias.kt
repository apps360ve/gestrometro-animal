package com.gestrometro.animal.data

import android.content.Context

/** Ajustes simples guardados en el teléfono (SharedPreferences). */
object Preferencias {
    private const val ARCHIVO = "ajustes"
    private const val K_DIAS = "dias_anticipacion"
    private const val K_COLOR = "color_tema"
    private const val K_MODO = "modo_tema"
    private const val K_CONTAR = "contar_instalacion"
    private const val K_BUSCAR_AUTO = "buscar_actualizaciones_auto"
    private const val K_VERSION_OMITIDA = "version_omitida"
    const val DIAS_POR_DEFECTO = 5

    fun diasAnticipacion(context: Context): Int =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getInt(K_DIAS, DIAS_POR_DEFECTO)

    /** Color elegido por el usuario (ARGB). `null` = verde predeterminado. */
    fun colorTema(context: Context): Int? {
        val p = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        return if (p.contains(K_COLOR)) p.getInt(K_COLOR, 0) else null
    }

    fun guardarColorTema(context: Context, color: Int?) {
        val e = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit()
        if (color == null) e.remove(K_COLOR) else e.putInt(K_COLOR, color)
        e.apply()
    }

    fun guardarDiasAnticipacion(context: Context, dias: Int) {
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putInt(K_DIAS, dias).apply()
    }

    /** Modo de pantalla: [MODO_SISTEMA] (igual que el teléfono), [MODO_CLARO] o [MODO_OSCURO] (modo nocturno). */
    const val MODO_SISTEMA = 0
    const val MODO_CLARO = 1
    const val MODO_OSCURO = 2

    fun modoTema(context: Context): Int =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getInt(K_MODO, MODO_SISTEMA)

    fun guardarModoTema(context: Context, modo: Int) {
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putInt(K_MODO, modo).apply()
    }

    /** Buscar actualizaciones al abrir la app (solo versión «directo»). Activado por defecto. */
    /** El usuario puede desactivar el conteo de instalaciones (Configuración → Acerca de / Legal). */
    fun contarInstalacion(context: Context): Boolean =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getBoolean(K_CONTAR, true)

    fun guardarContarInstalacion(context: Context, activo: Boolean) {
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putBoolean(K_CONTAR, activo).apply()
    }

    fun buscarActualizacionesAuto(context: Context): Boolean =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getBoolean(K_BUSCAR_AUTO, true)

    fun guardarBuscarActualizacionesAuto(context: Context, activo: Boolean) {
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putBoolean(K_BUSCAR_AUTO, activo).apply()
    }

    /** Versión que el usuario dejó para «más tarde»: la búsqueda automática no vuelve a molestar por ella. */
    fun versionOmitida(context: Context): Int =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getInt(K_VERSION_OMITIDA, 0)

    fun guardarVersionOmitida(context: Context, versionCode: Int) {
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putInt(K_VERSION_OMITIDA, versionCode).apply()
    }
}
