package com.forge.gym.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [MemberEntity::class, PaymentEntity::class, AttendanceEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class GymDatabase : RoomDatabase() {
    abstract fun gymDao(): GymDao

    companion object {
        @Volatile private var instance: GymDatabase? = null

        fun get(context: Context): GymDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                GymDatabase::class.java,
                "forge-gym.db",
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `attendance` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `remoteId` TEXT,
                        `memberId` INTEGER,
                        `memberName` TEXT NOT NULL,
                        `checkInAt` INTEGER NOT NULL,
                        `checkOutAt` INTEGER,
                        `source` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `modifiedByOwner` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `syncPending` INTEGER NOT NULL
                    )""".trimIndent(),
                )
            }
        }
    }
}
