package sk.ainet.vision.app.llama.llama

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.ui.tooling.preview.Preview


@Composable
@Preview
fun App() {
    MaterialTheme {
        val viewModel = remember { LlamaViewModel() }
        val uiState = viewModel.state.value
        DisposableEffect(Unit) {
            onDispose { viewModel.clear() }
        }
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Model Loader", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                when (uiState) {
                    is LlamaViewModel.UiState.NoModel -> {
                        Text("No model loaded")
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadFromResources() }) {
                            Text("Load from resources")
                        }
                    }
                    is LlamaViewModel.UiState.LoadingModel -> {
                        Text("Loading model from resources...")
                    }
                    is LlamaViewModel.UiState.LoadingTokenizer -> {
                        Text("Loading tokenizer from resources...")
                    }
                    is LlamaViewModel.UiState.Loaded -> {
                        // Real text generation UI using ViewModel runtime
                        var prompt by remember { mutableStateOf("") }
                        val output by viewModel.outputText
                        val isGenerating by viewModel.isGenerating

                        Text(
                            "Loaded: model ${uiState.modelBytes.size} B, tokenizer ${uiState.tokenizerBytes.size} B",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            label = { Text("Enter your prompt") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            enabled = !isGenerating && prompt.isNotBlank(),
                            onClick = { viewModel.generate(prompt) }
                        ) {
                            Text(if (isGenerating) "Generating..." else "Generate")
                        }
                        Spacer(Modifier.height(16.dp))
                        if (output.isNotEmpty()) {
                            Text("Output:", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Text(output, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is LlamaViewModel.UiState.Error -> {
                        Text("Error: ${uiState.message}")
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadFromResources() }) {
                            Text("Retry")
                        }
                    }
                }
            }
        }
    }
}