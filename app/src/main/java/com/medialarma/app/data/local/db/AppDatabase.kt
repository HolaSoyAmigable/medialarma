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
    version = 2,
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
                .addMigrations(MIGRATION_1_2)
                .build()

        /** v2: fecha de la foto del medicamento en el servidor (la foto en sí se guarda como archivo). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medications ADD COLUMN photoUpdatedAt TEXT")
            }
        }
    }
}
