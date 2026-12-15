package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ObservationEntity::class,
        SourceStatusEntity::class,
        IngestionJobEntity::class,
        SatelliteProductEntity::class,
        GisFeatureEntity::class,
        LocalCitizenReportEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CivicDatabase : RoomDatabase() {
    abstract fun civicDao(): CivicDao

    companion object {
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `local_citizen_reports_2026` (`localId` TEXT NOT NULL PRIMARY KEY, `category` TEXT NOT NULL, `description` TEXT NOT NULL, `address` TEXT NOT NULL, `locationPrecision` TEXT NOT NULL, `latitude` REAL, `longitude` REAL, `gpsAccuracyMeters` REAL, `waterEvidenceClass` TEXT, `privacyAnonymized` INTEGER NOT NULL, `gpsConsentGranted` INTEGER NOT NULL, `exifStripped` INTEGER NOT NULL, `photoUri` TEXT, `photoMetadataHash` TEXT, `mimeType` TEXT, `fileSizeBytes` INTEGER, `aiVisualObservation` TEXT, `aiLimitations` TEXT, `contentHash` TEXT NOT NULL, `observationDate` TEXT NOT NULL, `observationTimestampRome` TEXT NOT NULL, `syncedToCloud` INTEGER NOT NULL)")
            }
        }

        @Volatile
        private var INSTANCE: CivicDatabase? = null

        fun getInstance(context: Context): CivicDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CivicDatabase::class.java,
                    "xilon_civitas_canicatti_2026.db"
                ).addMigrations(MIGRATION_1_2).build().also {
                    INSTANCE = it
                }
            }
    }
}
