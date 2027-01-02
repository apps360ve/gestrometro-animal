package com.gestrometro.animal.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Registro de un parto: cuántas crías nacieron (machos, hembras vivos y muertas) y de qué monta vino. */
@Entity(
    tableName = "partos",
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
data class Parto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val animalId: Long,
    val fechaParto: Long,
    val machos: Int,
    val hembras: Int,
    val muertas: Int,
    val notas: String? = null,
    val fechaMonta: Long,
    val tipoServicio: String,
    val servicioCon: String? = null,
    val controlesHechos: Int = 0,
    val controlesTotal: Int = 0
) {
    val total: Int get() = machos + hembras + muertas
    val vivas: Int get() = machos + hembras
}
