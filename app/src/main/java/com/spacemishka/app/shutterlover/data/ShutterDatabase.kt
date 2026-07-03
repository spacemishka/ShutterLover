package com.spacemishka.app.shutterlover.data
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Camera::class, CameraObject::class, ShutterMeasurement::class], version = 2, exportSchema = false)
abstract class ShutterDatabase : RoomDatabase() {
    abstract fun shutterDao(): ShutterDao
}