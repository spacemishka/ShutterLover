package com.spacemishka.app.shutterlover.data

import com.example.shutterlover.data.Camera
import com.example.shutterlover.data.CameraObject
import com.example.shutterlover.data.ShutterMeasurement

class ShutterRepository(private val shutterDao: ShutterDao) {
    suspend fun insertCamera(camera: Camera) {
        shutterDao.insertCamera(camera)
    }

    suspend fun insertCameraObject(cameraObject: CameraObject) {
        shutterDao.insertCameraObject(cameraObject)
    }

    suspend fun insertShutterMeasurement(measurement: ShutterMeasurement) {
        shutterDao.insertShutterMeasurement(measurement)
    }

    suspend fun getMeasurementsForCameraObject(cameraObjectId: String): List<ShutterMeasurement> {
        return shutterDao.getMeasurementsForCameraObject(cameraObjectId)
    }
}