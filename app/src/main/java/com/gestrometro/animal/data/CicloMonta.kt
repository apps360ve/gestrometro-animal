package com.gestrometro.animal.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Historial de un animal: cada monta o inseminación que terminó porque repitió celo.
 * Guarda cuántos controles veterinarios se alcanzaron a hacer en ese ciclo.
 */
@Entity(
    tableName = "ciclos_monta",
    foreignKeys = [
        ForeignKey(
            entity = Animal::class,
            parentColumns = ["id"],
            childColumns = ["animalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["animalId"])]
)
data class CicloMonta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val animalId: Long,
    val fechaMonta: Long,
    val tipoServicio: String,
    val servicioCon: String? = null,
    val fechaRepitioCelo: Long,
    val controlesHechos: Int,
    val controlesTotal: Int
)
