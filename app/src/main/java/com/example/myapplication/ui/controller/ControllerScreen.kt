package com.example.myapplication.ui.controller

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme // Assuming this theme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControllerScreen(
    viewModel: ControllerViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Controller (Placeholder)") })
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("This is a placeholder for the Controller Screen.", style = MaterialTheme.typography.bodyLarge)
            // TODO: Implement actual UI if the controller's purpose is defined
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ControllerScreenPreview() {
    CloudstreamTheme {
        ControllerScreen()
    }
}
