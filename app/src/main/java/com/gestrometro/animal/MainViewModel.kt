package com.gestrometro.animal

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import android.net.Uri
import androidx.core.app.NotificationManagerCompat
import com.gestrometro.animal.backup.ArchivoNoValido
import com.gestrometro.animal.backup.ExcelBackup
import com.gestrometro.animal.ui.Fotos
import androidx.lifecycle.viewModelScope
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.AnimalRepository
import com.gestrometro.animal.data.AppDatabase
import com.gestrometro.animal.data.CicloMonta
import com.gestrometro.animal.data.ControlVet
import com.gestrometro.animal.data.Idioma
import com.gestrometro.animal.data.Parto
import com.gestrometro.animal.data.Preferencias
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.PerfilGestacion
import com.gestrometro.animal.domain.Resultado
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.aMillis
import com.gestrometro.animal.notifications.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Estado de la calculadora; también alimenta el formulario ("Guardar en Rebaño"). */
data class CalcState(
    val especieId: String = "vaca",
    val customNombre: String = "",
    val customPromedio: String = "",
    val customMin: String = "",
    val customMax: String = "",
    val montaEpochDay: Long = LocalDate.now().toEpochDay(),
    /** Animal registrado a partir de este cálculo (para alternar su recordatorio con la campanita). */
    val animalRegistradoId: Long? = null
) {
    val monta: LocalDate get() = LocalDate.ofEpochDay(montaEpochDay)

    /** Perfil de gestación válido, o null si la especie personalizada está incompleta. */
    fun perfil(): PerfilGestacion? {
        if (especieId != Especies.ID_PERSONALIZADA) return Especies.porId(especieId)
        val prom = customPromedio.toIntOrNull() ?: return null
        val min = customMin.toIntOrNull() ?: prom
        val max = customMax.toIntOrNull() ?: prom
        if (customNombre.isBlank() || prom <= 0 || min > prom || max < prom) return null
        return PerfilGestacion(
            Especies.ID_PERSONALIZADA, customNombre.trim(), "🐾",
            prom, min, max, Especies.hitosGenericos(prom)
        )
    }
}

data class Estadisticas(val total: Int = 0, val enGestacion: Int = 0, val paridas: Int = 0)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AnimalRepository(
        AppDatabase.get(app).animalDao(),
        AppDatabase.get(app).controlVetDao(),
        AppDatabase.get(app).cicloMontaDao(), AppDatabase.get(app).partoDao()
    )

    val animales: StateFlow<List<Animal>> =
        repo.animales.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val estadisticas: StateFlow<Estadisticas> =
        combine(repo.total, repo.enGestacion, repo.paridas) { t, g, p -> Estadisticas(t, g, p) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estadisticas())

    /** Controles veterinarios ya realizados (para el apartado «Control veterinario»). */
    val controles: StateFlow<List<ControlVet>> =
        repo.controles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Marca un control como realizado en [fecha] (si ya estaba marcado, cambia la fecha). */
    fun marcarControl(animalId: Long, clave: String, fecha: LocalDate) {
        viewModelScope.launch {
            repo.marcarControl(ControlVet(animalId = animalId, clave = clave, fechaRealizada = fecha.aMillis()))
        }
    }

    fun quitarControl(animalId: Long, clave: String) {
        viewModelScope.launch { repo.quitarControl(animalId, clave) }
    }

    /** Historial de montas anteriores (cada vez que un animal repitió celo). */
    val ciclos: StateFlow<List<CicloMonta>> =
        repo.ciclos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Partos registrados de todos los animales. */
    val partos: StateFlow<List<Parto>> =
        repo.partos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Registra el parto (crías machos, hembras y muertas) y pasa al animal a «parida». */
    fun registrarParto(animal: Animal, fecha: LocalDate, machos: Int, hembras: Int, muertas: Int, notas: String?) {
        viewModelScope.launch {
            val dias = ChronoUnit.DAYS.between(animal.fechaMonta.aFecha(), animal.fechaProbableParto.aFecha()).toInt().coerceAtLeast(1)
            val total = Especies.hitosDe(animal.especie, dias).size
            val hechos = repo.controlesUnaVez().count { it.animalId == animal.id }
            repo.guardarParto(
                Parto(
                    animalId = animal.id,
                    fechaParto = fecha.aMillis(),
                    machos = machos,
                    hembras = hembras,
                    muertas = muertas,
                    notas = notas?.trim()?.ifBlank { null },
                    fechaMonta = animal.fechaMonta,
                    tipoServicio = animal.tipoServicio,
                    servicioCon = animal.servicioCon,
                    controlesHechos = hechos,
                    controlesTotal = total
                )
            )
            val nuevo = animal.copy(estadoGestacion = false, esperandoMonta = false)
            repo.actualizar(nuevo)
            AlarmScheduler.programar(getApplication(), nuevo) // cancela la alerta de parto
        }
    }

    /**
     * El animal repitió celo: se guarda el ciclo en el historial, se reinician sus controles y queda
     * «esperando monta» (sin gestación, sin alerta de parto) hasta que se registre el próximo servicio.
     */
    fun repitioCelo(animal: Animal, fecha: LocalDate) {
        viewModelScope.launch {
            val monta = animal.fechaMonta.aFecha()
            val dias = ChronoUnit.DAYS.between(monta, animal.fechaProbableParto.aFecha()).toInt().coerceAtLeast(1)
            val total = Especies.hitosDe(animal.especie, dias).size
            val hechos = repo.controlesUnaVez().count { it.animalId == animal.id }
            repo.guardarCiclo(
                CicloMonta(
                    animalId = animal.id,
                    fechaMonta = animal.fechaMonta,
                    tipoServicio = animal.tipoServicio,
                    servicioCon = animal.servicioCon,
                    fechaRepitioCelo = fecha.aMillis(),
                    controlesHechos = hechos,
                    controlesTotal = total
                )
            )
            repo.quitarControlesDe(animal.id)
            val nuevo = animal.copy(estadoGestacion = false, esperandoMonta = true)
            repo.actualizar(nuevo)
            AlarmScheduler.programar(getApplication(), nuevo) // cancela la alerta de parto
        }
    }

    /** Registra el nuevo servicio: calcula el nuevo parto probable y los cuidados empiezan de cero. */
    fun registrarNuevaMonta(animal: Animal, fecha: LocalDate, tipoServicio: String, servicioCon: String?) {
        viewModelScope.launch {
            // Especie del catálogo: su promedio; personalizada: la duración que ya tenía el animal.
            val duracion = Especies.porNombre(animal.especie)?.promedio
                ?: ChronoUnit.DAYS.between(animal.fechaMonta.aFecha(), animal.fechaProbableParto.aFecha()).toInt().coerceAtLeast(1)
            val nuevo = animal.copy(
                fechaMonta = fecha.aMillis(),
                fechaProbableParto = fecha.plusDays(duracion.toLong()).aMillis(),
                tipoServicio = tipoServicio,
                servicioCon = servicioCon?.trim()?.ifBlank { null },
                estadoGestacion = true,
                esperandoMonta = false
            )
            repo.quitarControlesDe(animal.id)
            repo.actualizar(nuevo)
            AlarmScheduler.programar(getApplication(), nuevo, avisarSiYaPaso = true)
        }
    }


    private val _calc = MutableStateFlow(CalcState())
    val calc: StateFlow<CalcState> = _calc.asStateFlow()

    /** Cambia los datos de la calculadora; esto desvincula el animal registrado antes. */
    fun actualizarCalc(cambio: (CalcState) -> CalcState) {
        _calc.update { cambio(it).copy(animalRegistradoId = null) }
    }

    // ---------- Edición de un animal ya guardado (estado separado del de la calculadora) ----------

    private val _editando = MutableStateFlow<Animal?>(null)
    val editando: StateFlow<Animal?> = _editando.asStateFlow()

    private val _calcEdicion = MutableStateFlow(CalcState())
    val calcEdicion: StateFlow<CalcState> = _calcEdicion.asStateFlow()

    fun actualizarCalcEdicion(cambio: (CalcState) -> CalcState) {
        _calcEdicion.update(cambio)
    }

    fun iniciarEdicion(animal: Animal) {
        val perfil = Especies.porNombre(animal.especie)
        val dias = ChronoUnit.DAYS.between(animal.fechaMonta.aFecha(), animal.fechaProbableParto.aFecha())
            .toInt().coerceAtLeast(1)
        _calcEdicion.value = CalcState(
            especieId = perfil?.id ?: Especies.ID_PERSONALIZADA,
            customNombre = if (perfil == null) animal.especie else "",
            customPromedio = if (perfil == null) dias.toString() else "",
            customMin = if (perfil == null) dias.toString() else "",
            customMax = if (perfil == null) dias.toString() else "",
            montaEpochDay = animal.fechaMonta.aFecha().toEpochDay()
        )
        _editando.value = animal
    }

    fun terminarEdicion() {
        _editando.value = null
    }

    /** Guarda los cambios; solo re-avisa de inmediato si cambió la fecha de parto, los días o se activó la alerta. */
    fun actualizarAnimal(nuevo: Animal, alTerminar: () -> Unit) {
        viewModelScope.launch {
            val anterior = repo.obtener(nuevo.id)
            repo.actualizar(nuevo)
            val cambioAviso = anterior == null ||
                anterior.fechaProbableParto != nuevo.fechaProbableParto ||
                anterior.diasAnticipacionRecordatorio != nuevo.diasAnticipacionRecordatorio ||
                (!anterior.recordatorioActivo && nuevo.recordatorioActivo) ||
                (!anterior.estadoGestacion && nuevo.estadoGestacion)
            AlarmScheduler.programar(getApplication(), nuevo, avisarSiYaPaso = cambioAviso)
            _editando.value = null
            alTerminar()
        }
    }

    /** Texto traducido al idioma elegido en la app (para mensajes fuera de composables). */
    private fun t(id: Int, vararg args: Any): String =
        Idioma.envolver(getApplication<Application>()).getString(id, *args)

    private fun diasAnticipacion() = Preferencias.diasAnticipacion(getApplication())

    private fun nuevoAnimal(
        arete: String,
        perfil: PerfilGestacion,
        resultado: Resultado,
        monta: LocalDate,
        alerta: Boolean
    ) = Animal(
        areteIdNombre = arete.trim(),
        especie = perfil.nombre,
        fechaMonta = monta.aMillis(),
        fechaProbableParto = resultado.fechaPromedio.aMillis(),
        recordatorioActivo = alerta,
        diasAnticipacionRecordatorio = diasAnticipacion(),
        fechaRegistro = LocalDate.now().aMillis()
    )

    /** Registro rápido desde la campanita de la calculadora. */
    fun registrarRapido(arete: String, alerta: Boolean, perfil: PerfilGestacion, resultado: Resultado) {
        viewModelScope.launch {
            val animal = nuevoAnimal(arete, perfil, resultado, _calc.value.monta, alerta)
            val id = repo.insertar(animal)
            AlarmScheduler.programar(getApplication(), animal.copy(id = id), avisarSiYaPaso = true)
            _calc.update { it.copy(animalRegistradoId = id) }
        }
    }

    /** Guardado completo desde el formulario: inserta en Room y programa la notificación. */
    fun guardarAnimal(animal: Animal, alTerminar: () -> Unit) {
        viewModelScope.launch {
            val id = repo.insertar(animal)
            AlarmScheduler.programar(getApplication(), animal.copy(id = id), avisarSiYaPaso = true)
            alTerminar()
        }
    }

    fun alternarRecordatorio(animal: Animal) {
        viewModelScope.launch {
            val nuevo = animal.copy(recordatorioActivo = !animal.recordatorioActivo)
            repo.actualizar(nuevo)
            AlarmScheduler.programar(getApplication(), nuevo, avisarSiYaPaso = true)
        }
    }

    fun marcarParida(animal: Animal, parida: Boolean) {
        viewModelScope.launch {
            val nuevo = animal.copy(estadoGestacion = !parida)
            repo.actualizar(nuevo)
            AlarmScheduler.programar(getApplication(), nuevo) // cancela si ya parió
        }
    }

    fun eliminar(animal: Animal) {
        viewModelScope.launch {
            AlarmScheduler.cancelar(getApplication(), animal.id)
            repo.eliminar(animal)
        }
    }

    private suspend fun borrarTodoInterno() {
        val contexto = getApplication<Application>()
        repo.todosUnaVez().forEach { AlarmScheduler.cancelar(contexto, it.id) }
        NotificationManagerCompat.from(contexto).cancelAll()
        repo.eliminarTodos()
        withContext(Dispatchers.IO) { File(contexto.filesDir, "fotos").deleteRecursively() }
        _editando.value = null
        _calc.update { it.copy(animalRegistradoId = null) }
    }

    /** Borra todos los registros locales: base de datos, fotos guardadas, alarmas y notificaciones. */
    fun borrarTodosLosRegistros(alTerminar: () -> Unit) {
        viewModelScope.launch {
            borrarTodoInterno()
            alTerminar()
        }
    }

    // ---------- Respaldo en Excel ----------

    private val _colorTema = MutableStateFlow(Preferencias.colorTema(app))
    /** Color de la app elegido por el usuario (ARGB); null = verde predeterminado. */
    val colorTema: StateFlow<Int?> = _colorTema.asStateFlow()

    private val _modoTema = MutableStateFlow(Preferencias.modoTema(app))
    /** 0 = igual que el sistema, 1 = claro, 2 = oscuro (modo nocturno). */
    val modoTema: StateFlow<Int> = _modoTema.asStateFlow()

    fun cambiarModoTema(modo: Int) {
        Preferencias.guardarModoTema(getApplication(), modo)
        _modoTema.value = modo
    }

    fun cambiarColorTema(color: Int?) {
        Preferencias.guardarColorTema(getApplication(), color)
        _colorTema.value = color
    }

    private val _ocupado = MutableStateFlow(false)
    val ocupado: StateFlow<Boolean> = _ocupado.asStateFlow()

    fun exportarExcel(destino: Uri, alTerminar: (String) -> Unit) {
        viewModelScope.launch {
            _ocupado.value = true
            val contexto = getApplication<Application>()
            val mensaje = try {
                val lista = repo.todosUnaVez()
                val controles = repo.controlesUnaVez()
                withContext(Dispatchers.IO) {
                    val salida = contexto.contentResolver.openOutputStream(destino, "w")
                        ?: throw java.io.IOException("Sin salida")
                    ExcelBackup.exportar(contexto, lista, controles, salida)
                }
                t(R.string.vm_respaldo_ok, lista.size, controles.size)
            } catch (e: Exception) {
                t(R.string.vm_respaldo_error)
            }
            _ocupado.value = false
            alTerminar(mensaje)
        }
    }

    private fun clave(a: Animal) = "${a.areteIdNombre.lowercase()}|${a.especie.lowercase()}|${a.fechaMonta}"

    /**
     * Importa un respaldo en Excel. [reemplazar] borra primero todo lo actual; si no, combina
     * y omite los registros que ya existen (mismo arete, especie y fecha de monta).
     */
    fun importarExcel(origen: Uri, reemplazar: Boolean, alTerminar: (String) -> Unit) {
        viewModelScope.launch {
            _ocupado.value = true
            val contexto = getApplication<Application>()
            val mensaje = try {
                val lectura = withContext(Dispatchers.IO) { ExcelBackup.leer(contexto, origen) }
                if (lectura.filas.isEmpty()) {
                    t(R.string.vm_importar_vacio) +
                        resumenErrores(lectura.errores)
                } else {
                    if (reemplazar) borrarTodoInterno()
                    // clave de identidad del animal -> id en esta base (existentes y recién importados)
                    val ids = HashMap<String, Long>()
                    repo.todosUnaVez().forEach { ids[clave(it)] = it.id }
                    var nuevos = 0
                    var repetidos = 0
                    for (fila in lectura.filas) {
                        val k = clave(fila.animal)
                        if (k in ids) { repetidos++; continue }
                        val foto = fila.idOriginal?.let { lectura.fotos[it] }?.let { guardarFoto(it) }
                        val animal = fila.animal.copy(fotoUri = foto)
                        val id = repo.insertar(animal)
                        ids[k] = id
                        AlarmScheduler.programar(contexto, animal.copy(id = id))
                        nuevos++
                    }
                    // Controles veterinarios: se agregan los que no estaban marcados todavía.
                    val yaMarcados = repo.controlesUnaVez().map { it.animalId to it.clave }.toMutableSet()
                    var controlesNuevos = 0
                    for (c in lectura.controles) {
                        val id = ids["${c.arete.lowercase()}|${c.especie.lowercase()}|${c.fechaMonta}"] ?: continue
                        if (!yaMarcados.add(id to c.clave)) continue
                        repo.marcarControl(ControlVet(animalId = id, clave = c.clave, fechaRealizada = c.fechaRealizada))
                        controlesNuevos++
                    }
                    buildString {
                        append(t(R.string.vm_importar_ok, nuevos, controlesNuevos))
                        if (repetidos > 0) append(" ").append(t(R.string.vm_importar_omitidos, repetidos))
                        append(resumenErrores(lectura.errores))
                    }
                }
            } catch (e: ArchivoNoValido) {
                e.message ?: t(R.string.vm_importar_archivo_invalido)
            } catch (e: Exception) {
                t(R.string.vm_importar_error)
            }
            _ocupado.value = false
            alTerminar(mensaje)
        }
    }

    private fun resumenErrores(errores: List<String>): String =
        if (errores.isEmpty()) "" else
            "\n\n" + t(R.string.vm_importar_filas_error, errores.size) + "\n" + errores.take(5).joinToString("\n") +
                if (errores.size > 5) "\n…" else ""

    private suspend fun guardarFoto(bytes: ByteArray): String? = withContext(Dispatchers.IO) {
        try {
            val contexto = getApplication<Application>()
            val archivo = Fotos.nuevoArchivo(contexto)
            archivo.writeBytes(bytes)
            Fotos.uriDe(contexto, archivo).toString()
        } catch (e: Exception) {
            null
        }
    }

    fun reprogramarAlertas() {
        viewModelScope.launch {
            AlarmScheduler.reprogramarTodas(getApplication(), repo.activosConRecordatorio())
        }
    }
}
