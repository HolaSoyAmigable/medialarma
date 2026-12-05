package com.medialarma.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [MedicationEntity::class, ScheduleEntity::class, IntakeEntity::class, MetaEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun medicationDao(): MedicationDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun intakeDao(): IntakeDao
    abstract fun metaDao(): MetaDao

    /** Borra todos los datos locales (al cerrar sesión o al entrar con otra cuenta). */
    suspend fun clearLocalData() = withTransaction {
        intakeDao().clear()
        scheduleDao().clear()
        medicationDao().clear()
        metaDao().clear()
    }

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "medialarma.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()

        /** v2: fecha de la foto del medicamento en el servidor (la foto en sí se guarda como archivo). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medications ADD COLUMN photoUpdatedAt TEXT")
            }
        }

        /** v3: inventario, "solo cuando lo necesito" e instrucciones de la toma. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medications ADD COLUMN stock INTEGER")
                db.execSQL("ALTER TABLE medications ADD COLUMN refillThreshold INTEGER")
                db.execSQL("ALTER TABLE medications ADD COLUMN asNeeded INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE medications ADD COLUMN maxDailyDoses INTEGER")
                db.execSQL("ALTER TABLE medications ADD COLUMN instructions TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
