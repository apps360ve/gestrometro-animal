package com.gestrometro.animal.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CicloMontaDao {
    @Query("SELECT * FROM ciclos_monta ORDER BY fechaMonta DESC")
    fun observarTodos(): Flow<List<CicloMonta>>

    @Insert
    suspend fun insertar(ciclo: CicloMonta)
}
