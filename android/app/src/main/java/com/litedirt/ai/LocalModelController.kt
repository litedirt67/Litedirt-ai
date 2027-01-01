package com.litedirt.ai

import android.content.Context
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class LocalModelController(context: Context) {
    interface Completion {
        fun onComplete(error: String?)
    }

    interface TokenListener {
        fun onToken(token: String)
        fun onComplete(error: String?)
    }

    private val engine: InferenceEngine =
        AiChat.getInferenceEngine(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun loadModel(path: String, callback: Completion) {
        scope.launch {
            val error = try {
                engine.loadModel(path)
                engine.setSystemPrompt(
                    "You are Dolphin Phi, a concise on-device assistant. Be clear about uncertainty."
                )
                null
            } catch (exception: Exception) {
                exception.message ?: "Could not load the model."
            }
            callback.onComplete(error)
        }
    }

    fun sendPrompt(prompt: String, listener: TokenListener) {
        scope.launch {
            var error: String? = null
            try {
                engine.sendUserPrompt(prompt, predictLength = 256).collect { token ->
                    listener.onToken(token)
                }
            } catch (exception: Exception) {
                error = exception.message ?: "Model inference failed."
            }
            listener.onComplete(error)
        }
    }

    fun close() {
        scope.cancel()
        engine.destroy()
    }
}
