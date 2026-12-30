package com.gestrometro.animal.actualizacion

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gestrometro.animal.BuildConfig
import com.gestrometro.animal.R
import com.gestrometro.animal.data.Idioma
import com.gestrometro.animal.data.Preferencias
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface EstadoActualizacion {
    data object Inactivo : EstadoActualizacion
    data object Buscando : EstadoActualizacion
    data object AlDia : EstadoActualizacion
    data class Disponible(val info: InfoActualizacion) : EstadoActualizacion
    /** Falta permitir «instalar apps desconocidas» para esta app. */
    data class NecesitaPermiso(val info: InfoActualizacion) : EstadoActualizacion
    data class Descargando(val info: InfoActualizacion, val progreso: Float) : EstadoActualizacion
    data class Error(val mensaje: String) : EstadoActualizacion
}

class ActualizacionViewModel(app: Application) : AndroidViewModel(app) {

    private val _estado = MutableStateFlow<EstadoActualizacion>(EstadoActualizacion.Inactivo)
    val estado: StateFlow<EstadoActualizacion> = _estado.asStateFlow()

    private val _buscarAuto = MutableStateFlow(Preferencias.buscarActualizacionesAuto(app))
    val buscarAuto: StateFlow<Boolean> = _buscarAuto.asStateFlow()

    private var trabajo: Job? = null

    fun cambiarBuscarAuto(activo: Boolean) {
        Preferencias.guardarBuscarActualizacionesAuto(getApplication(), activo)
        _buscarAuto.value = activo
    }

    /**
     * Busca una versión nueva. Con [manual] = true (botón) siempre muestra el resultado;
     * si no (al abrir la app) solo avisa cuando hay una versión nueva que el usuario no dejó para «más tarde».
     */
    fun buscar(manual: Boolean) {
        if (!BuildConfig.ACTUALIZADOR) return
        if (!manual && !_buscarAuto.value) return
        val actual = _estado.value
        if (actual is EstadoActualizacion.Buscando || actual is EstadoActualizacion.Descargando) return
        if (manual) _estado.value = EstadoActualizacion.Buscando
        trabajo = viewModelScope.launch {
            try {
                val info = Actualizador.buscar()
                _estado.value = when {
                    info == null -> if (manual) EstadoActualizacion.AlDia else EstadoActualizacion.Inactivo
                    !manual && info.versionCode == Preferencias.versionOmitida(getApplication()) -> EstadoActualizacion.Inactivo
                    else -> EstadoActualizacion.Disponible(info)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.value = if (manual) {
                    EstadoActualizacion.Error(textoError(e, R.string.upd_err_buscar))
                } else {
                    EstadoActualizacion.Inactivo
                }
            }
        }
    }

    /** Descarga la versión nueva y abre el instalador del sistema. */
    fun descargarEInstalar(info: InfoActualizacion) {
        val contexto = getApplication<Application>()
        if (!Actualizador.puedeInstalar(contexto)) {
            _estado.value = EstadoActualizacion.NecesitaPermiso(info)
            return
        }
        _estado.value = EstadoActualizacion.Descargando(info, 0f)
        trabajo = viewModelScope.launch {
            try {
                val apk = Actualizador.descargar(contexto, info) { p ->
                    _estado.value = EstadoActualizacion.Descargando(info, p)
                }
                _estado.value = EstadoActualizacion.Inactivo
                Actualizador.instalar(contexto, apk)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.value = EstadoActualizacion.Error(textoError(e, R.string.upd_err_descargar))
            }
        }
    }

    /** Mensaje de error ya traducido al idioma elegido en la app. */
    private fun textoError(e: Exception, @StringRes porDefecto: Int): String {
        val ctx = Idioma.envolver(getApplication<Application>())
        return when {
            e is ErrorActualizacion -> ctx.getString(e.mensaje)
            !e.message.isNullOrBlank() -> e.message!!
            else -> ctx.getString(porDefecto)
        }
    }

    fun abrirPermiso() {
        Actualizador.abrirPermisoDeInstalacion(getApplication())
    }

    /** «Más tarde»: la búsqueda automática no vuelve a avisar de esta misma versión. */
    fun masTarde(info: InfoActualizacion) {
        Preferencias.guardarVersionOmitida(getApplication(), info.versionCode)
        _estado.value = EstadoActualizacion.Inactivo
    }

    /** Cierra el aviso; si había una descarga en curso, la cancela. */
    fun cerrar() {
        trabajo?.cancel()
        _estado.value = EstadoActualizacion.Inactivo
    }
}
