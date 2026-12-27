package com.jaylizapp.demonitalk_pro

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.google.gson.JsonObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

class VoskSpeechManager(
    private val context: Context,
    private val onReady: () -> Unit,
    private val onSpeechResults: (String) -> Unit,
    private val onErrorRestart: () -> Unit,
    private val isModeActive: () -> Boolean,
    private val onErrorStopWaiting: () -> Unit = {},
    private val onPartialSpeechResults: ((String) -> Boolean)? = null
) : RecognitionListener {

    companion object {
        private const val TAG = "VoskSpeechManager"
        private const val MODEL_NAME = "model-es"
        private const val SAMPLE_RATE = 16000.0f
        // Pause after a Vosk segment before submitting the full phrase.
        private const val RESULT_SETTLE_MS = 3000L
    }

    @Volatile
    private var voskModel: Model? = null
    private var speechService: SpeechService? = null
    private var activeRecognizer: Recognizer? = null
    private val gson = Gson()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val modelInitLock = Any()
    private val modelInitCallbacks = mutableListOf<(Boolean) -> Unit>()
    private val pendingResultSegments = mutableListOf<String>()
    private var resultCommitRunnable: Runnable? = null

    @Volatile
    private var isInitializing = false

    @Volatile
    private var isDestroyed = false

    @Volatile
    private var isWaitingForModel = false

    @Volatile
    private var hasExecutedPartialInCurrentSession = false

    @Volatile
    private var listenRequested = false

    @Volatile
    var isListening = false
        private set

    val isModelReady: Boolean
        get() = voskModel != null

    fun initModel(onComplete: ((Boolean) -> Unit)? = null) {
        var completeImmediately = false
        var immediateResult = false
        var shouldStartLoading = false

        synchronized(modelInitLock) {
            when {
                isDestroyed -> {
                    completeImmediately = true
                    immediateResult = false
                }
                voskModel != null -> {
                    completeImmediately = true
                    immediateResult = true
                }
                else -> {
                    onComplete?.let(modelInitCallbacks::add)
                    if (!isInitializing) {
                        isInitializing = true
                        shouldStartLoading = true
                    }
                }
            }
        }

        if (completeImmediately) {
            onComplete?.invoke(immediateResult)
            return
        }
        if (!shouldStartLoading) return

        Log.i(TAG, "Comprobando modelo Vosk '$MODEL_NAME' en almacenamiento local...")
        try {
            val modelDir = File(context.filesDir, MODEL_NAME)
            if (modelDir.exists() && modelDir.isDirectory && modelDir.listFiles()?.isNotEmpty() == true) {
                val model = Model(modelDir.absolutePath)
                completeModelInitialization(model)
                return
            }

            Log.w(TAG, "Modelo Vosk offline no encontrado. Puedes descargarlo desde Ajustes.")
            completeModelInitialization(null)
        } catch (exception: Exception) {
            Log.e(TAG, "Error inicializando modelo Vosk offline: ${exception.message}", exception)
            completeModelInitialization(null)
        }
    }

    fun downloadModelManual(onComplete: ((Boolean) -> Unit)? = null) {
        mainHandler.post {
            try {
                android.widget.Toast.makeText(context, "📥 Descargando modelo de voz offline (39 MB)...", android.widget.Toast.LENGTH_LONG).show()
            } catch (_: Exception) {}
        }

        Thread {
            try {
                Log.i(TAG, "Iniciando descarga manual del modelo Vosk offline...")
                val url = URL("https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip")
                val connection = url.openConnection() as HttpURLConnection
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android)")
                connection.instanceFollowRedirects = true
                connection.connectTimeout = 15000
                connection.readTimeout = 40000
                connection.connect()

                if (connection.responseCode == 200) {
                    val zipFile = File(context.cacheDir, "vosk_model.zip")
                    connection.inputStream.use { input ->
                        zipFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }

                    Log.i(TAG, "Descarga completada. Descomprimiendo modelo...")
                    val outputDir = context.filesDir
                    unzip(zipFile, outputDir)

                    val extractedDir = File(outputDir, "vosk-model-small-es-0.42")
                    val targetDir = File(outputDir, MODEL_NAME)
                    if (extractedDir.exists()) {
                        if (targetDir.exists()) targetDir.deleteRecursively()
                        extractedDir.renameTo(targetDir)
                    }

                    zipFile.delete()
                    Log.i(TAG, "¡Modelo Vosk descargado y preparado con éxito!")

                    mainHandler.post {
                        try {
                            android.widget.Toast.makeText(context, "✅ ¡Modelo de voz descargado y listo!", android.widget.Toast.LENGTH_SHORT).show()
                        } catch (_: Exception) {}
                    }

                    onComplete?.invoke(true)
                    return@Thread
                }
                onComplete?.invoke(false)
            } catch (e: Exception) {
                Log.e(TAG, "Error descargando modelo Vosk: ${e.message}", e)
                mainHandler.post {
                    try {
                        android.widget.Toast.makeText(context, "❌ Error descargando modelo de voz offline", android.widget.Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {}
                }
                onComplete?.invoke(false)
            }
        }.start()
    }

    private fun unzip(zipFile: File, targetDirectory: File) {
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            var zipEntry = zis.nextEntry
            while (zipEntry != null) {
                val newFile = File(targetDirectory, zipEntry.name)
                if (zipEntry.isDirectory) {
                    newFile.mkdirs()
                } else {
                    newFile.parentFile?.mkdirs()
                    newFile.outputStream().use { fos ->
                        zis.copyTo(fos)
                    }
                }
                zipEntry = zis.nextEntry
            }
            zis.closeEntry()
        }
    }

    private fun completeModelInitialization(model: Model?) {
        val (success, callbacks) = synchronized(modelInitLock) {
            val loaded = model != null && !isDestroyed
            if (loaded) voskModel = model
            isInitializing = false
            val waitingCallbacks = modelInitCallbacks.toList()
            modelInitCallbacks.clear()
            loaded to waitingCallbacks
        }

        if (!success) {
            try { model?.close() } catch (_: Exception) {}
        } else {
            Log.i(TAG, "¡Modelo Vosk '$MODEL_NAME' cargado con éxito!")
        }

        mainHandler.post {
            callbacks.forEach { callback ->
                try {
                    callback(success)
                } catch (exception: Exception) {
                    Log.e(TAG, "Error al notificar la carga del modelo Vosk", exception)
                }
            }
        }
    }

    fun startListening() {
        if (isDestroyed || isListening) return
        listenRequested = true

        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "No hay permiso RECORD_AUDIO concedido para Vosk.")
            isListening = false
            listenRequested = false
            onErrorStopWaiting()
            return
        }

        // Reuse a constructor preload; its callback must not be lost or duplicated.
        if (isWaitingForModel) return

        if (voskModel == null) {
            isWaitingForModel = true
            initModel { success ->
                isWaitingForModel = false
                if (!listenRequested || isDestroyed) return@initModel
                if (success) {
                    startListeningInternal()
                } else if (isModeActive()) {
                    onErrorRestart()
                } else {
                    listenRequested = false
                    onErrorStopWaiting()
                }
            }
        } else {
            startListeningInternal()
        }
    }

    private fun startListeningInternal() {
        if (!listenRequested || isDestroyed) return
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "Sin permiso RECORD_AUDIO al iniciar Vosk.")
            isListening = false
            listenRequested = false
            onErrorStopWaiting()
            return
        }

        val model = voskModel
        if (model == null) {
            isListening = false
            if (isModeActive()) onErrorRestart() else onErrorStopWaiting()
            return
        }

        try {
            stopSpeechService()

            val recognizer = Recognizer(model, SAMPLE_RATE)
            activeRecognizer = recognizer
            speechService = SpeechService(recognizer, SAMPLE_RATE)
            hasExecutedPartialInCurrentSession = false

            isListening = true
            speechService?.startListening(this)
            onReady()
            Log.d(TAG, "Vosk Speech Service inició la escucha offline")
        } catch (e: Throwable) {
            Log.e(TAG, "Error al iniciar Vosk SpeechService: ${e.message}", e)
            isListening = false
            stopSpeechService()
            if (isModeActive()) {
                mainHandler.postDelayed({
                    if (isModeActive()) onErrorRestart()
                }, 1000)
            } else {
                listenRequested = false
                onErrorStopWaiting()
            }
        }
    }

    override fun onPartialResult(hypothesis: String?) {
        if (!isListening || hasExecutedPartialInCurrentSession || hypothesis.isNullOrEmpty()) return
        val text = parseJsonText(hypothesis, "partial")
        if (text.isNotEmpty()) {
            // CLAVE: Si ya teníamos un trozo guardado y el usuario sigue hablando,
            // reiniciamos el temporizador para que NO corte a mitad de la frase.
            if (pendingResultSegments.isNotEmpty()) {
                scheduleResultCommit()
            }

            if (onPartialSpeechResults?.invoke(text) == true) {
                hasExecutedPartialInCurrentSession = true
                isListening = false
                stopListening()
            }
        }
    }

    override fun onResult(hypothesis: String?) {
        if (!isListening) return
        if (hasExecutedPartialInCurrentSession) {
            hasExecutedPartialInCurrentSession = false
            return
        }
        // Mantiene el micro abierto para acumular el siguiente tramo de voz
        if (!hypothesis.isNullOrEmpty()) {
            val text = parseJsonText(hypothesis, "text")
            if (text.isNotEmpty()) {
                Log.i(TAG, "Vosk segmento acumulado: '$text'")
                pendingResultSegments.add(text)
                scheduleResultCommit()
                return
            }
        }
        Log.d(TAG, "Segmento Vosk vacio; se mantiene el microfono abierto")
    }

    override fun onFinalResult(hypothesis: String?) {
        if (!isListening) return
        if (hasExecutedPartialInCurrentSession) {
            hasExecutedPartialInCurrentSession = false
            return
        }
        if (!hypothesis.isNullOrEmpty()) {
            val text = parseJsonText(hypothesis, "text")
            if (text.isNotEmpty()) {
                Log.i(TAG, "Resultado final Vosk: '$text'")
                pendingResultSegments.add(text)
            }
        }
        commitPendingResults()
    }

    override fun onError(exception: Exception?) {
        if (!isListening) return
        Log.e(TAG, "Error Vosk Speech: ${exception?.message}", exception)
        if (pendingResultSegments.isNotEmpty()) commitPendingResults() else handleNoSpeechResult()
    }

    override fun onTimeout() {
        if (!isListening) return
        Log.d(TAG, "Vosk Speech timeout")
        if (pendingResultSegments.isNotEmpty()) commitPendingResults() else handleNoSpeechResult()
    }

    private fun scheduleResultCommit() {
        resultCommitRunnable?.let(mainHandler::removeCallbacks)
        val runnable = Runnable { commitPendingResults() }
        resultCommitRunnable = runnable
        mainHandler.postDelayed(runnable, RESULT_SETTLE_MS)
    }

    private fun commitPendingResults() {
        if (!isListening) return
        resultCommitRunnable?.let(mainHandler::removeCallbacks)
        resultCommitRunnable = null

        val text = pendingResultSegments.joinToString(" ").trim()
        pendingResultSegments.clear()
        isListening = false
        stopSpeechService()

        if (text.isNotEmpty()) {
            Log.i(TAG, "Transcripcion Vosk consolidada: '$text'")
            onSpeechResults(text)
        } else {
            handleNoSpeechResult()
        }
    }

    private fun handleNoSpeechResult() {
        resultCommitRunnable?.let(mainHandler::removeCallbacks)
        resultCommitRunnable = null
        pendingResultSegments.clear()
        isListening = false
        if (isModeActive()) {
            onErrorRestart()
        } else {
            listenRequested = false
            onErrorStopWaiting()
        }
    }

    fun stopListening() {
        listenRequested = false
        stopSpeechService()
    }

    private fun stopSpeechService() {
        isListening = false
        resultCommitRunnable?.let(mainHandler::removeCallbacks)
        resultCommitRunnable = null
        pendingResultSegments.clear()
        try {
            speechService?.stop()
            speechService?.shutdown()
        } catch (_: Exception) {
        }
        speechService = null
        try {
            activeRecognizer?.close()
        } catch (_: Exception) {
        }
        activeRecognizer = null
    }

    private fun parseJsonText(json: String?, key: String): String {
        if (json.isNullOrEmpty()) return ""
        return try {
            val jsonObj = gson.fromJson(json, JsonObject::class.java)
            jsonObj?.get(key)?.asString?.trim() ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun destroy() {
        isDestroyed = true
        stopListening()
        val model = synchronized(modelInitLock) {
            isWaitingForModel = false
            isInitializing = false
            modelInitCallbacks.clear()
            voskModel.also { voskModel = null }
        }
        try {
            model?.close()
        } catch (_: Exception) {
        }
    }
}