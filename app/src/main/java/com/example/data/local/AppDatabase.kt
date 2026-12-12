package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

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
        HealthDiaryEntity::class
    ],
    version = 1,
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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pilltombas_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
