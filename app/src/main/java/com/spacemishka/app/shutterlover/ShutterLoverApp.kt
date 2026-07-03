package com.spacemishka.app.shutterlover

import android.app.Application
import androidx.room.Room
import com.spacemishka.app.shutterlover.data.ShutterDatabase

class ShutterLoverApp : Application() {
    lateinit var database: ShutterDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        this.database = Room.databaseBuilder(
            applicationContext,
            ShutterDatabase::class.java, "shutter-database"
        )
        .fallbackToDestructiveMigration()
        .build()
    }
}