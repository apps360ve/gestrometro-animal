package com.gestrometro.animal.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Control veterinario ya realizado para un animal. [clave] identifica el hito (ver Hito.clave) y
 * [fechaRealizada] es el día (inicio del día local, en ms) en que se hizo. Si se borra el animal, se borran sus controles.
 */
@Entity(
    tableName = "controles_vet",
    foreignKeys = [
        ForeignKey(
            entity = Animal::class,
            parentColumns = ["id"],
            childColumns = ["animalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["animalId", "clave"], unique = true)]
)
data class ControlVet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val animalId: Long,
    val clave: String,
    val fechaRealizada: Long
)
