package com.spacemishka.app.shutterlover.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity
data class Camera(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val manufacturer: String,
    val model: String
)

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = Camera::class,
            parentColumns = ["id"],
            childColumns = ["cameraId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cameraId")]
)
data class CameraObject(
    @PrimaryKey val serialNumber: String,
    val cameraId: Int
)

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = CameraObject::class,
            parentColumns = ["serialNumber"],
            childColumns = ["cameraObjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cameraObjectId")]
)
data class ShutterMeasurement(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cameraObjectId: String,
    val bottomLeftOpen: Int,
    val bottomLeftClose: Int,
    val centerOpen: Int,
    val centerClose: Int,
    val topRightOpen: Int,
    val topRightClose: Int,
    val timestamp: Long
)