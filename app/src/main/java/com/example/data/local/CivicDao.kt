package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CivicDao {
    @Query("SELECT * FROM observations_2026 ORDER BY observationDate DESC")
    fun observeAllObservations(): Flow<List<ObservationEntity>>

    @Query("SELECT * FROM observations_2026 WHERE moduleId = :moduleId ORDER BY observationDate DESC")
    fun observeObservationsByModule(moduleId: Int): Flow<List<ObservationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertObservations(items: List<ObservationEntity>)

    @Query("SELECT * FROM source_registry_status ORDER BY sourceId ASC")
    fun observeSourceStatuses(): Flow<List<SourceStatusEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSourceStatus(status: SourceStatusEntity)

    @Query("SELECT * FROM ingestion_jobs ORDER BY startedAtIso DESC LIMIT 50")
    fun observeRecentJobs(): Flow<List<IngestionJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: IngestionJobEntity)

    @Query("SELECT * FROM satellite_products_2026 ORDER BY acquisitionDateIso DESC")
    fun observeSatelliteProducts(): Flow<List<SatelliteProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSatelliteProducts(products: List<SatelliteProductEntity>)

    @Query("SELECT * FROM gis_features_2026 ORDER BY layerType ASC, name ASC")
    fun observeGisFeatures(): Flow<List<GisFeatureEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGisFeatures(features: List<GisFeatureEntity>)

    @Query("SELECT * FROM local_citizen_reports_2026 ORDER BY observationTimestampRome DESC")
    fun observeLocalCitizenReports(): Flow<List<LocalCitizenReportEntity>>

    @Query("SELECT * FROM local_citizen_reports_2026 WHERE syncedToCloud = 0 ORDER BY observationTimestampRome ASC")
    suspend fun getUnsyncedLocalCitizenReports(): List<LocalCitizenReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalCitizenReport(report: LocalCitizenReportEntity)

    @Query("UPDATE local_citizen_reports_2026 SET syncedToCloud = 1 WHERE localId = :localId")
    suspend fun markLocalCitizenReportSynced(localId: String)
}
