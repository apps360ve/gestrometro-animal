package com.gestrometro.animal.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Animal::class, ControlVet::class, CicloMonta::class, Parto::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun animalDao(): AnimalDao
    abstract fun controlVetDao(): ControlVetDao
    abstract fun cicloMontaDao(): CicloMontaDao
    abstract fun partoDao(): PartoDao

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

        /** v2 -> v3: estado «esperando monta» en los animales y tabla del historial de montas. */
        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `animales` ADD COLUMN `esperandoMonta` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ciclos_monta` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`animalId` INTEGER NOT NULL, " +
                        "`fechaMonta` INTEGER NOT NULL, " +
                        "`tipoServicio` TEXT NOT NULL, " +
                        "`fechaRepitioCelo` INTEGER NOT NULL, " +
                        "`controlesHechos` INTEGER NOT NULL, " +
                        "`controlesTotal` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`animalId`) REFERENCES `animales`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ciclos_monta_animalId` ON `ciclos_monta` (`animalId`)")
            }
        }

        /** v3 -> v4: raza y «servicio con» en los animales, y tabla de partos. */
        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `animales` ADD COLUMN `raza` TEXT")
                db.execSQL("ALTER TABLE `animales` ADD COLUMN `servicioCon` TEXT")
                db.execSQL("ALTER TABLE `ciclos_monta` ADD COLUMN `servicioCon` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `partos` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`animalId` INTEGER NOT NULL, " +
                        "`fechaParto` INTEGER NOT NULL, " +
                        "`machos` INTEGER NOT NULL, " +
                        "`hembras` INTEGER NOT NULL, " +
                        "`muertas` INTEGER NOT NULL, " +
                        "`notas` TEXT, " +
                        "`fechaMonta` INTEGER NOT NULL, " +
                        "`tipoServicio` TEXT NOT NULL, " +
                        "`servicioCon` TEXT, " +
                        "`controlesHechos` INTEGER NOT NULL, " +
                        "`controlesTotal` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`animalId`) REFERENCES `animales`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_partos_animalId` ON `partos` (`animalId`)")
            }
        }

        fun get(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gestrometro.db"
                ).addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4).build().also { instancia = it }
            }
    }
}
