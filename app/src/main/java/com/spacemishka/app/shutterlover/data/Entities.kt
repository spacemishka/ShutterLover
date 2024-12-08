package com.example.shutterlover.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Camera(
    @PrimaryKey val id: Int,
    val manufacturer: String,
    val model: String
)

@Entity
data class CameraObject(
    @PrimaryKey val serialNumber: String,
    val cameraId: Int
)

@Entity
data class ShutterMeasurement(
    @PrimaryKey(autoGenerate = true) val id: Int,
    val cameraObjectId: String,
    val bottomLeftOpen: Int,
    val bottomLeftClose: Int,
    val centerOpen: Int,
    val centerClose: Int,
    val topRightOpen: Int,
    val topRightClose: Int,
    val timestamp: Long
)