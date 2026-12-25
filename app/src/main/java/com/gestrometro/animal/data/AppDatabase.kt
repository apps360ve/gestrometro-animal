package com.gestrometro.animal.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Animal::class, ControlVet::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun animalDao(): AnimalDao
    abstract fun controlVetDao(): ControlVetDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        /** v1 -> v2: agrega la tabla de controles veterinarios realizados (los animales no se tocan). */
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `controles_vet` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`animalId` INTEGER NOT NULL, " +
                        "`clave` TEXT NOT NULL, " +
                        "`fechaRealizada` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`animalId`) REFERENCES `animales`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_controles_vet_animalId_clave` " +
                        "ON `controles_vet` (`animalId`, `clave`)"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gestrometro.db"
                ).addMigrations(MIGRACION_1_2).build().also { instancia = it }
            }
    }
}
