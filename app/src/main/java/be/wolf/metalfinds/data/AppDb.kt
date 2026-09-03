package be.wolf.metalfinds.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [FindEntity::class, ZoneEntity::class, FindImageEntity::class, TrackingLogEntity::class], version = 13, exportSchema = true)
abstract class AppDb : RoomDatabase() {
    abstract fun findDao(): FindDao
    abstract fun zoneDao(): ZoneDao
    abstract fun findImageDao(): FindImageDao
    abstract fun trackingLogDao(): TrackingLogDao

    companion object {
        @Volatile private var INSTANCE: AppDb? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE finds ADD COLUMN groupName TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE finds ADD COLUMN acquiredAt INTEGER")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE zones ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE finds ADD COLUMN zoneName TEXT NOT NULL DEFAULT 'undefined'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE find_images ADD COLUMN sourceImageUri TEXT")
                database.execSQL("ALTER TABLE find_images ADD COLUMN cropLeft REAL")
                database.execSQL("ALTER TABLE find_images ADD COLUMN cropTop REAL")
                database.execSQL("ALTER TABLE find_images ADD COLUMN cropWidth REAL")
                database.execSQL("ALTER TABLE find_images ADD COLUMN cropHeight REAL")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE zones ADD COLUMN previewImagePath TEXT")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE find_images ADD COLUMN rotationDegrees INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE finds ADD COLUMN photoStoragePath TEXT")
                database.execSQL("ALTER TABLE find_images ADD COLUMN storagePath TEXT")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE finds ADD COLUMN exportedAt INTEGER")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tracking_logs` (`id` TEXT NOT NULL, `zoneId` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `accuracyMeters` REAL, PRIMARY KEY(`id`), FOREIGN KEY(`zoneId`) REFERENCES `zones`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_tracking_logs_zoneId` ON `tracking_logs` (`zoneId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_tracking_logs_zoneId_timestamp` ON `tracking_logs` (`zoneId`, `timestamp`)")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE tracking_logs ADD COLUMN trackingSessionId TEXT NOT NULL DEFAULT ''")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_tracking_logs_zoneId_trackingSessionId_timestamp` ON `tracking_logs` (`zoneId`, `trackingSessionId`, `timestamp`)")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE tracking_logs ADD COLUMN captureIntervalMillis INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun get(context: Context): AppDb = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context, AppDb::class.java, "metal-finds.db")
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13)
                .build()
                .also { INSTANCE = it }
        }
    }
}
