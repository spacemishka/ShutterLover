package com.spacemishka.app.shutterlover

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.spacemishka.app.shutterlover.data.ShutterRepository
import com.spacemishka.app.shutterlover.ui.ShutterScreen
import com.spacemishka.app.shutterlover.ui.theme.ShutterLoverTheme

class MainActivity : ComponentActivity() {
    private lateinit var serialViewModel: SerialViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val application = application as ShutterLoverApp
        val repository = ShutterRepository(application.database.shutterDao())
        val factory = SerialViewModelFactory(application, repository)
        serialViewModel = ViewModelProvider(this, factory).get(SerialViewModel::class.java)

        setContent {
            ShutterLoverTheme {
                ShutterScreen(serialViewModel)
            }
        }
    }
}