package com.example.myapplication.ui.controller

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import androidx.compose.ui.res.stringResource
import com.lagradost.cloudstream3.R


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControllerScreen(
    viewModel: ControllerViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.controller_title_placeholder)) })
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
            // TODO: The purpose of this controller and its associated screen is currently undefined.
            // Clarification is needed before any UI can be implemented.
            // If this feature is not planned or deemed unnecessary, consider removing
            // ControllerViewModel.kt, ControllerScreen.kt, and ControllerEntryPointActivity.kt.
            Log.i("ControllerScreen", "Displaying placeholder UI. Actual implementation pending controller's purpose definition.")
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
