package com.gestrometro.animal.data

import kotlinx.coroutines.flow.Flow

class AnimalRepository(
    private val dao: AnimalDao,
    private val controlDao: ControlVetDao,
    private val cicloDao: CicloMontaDao,
    private val partoDao: PartoDao
) {

    val animales: Flow<List<Animal>> = dao.observarTodos()
    val total: Flow<Int> = dao.contarTodos()
    val enGestacion: Flow<Int> = dao.contarEnGestacion()
    val paridas: Flow<Int> = dao.contarParidas()

    suspend fun obtener(id: Long): Animal? = dao.obtener(id)
    suspend fun activosConRecordatorio(): List<Animal> = dao.obtenerConRecordatorioActivo()
    suspend fun todosUnaVez(): List<Animal> = dao.obtenerTodosUnaVez()
    suspend fun eliminarTodos() = dao.eliminarTodos()
    suspend fun insertar(animal: Animal): Long = dao.insertar(animal)
    suspend fun actualizar(animal: Animal) = dao.actualizar(animal)
    suspend fun eliminar(animal: Animal) = dao.eliminar(animal)

    val controles: Flow<List<ControlVet>> = controlDao.observarTodos()
    suspend fun controlesUnaVez(): List<ControlVet> = controlDao.obtenerTodosUnaVez()
    suspend fun marcarControl(control: ControlVet) = controlDao.guardar(control)
    suspend fun quitarControl(animalId: Long, clave: String) = controlDao.quitar(animalId, clave)

    suspend fun quitarControlesDe(animalId: Long) = controlDao.quitarTodosDe(animalId)

    val ciclos: Flow<List<CicloMonta>> = cicloDao.observarTodos()
    suspend fun guardarCiclo(ciclo: CicloMonta) = cicloDao.insertar(ciclo)

    val partos: Flow<List<Parto>> = partoDao.observarTodos()
    suspend fun guardarParto(parto: Parto) = partoDao.insertar(parto)
}
