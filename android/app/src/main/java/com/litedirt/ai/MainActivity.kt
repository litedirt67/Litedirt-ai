package com.litedirt.ai

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val downloadExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val modelFile: File by lazy {
        File(File(filesDir, "models"), MODEL_FILE_NAME)
    }

    private lateinit var statusText: TextView
    private lateinit var downloadButton: Button
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button
    private lateinit var transcript: LinearLayout
    private lateinit var transcriptScroll: ScrollView
    private lateinit var welcomeMessage: TextView
    private var modelController: LocalModelController? = null
    private var modelReady = false
    private var assistantReply = StringBuilder()
    private var assistantBubble: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        if (modelFile.isFile && modelFile.length() >= MIN_MODEL_BYTES) {
            loadModel()
        } else {
            modelFile.delete()
            statusText.text = "Download the model once; then chat works offline."
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setBackgroundColor(Color.rgb(247, 248, 245))
        }

        root.addView(text("Litedirt AI Phi", 25, INK, true), matchWrap())
        val subtitle = text("Private on-device chat · no API key", 13, MUTED, false)
        root.addView(subtitle, matchWrap().apply {
            topMargin = dp(4)
            bottomMargin = dp(12)
        })

        val modelCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = background(Color.WHITE, 12, 1, Color.rgb(232, 235, 231))
        }
        modelCard.addView(text("Dolphin Phi 2.7B · Q4", 14, INK, true), matchWrap())
        modelCard.addView(text("About 1.6 GB download. Stored privately on this phone.", 12, MUTED, false), matchWrap())
        downloadButton = button("Download model (~1.6 GB)")
        modelCard.addView(downloadButton, buttonParams())
        statusText = text("Model has not been downloaded yet.", 12, MUTED, false)
        modelCard.addView(statusText, matchWrap().apply { topMargin = dp(7) })
        root.addView(modelCard, matchWrap())
        downloadButton.setOnClickListener { downloadModel() }

        transcriptScroll = ScrollView(this).apply { isFillViewport = true }
        transcript = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(14), dp(4), dp(14))
        }
        welcomeMessage = text(
            "The model runs on your phone after its first download. No VPS or paid AI API is used.",
            14,
            MUTED,
            false
        ).apply { gravity = Gravity.CENTER }
        transcript.addView(
            welcomeMessage,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        )
        transcriptScroll.addView(transcript)
        root.addView(
            transcriptScroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { topMargin = dp(12) }
        )

        val composer = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        messageInput = EditText(this).apply {
            textSize = 15f
            minLines = 1
            maxLines = 4
            hint = "Message Dolphin Phi…"
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEND
        }
        composer.addView(
            messageInput,
            LinearLayout.LayoutParams(0, dp(52), 1f).apply { rightMargin = dp(8) }
        )
        sendButton = button("Send").apply { isEnabled = false }
        composer.addView(sendButton, buttonParams())
        sendButton.setOnClickListener { sendMessage() }
        messageInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }
        root.addView(composer, matchWrap().apply { topMargin = dp(8) })
        root.addView(
            text("A first download needs internet and about 2 GB of free storage.", 10, MUTED, false)
                .apply { gravity = Gravity.CENTER },
            matchWrap().apply { topMargin = dp(7) }
        )
        setContentView(root)
    }

    private fun downloadModel() {
        if (downloadButton.isEnabled.not()) return
        val availableBytes = StatFs(filesDir.path).availableBytes
        if (availableBytes < MIN_FREE_SPACE_BYTES) {
            statusText.text = "Free at least 2 GB of phone storage, then retry."
            return
        }

        downloadButton.isEnabled = false
        statusText.text = "Starting model download… Keep the app open."
        downloadExecutor.execute {
            val temporaryFile = File(modelFile.parentFile, "$MODEL_FILE_NAME.part")
            var connection: HttpURLConnection? = null
            try {
                modelFile.parentFile?.mkdirs()
                temporaryFile.delete()
                connection = URL(MODEL_URL).openConnection() as HttpURLConnection
                connection.connectTimeout = 30_000
                connection.readTimeout = 120_000
                connection.instanceFollowRedirects = true
                connection.setRequestProperty("User-Agent", "LitedirtAI-Android")

                val response = connection.responseCode
                if (response !in 200..299) {
                    throw IllegalStateException("Model download failed (HTTP $response).")
                }
                val totalBytes = connection.contentLengthLong
                if (totalBytes > 0 && StatFs(filesDir.path).availableBytes < totalBytes + TEMP_SPACE_BYTES) {
                    throw IllegalStateException("Free more phone storage and retry the model download.")
                }

                connection.inputStream.use { input ->
                    FileOutputStream(temporaryFile).use { output ->
                        val buffer = ByteArray(256 * 1024)
                        var downloaded = 0L
                        var lastReported = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            downloaded += count
                            if (downloaded - lastReported >= PROGRESS_INTERVAL_BYTES) {
                                lastReported = downloaded
                                reportDownloadProgress(downloaded, totalBytes)
                            }
                        }
                    }
                }

                if (temporaryFile.length() < MIN_MODEL_BYTES || !hasGgufHeader(temporaryFile)) {
                    throw IllegalStateException("Downloaded file was not a valid GGUF model.")
                }
                if (modelFile.exists()) modelFile.delete()
                if (!temporaryFile.renameTo(modelFile)) {
                    throw IllegalStateException("Could not save the model to app storage.")
                }
                mainHandler.post {
                    statusText.text = "Model downloaded. Loading it into memory…"
                    loadModel()
                }
            } catch (exception: Exception) {
                temporaryFile.delete()
                mainHandler.post {
                    statusText.text = exception.message ?: "Model download failed. Check your connection."
                    downloadButton.isEnabled = true
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun reportDownloadProgress(downloaded: Long, total: Long) {
        val downloadedMb = downloaded / BYTES_PER_MEGABYTE
        val status = if (total > 0) {
            val percent = (downloaded * 100 / total).toInt()
            "Downloading model: $percent% ($downloadedMb MB)"
        } else {
            "Downloading model: $downloadedMb MB"
        }
        mainHandler.post { statusText.text = status }
    }

    private fun hasGgufHeader(file: File): Boolean {
        return FileInputStream(file).use { input ->
            val header = ByteArray(4)
            input.read(header) == 4 && String(header, Charsets.US_ASCII) == "GGUF"
        }
    }

    private fun loadModel() {
        downloadButton.isEnabled = false
        downloadButton.text = "Loading model…"
        statusText.text = "Loading Dolphin Phi. This can take a little while."
        val controller = modelController ?: LocalModelController(applicationContext).also {
            modelController = it
        }
        controller.loadModel(modelFile.absolutePath, object : LocalModelController.Completion {
            override fun onComplete(error: String?) {
                if (error == null) {
                    modelReady = true
                    downloadButton.text = "Model ready"
                    statusText.text = "On-device model ready. Chat works offline."
                    sendButton.isEnabled = true
                } else {
                    modelReady = false
                    downloadButton.text = "Retry loading model"
                    downloadButton.isEnabled = true
                    statusText.text = error
                }
            }
        })
    }

    private fun sendMessage() {
        val prompt = messageInput.text.toString().trim()
        val controller = modelController
        if (!modelReady || controller == null || prompt.isEmpty()) return

        messageInput.setText("")
        addBubble("You", prompt, true)
        assistantReply = StringBuilder()
        assistantBubble = addBubble("Dolphin Phi", "", false)
        sendButton.isEnabled = false
        statusText.text = "Generating on this phone…"

        controller.sendPrompt(prompt, object : LocalModelController.TokenListener {
            override fun onToken(token: String) {
                mainHandler.post {
                    assistantReply.append(token)
                    assistantBubble?.text = "Dolphin Phi\n$assistantReply"
                    transcriptScroll.post { transcriptScroll.fullScroll(View.FOCUS_DOWN) }
                }
            }

            override fun onComplete(error: String?) {
                mainHandler.post {
                    if (error != null) {
                        assistantBubble?.text = "Model error\n$error"
                    }
                    statusText.text = if (error == null) {
                        "On-device model ready."
                    } else {
                        "Model inference failed."
                    }
                    sendButton.isEnabled = true
                }
            }
        })
    }

    private fun addBubble(label: String, content: String, isUser: Boolean): TextView {
        if (welcomeMessage.parent === transcript) transcript.removeView(welcomeMessage)
        val wrapper = LinearLayout(this).apply {
            gravity = if (isUser) Gravity.END else Gravity.START
        }
        val bubble = text("$label\n$content", 14, INK, false).apply {
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = background(
                if (isUser) Color.rgb(234, 242, 235) else Color.WHITE,
                11,
                1,
                Color.rgb(232, 235, 231)
            )
        }
        wrapper.addView(
            bubble,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        transcript.addView(wrapper, matchWrap().apply { bottomMargin = dp(9) })
        transcriptScroll.post { transcriptScroll.fullScroll(View.FOCUS_DOWN) }
        return bubble
    }

    private fun text(value: String, sizeSp: Int, color: Int, bold: Boolean): TextView {
        return TextView(this).apply {
            text = value
            textSize = sizeSp.toFloat()
            setTextColor(color)
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    private fun button(label: String): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            isAllCaps = false
            textSize = 13f
            background = background(GREEN, 9, 0, GREEN)
        }
    }

    private fun background(color: Int, radiusDp: Int, strokeWidthDp: Int, strokeColor: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeWidthDp > 0) setStroke(dp(strokeWidthDp), strokeColor)
        }
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun buttonParams() = matchWrap().apply {
        height = dp(46)
        topMargin = dp(7)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onDestroy() {
        modelController?.close()
        downloadExecutor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val MODEL_URL =
            "https://huggingface.co/mradermacher/dolphin-2.7-phi-2-GGUF/resolve/main/dolphin-2.7-phi-2.Q4_K_M.gguf?download=true"
        private const val MODEL_FILE_NAME = "dolphin-2.7-phi-2.Q4_K_M.gguf"
        private const val MIN_MODEL_BYTES = 1_000_000_000L
        private const val MIN_FREE_SPACE_BYTES = 2_000_000_000L
        private const val TEMP_SPACE_BYTES = 100_000_000L
        private const val BYTES_PER_MEGABYTE = 1024 * 1024
        private const val PROGRESS_INTERVAL_BYTES = 2 * 1024 * 1024L
        private const val INK = 0xFF19211D.toInt()
        private const val GREEN = 0xFF235D46.toInt()
        private const val MUTED = 0xFF707C73.toInt()
    }
}
