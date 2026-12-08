package com.oneorigin.originagent.models

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * The single on-device GGUF runtime used by every downloadable model.
 *
 * llama.cpp is memory hungry, so only one model is resident at a time. Switching models
 * releases the previous one before loading the new one; all native access is serialized.
 *
 * All ffmpegkit-llama class references are isolated in [LlamaRuntimeImpl] so devices/ABIs
 * without the bundled native library do not crash at app startup.
 */
object LlamaRuntime {

    private val mutex = Mutex()
    private val releaseScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var nativeChecked: Boolean? = null

    /** True when the bundled arm64 llama.cpp libraries can actually be loaded here. */
    fun available(): Boolean {
        nativeChecked?.let { return it }
        val ok = runCatching { LlamaRuntimeImpl.systemInfo().isNotBlank() }.getOrElse { false }
        nativeChecked = ok
        return ok
    }

    fun systemInfo(): String = runCatching { LlamaRuntimeImpl.systemInfo() }
        .getOrDefault("Native runtime unavailable on this device")

    fun setThreads(count: Int) {
        runCatching { LlamaRuntimeImpl.setThreads(count) }
    }

    suspend fun generate(
        spec: DownloadableModelSpec,
        file: File,
        prompt: String,
        maxTokens: Int = 256
    ): String = mutex.withLock {
        LlamaRuntimeImpl.generate(spec, file, prompt, maxTokens)
    }

    fun release(modelId: String? = null) {
        releaseScope.launch {
            runCatching {
                mutex.withLock { LlamaRuntimeImpl.release(modelId) }
            }
        }
    }
}

private object LlamaRuntimeImpl {
    private data class Loaded(val modelId: String, val model: dev.ffmpegkit.llama.LlamaModel)

    private var loaded: Loaded? = null
    private var threads: Int = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

    fun systemInfo(): String = dev.ffmpegkit.llama.Llama.getSystemInfo()

    fun setThreads(count: Int) {
        threads = count.coerceIn(1, 8)
    }

    suspend fun generate(spec: DownloadableModelSpec, file: File, prompt: String, maxTokens: Int): String {
        val current = loaded
        val active = if (current != null && current.modelId == spec.modelId) {
            current.model
        } else {
            current?.let { runCatching { dev.ffmpegkit.llama.Llama.releaseModel(it.model) } }
            loaded = null
            val config = dev.ffmpegkit.llama.LlamaConfig(
                contextSize = spec.contextSize,
                threads = threads,
                gpuLayers = 0,
                temperature = 0.7f,
                topP = 0.9f,
                topK = 40,
                seed = -1
            )
            val model = dev.ffmpegkit.llama.Llama.loadModel(file.absolutePath, config)
            loaded = Loaded(spec.modelId, model)
            model
        }

        val systemPrompt = "You are OpenDuet. Answer in at most 35 words: one to three short " +
            "sentences, each thought its own paragraph, in first person. No headings, tables " +
            "or bold labels. Never claim to have read a source unless a tool returned it. " +
            "Say when unsure."
        val result = dev.ffmpegkit.llama.Llama.complete(active, prompt, systemPrompt, maxTokens)
        return result.text.trim().ifBlank { "The model returned an empty response." }
    }

    fun release(modelId: String? = null) {
        val current = loaded ?: return
        if (modelId != null && current.modelId != modelId) return
        runCatching { dev.ffmpegkit.llama.Llama.releaseModel(current.model) }
        loaded = null
    }
}
