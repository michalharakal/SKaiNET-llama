package sk.ainet.vision.app.llama.llama

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.ExperimentalResourceApi
import skainet_llama_app.composeapp.generated.resources.Res
import sk.ainet.context.ExecutionContext
import sk.ainet.io.gguf.llama.loadLlamaRuntimeWeights
import sk.ainet.apps.kllama.Tokenizer
import sk.ainet.apps.kllama.TokenizerUtils
import sk.ainet.apps.kllama.LlamaRuntime
import kotlinx.io.Source
import sk.ainet.io.gguf.llama.LlamaWeightLoader

/**
 * Simple multiplatform-friendly ViewModel-like state holder.
 * It loads model + tokenizer from Compose resources and exposes a reactive state.
 */
class LlamaViewModel {

    sealed interface UiState {
        data object NoModel : UiState
        data object LoadingModel : UiState
        data object LoadingTokenizer : UiState
        data class Loaded(
            val modelBytes: ByteArray,
            val tokenizerBytes: ByteArray,
        ) : UiState
        data class Error(val message: String) : UiState
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var _state by mutableStateOf<UiState>(UiState.NoModel)
    val state: State<UiState> get() = object : State<UiState> {
        override val value: UiState get() = _state
    }

    // Generation UI state exposed separately
    private var _isGenerating by mutableStateOf(false)
    val isGenerating: State<Boolean> get() = object : State<Boolean> { override val value: Boolean get() = _isGenerating }

    private var _outputText by mutableStateOf("")
    val outputText: State<String> get() = object : State<String> { override val value: String get() = _outputText }

    // Runtime elements
    private var execCtx: ExecutionContext? = null
    private var tokenizer: Tokenizer? = null
    private var runtime: LlamaRuntime? = null

    /**
     * Load bundled resources. Paths are relative to the platform resource bundle.
     * For web target, resources should be present under `composeApp/src/webMain/resources`.
     */
    @OptIn(ExperimentalResourceApi::class)
    fun loadFromResources(
        modelPath: String = "files/model.gguf",
        tokenizerPath: String = "files/tokenizer.bin",
    ) {
        // If already loaded, do nothing
        if ((_state is UiState.LoadingModel) || (_state is UiState.LoadingTokenizer)) return
        _state = UiState.LoadingModel
        scope.launch {
            try {
                val model = Res.readBytes(modelPath)
                val tokenizerBytes = Res.readBytes(tokenizerPath)

                // Initialize execution context and runtime from bytes
                val ctx = defaultExecutionContext()

                val weights = loadLlamaRuntimeWeights(
                    ctx = ctx,
                    sourceProvider = { byteArraySource(model) },
                    format = LlamaWeightLoader.Format.KARPATHY_BIN,
                    allowQuantized = true // allow raw tensors; dequant handled at loader when configured
                )

                _state = UiState.LoadingTokenizer

                val tok = TokenizerUtils.buildTokenizer(
                    source = tokenizerSource(tokenizerBytes),
                    vocabSize = weights.metadata.vocabSize
                )

                execCtx = ctx
                tokenizer = tok
                runtime = LlamaRuntime(ctx, weights)

                _state = UiState.Loaded(model, tokenizerBytes)
            } catch (t: Throwable) {
                _state = UiState.Error(t.message ?: "Failed to load resources")
            }
        }
    }

    fun clear() {
        scope.cancel()
    }

    /**
     * Generate text using the loaded runtime. Appends output to [_outputText].
     */
    fun generate(prompt: String, steps: Int = 64, temperature: Float = 0.8f) {
        if (_state !is UiState.Loaded) return
        val rt = runtime ?: run {
            _state = UiState.Error("Runtime not initialized")
            return
        }
        val tok = tokenizer ?: run {
            _state = UiState.Error("Tokenizer not initialized")
            return
        }
        if (_isGenerating) return
        _isGenerating = true
        _outputText = ""
        scope.launch {
            try {
                // Encode prompt
                val promptTokens = tok.encode(prompt)
                // Ensure fresh generation state
                rt.reset()
                // Stream tokens
                rt.generate(promptTokens, steps = steps, temperature = temperature) { tokenId ->
                    _outputText += tok.decode(tokenId)
                }
            } catch (t: Throwable) {
                _state = UiState.Error(t.message ?: "Generation failed")
            } finally {
                _isGenerating = false
            }
        }
    }
}
