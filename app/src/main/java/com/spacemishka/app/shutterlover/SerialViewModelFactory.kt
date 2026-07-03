package com.spacemishka.app.shutterlover

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.spacemishka.app.shutterlover.data.ShutterRepository

class SerialViewModelFactory(
    private val application: Application,
    private val repository: ShutterRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SerialViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SerialViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}