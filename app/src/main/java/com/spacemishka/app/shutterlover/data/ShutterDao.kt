package com.spacemishka.app.shutterlover.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.OnConflictStrategy
import kotlinx.coroutines.flow.Flow

@Dao
interface ShutterDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCamera(camera: Camera): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCameraObject(cameraObject: CameraObject)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShutterMeasurement(measurement: ShutterMeasurement)

    @Query("SELECT * FROM Camera")
    fun getAllCamerasFlow(): Flow<List<Camera>>

    @Query("SELECT * FROM CameraObject WHERE cameraId = :cameraId")
    fun getCameraObjectsForCameraFlow(cameraId: Int): Flow<List<CameraObject>>

    @Query("SELECT * FROM ShutterMeasurement WHERE cameraObjectId = :cameraObjectId ORDER BY timestamp DESC")
    fun getMeasurementsForCameraObjectFlow(cameraObjectId: String): Flow<List<ShutterMeasurement>>

    @Query("SELECT DISTINCT c.* FROM Camera c JOIN CameraObject co ON c.id = co.cameraId JOIN ShutterMeasurement sm ON co.serialNumber = sm.cameraObjectId")
    fun getCamerasWithMeasurementsFlow(): Flow<List<Camera>>

    @Query("DELETE FROM Camera WHERE id = :cameraId")
    suspend fun deleteCamera(cameraId: Int)

    @Query("DELETE FROM CameraObject WHERE serialNumber = :serialNumber")
    suspend fun deleteCameraObject(serialNumber: String)

    @Query("DELETE FROM ShutterMeasurement WHERE id = :measurementId")
    suspend fun deleteShutterMeasurement(measurementId: Int)

    @Query("DELETE FROM ShutterMeasurement WHERE cameraObjectId = :cameraObjectId")
    suspend fun clearMeasurementsForCameraObject(cameraObjectId: String)
}