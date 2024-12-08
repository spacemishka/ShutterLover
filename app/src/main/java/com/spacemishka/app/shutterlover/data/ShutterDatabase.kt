package com.spacemishka.app.shutterlover.data
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.shutterlover.data.Camera
import com.example.shutterlover.data.CameraObject
import com.example.shutterlover.data.ShutterMeasurement

@Database(entities = [Camera::class, CameraObject::class, ShutterMeasurement::class], version = 1)
abstract class ShutterDatabase : RoomDatabase() {
    abstract fun shutterDao(): ShutterDao
}