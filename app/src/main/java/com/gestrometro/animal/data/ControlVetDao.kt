package com.gestrometro.animal.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ControlVetDao {

    @Query("SELECT * FROM controles_vet")
    fun observarTodos(): Flow<List<ControlVet>>

    @Query("SELECT * FROM controles_vet")
    suspend fun obtenerTodosUnaVez(): List<ControlVet>

    /** Si ya existía una marca para ese animal y ese control, se reemplaza (cambia la fecha). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(control: ControlVet)

    @Query("DELETE FROM controles_vet WHERE animalId = :animalId")
    suspend fun quitarTodosDe(animalId: Long)

    @Query("DELETE FROM controles_vet WHERE animalId = :animalId AND clave = :clave")
    suspend fun quitar(animalId: Long, clave: String)
}
