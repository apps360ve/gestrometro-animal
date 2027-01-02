package com.gestrometro.animal.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PartoDao {
    @Query("SELECT * FROM partos ORDER BY fechaParto DESC")
    fun observarTodos(): Flow<List<Parto>>

    @Insert
    suspend fun insertar(parto: Parto)
}
