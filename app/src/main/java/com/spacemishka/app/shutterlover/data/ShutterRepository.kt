package com.spacemishka.app.shutterlover.data

import kotlinx.coroutines.flow.Flow

class ShutterRepository(private val shutterDao: ShutterDao) {
    val allCameras: Flow<List<Camera>> = shutterDao.getAllCamerasFlow()
    val camerasWithMeasurements: Flow<List<Camera>> = shutterDao.getCamerasWithMeasurementsFlow()

    fun getCameraObjects(cameraId: Int): Flow<List<CameraObject>> {
        return shutterDao.getCameraObjectsForCameraFlow(cameraId)
    }

    fun getMeasurements(cameraObjectId: String): Flow<List<ShutterMeasurement>> {
        return shutterDao.getMeasurementsForCameraObjectFlow(cameraObjectId)
    }

    suspend fun insertCamera(camera: Camera): Long {
        return shutterDao.insertCamera(camera)
    }

    suspend fun insertCameraObject(cameraObject: CameraObject) {
        shutterDao.insertCameraObject(cameraObject)
    }

    suspend fun insertShutterMeasurement(measurement: ShutterMeasurement) {
        shutterDao.insertShutterMeasurement(measurement)
    }

    suspend fun deleteCamera(cameraId: Int) {
        shutterDao.deleteCamera(cameraId)
    }

    suspend fun deleteCameraObject(serialNumber: String) {
        shutterDao.deleteCameraObject(serialNumber)
    }

    suspend fun deleteShutterMeasurement(measurementId: Int) {
        shutterDao.deleteShutterMeasurement(measurementId)
    }

    suspend fun clearMeasurementsForCameraObject(cameraObjectId: String) {
        shutterDao.clearMeasurementsForCameraObject(cameraObjectId)
    }
}