package com.spacemishka.app.shutterlover.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spacemishka.app.shutterlover.SerialViewModel

@Composable
fun ShutterScreen(viewModel: SerialViewModel = viewModel()) {
    val serialData by viewModel.serialData.observeAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Shutter Lover",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        serialData?.let { data ->
            Text(
                text = "Empfangene Daten:",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = data,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        } ?: run {
            Text(
                text = "Keine Daten empfangen",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        Button(
            onClick = { viewModel.initializeSerialConnection() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Serielle Verbindung starten")
        }
    }
}