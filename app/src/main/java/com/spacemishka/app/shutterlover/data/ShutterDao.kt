package com.spacemishka.app.shutterlover.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.shutterlover.data.Camera
import com.example.shutterlover.data.CameraObject
import com.example.shutterlover.data.ShutterMeasurement

@Dao
interface ShutterDao {
    @Insert
    suspend fun insertCamera(camera: Camera)

    @Insert
    suspend fun insertCameraObject(cameraObject: CameraObject)

    @Insert
    suspend fun insertShutterMeasurement(measurement: ShutterMeasurement)

    @Query("SELECT * FROM ShutterMeasurement WHERE cameraObjectId = :cameraObjectId")
    suspend fun getMeasurementsForCameraObject(cameraObjectId: String): List<ShutterMeasurement>
}