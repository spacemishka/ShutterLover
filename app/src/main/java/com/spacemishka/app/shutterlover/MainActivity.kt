 package com.spacemishka.app.shutterlover

import android.os.Bundle
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Observer
import androidx.room.Room
import com.spacemishka.app.shutterlover.data.ShutterDatabase
import com.spacemishka.app.shutterlover.ui.ShutterScreen
import com.spacemishka.app.shutterlover.ui.theme.ShutterLoverTheme

 class MainActivity : ComponentActivity() {
     private val serialViewModel: SerialViewModel by viewModels()
    lateinit var database: ShutterDatabase
        private set
     /*override fun onCreate() {
         //super.onCreate(savedInstanceState)
         super.onCreate()
         database = Room.databaseBuilder(
             applicationContext,
             ShutterDatabase::class.java, "shutter-database"
         ).build()
         enableEdgeToEdge()
         setContent {
             ShutterLoverTheme {
                 Scaffold( modifier = Modifier.fillMaxSize() ) { innerPadding ->
                     Greeting(
                         name = "Android",
                         modifier = Modifier.padding(innerPadding)
                     )
                 }
             }
         }

     }*/
     override fun onCreate(savedInstanceState: Bundle?) {
         super.onCreate(savedInstanceState)
         setContent {
             ShutterLoverTheme {
                 // Hier kannst du deine Composable-Funktionen aufrufen
                 ShutterScreen(serialViewModel)
             }
         }

         serialViewModel.serialData.observe(this, Observer { data ->
             // Hier kannst du die empfangenen Daten verarbeiten und anzeigen
             println("Empfangene Daten: $data")
         })

         serialViewModel.initializeSerialConnection()
     }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    ShutterLoverTheme {
        Greeting("Android")
    }
}