package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class PilltombasTypeConverters {
    @TypeConverter
    fun fromItemKind(value: ItemKind): String = value.name

    @TypeConverter
    fun toItemKind(value: String): ItemKind = runCatching { ItemKind.valueOf(value) }.getOrDefault(ItemKind.MEDICATION)

    @TypeConverter
    fun fromScheduleType(value: ScheduleType): String = value.name

    @TypeConverter
    fun toScheduleType(value: String): ScheduleType = runCatching { ScheduleType.valueOf(value) }.getOrDefault(ScheduleType.DAILY)

    @TypeConverter
    fun fromDurationType(value: DurationType): String = value.name

    @TypeConverter
    fun toDurationType(value: String): DurationType = runCatching { DurationType.valueOf(value) }.getOrDefault(DurationType.ONGOING)

    @TypeConverter
    fun fromDoseStatus(value: DoseStatus): String = value.name

    @TypeConverter
    fun toDoseStatus(value: String): DoseStatus = runCatching { DoseStatus.valueOf(value) }.getOrDefault(DoseStatus.TAKEN)
}

@Database(
    entities = [
        MedTaskEntity::class,
        ScheduleSlotEntity::class,
        DoseEventEntity::class,
        DosageChangeEntity::class,
        ExcludedOccurrenceEntity::class,
        HealthDiaryEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(PilltombasTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun medTaskDao(): MedTaskDao
    abstract fun doseEventDao(): DoseEventDao
    abstract fun healthDiaryDao(): HealthDiaryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `excluded_occurrences` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `itemId` INTEGER NOT NULL,
                        `excludedEpochDay` INTEGER NOT NULL,
                        FOREIGN KEY(`itemId`) REFERENCES `med_tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_excluded_occurrences_itemId` ON `excluded_occurrences` (`itemId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_excluded_occurrences_excludedEpochDay` ON `excluded_occurrences` (`excludedEpochDay`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_excluded_occurrences_itemId_excludedEpochDay` ON `excluded_occurrences` (`itemId`, `excludedEpochDay`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pilltombas_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
