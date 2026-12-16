package com.awbp.bookwave.screens.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.core.designsystem.component.BookWaveBottomSheet
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme

@Composable
fun SampleRoute(
    viewModel: SampleViewModel = hiltViewModel(),
) {
    val value by viewModel.uiState.collectAsStateWithLifecycle()

    SampleScreen(
        value = value,
        inc = { viewModel.onAction(SampleUiAction.Increment) },
        dec = { viewModel.onAction(SampleUiAction.Decrement) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SampleScreen(
    value: Int,
    inc: () -> Unit,
    dec: () -> Unit
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Sample Screen"
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxWidth()
        ) {
            Text(
                modifier = Modifier
                    .fillMaxWidth(),
                textAlign = TextAlign.Center,
                text = value.toString()
            )
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
            ) {
                Button(
                    onClick = inc
                ) {
                    Text(
                        text = "inc"
                    )
                }
                Button(
                    onClick = dec
                ) {
                    Text(
                        text = "dec"
                    )
                }
            }
            Button(
                onClick = { showSheet = true },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Open sheet")
            }
            BookWaveBottomSheet(
                visible = showSheet,
                onDismissRequest = { showSheet = false },
            ) {
                Text(
                    text = "Hello, World!"
                )
            }
        }
    }
}

@Preview
@Composable
private fun SamplePreview() = PreviewTheme {
    SampleScreen(
        0,
        {},
        {}
    )
}

@Preview
@Composable
private fun SamplePreviewNight() = PreviewTheme(
    darkTheme = true
) {
    SampleScreen(
        0,
        {},
        {}
    )
}
