package sk.ainet.vision.app.llama.llama

import kotlinx.io.Buffer
import kotlinx.io.Source
import sk.ainet.context.ExecutionContext
import sk.ainet.context.DefaultDataExecutionContext

/**
 * Provide a default CPU-backed ExecutionContext for running the model on all targets.
 */
internal fun defaultExecutionContext(): ExecutionContext = DefaultDataExecutionContext()

/**
 * Create a Source for GGUF loader from a ByteArray.
 */
internal fun byteArraySource(bytes: ByteArray): Source {
    // Use Buffer as a multiplatform Source for in-memory bytes
    val buffer = Buffer()
    buffer.write(bytes)
    return buffer
}

/**
 * Separate factory for tokenizer binary source (same as byteArraySource for now).
 */
internal fun tokenizerSource(bytes: ByteArray): Source = byteArraySource(bytes)
