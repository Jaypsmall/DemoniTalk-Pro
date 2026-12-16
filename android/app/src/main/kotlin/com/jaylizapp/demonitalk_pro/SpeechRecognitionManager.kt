package com.jaylizapp.demonitalk_pro

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat

class SpeechRecognitionManager(
    private val context: Context,
    private val onReady: () -> Unit,
    private val onSpeechResults: (String) -> Unit,
    private val onErrorRestart: () -> Unit,
    private val onErrorStopWaiting: () -> Unit,
    private val isModeActive: () -> Boolean,
    private val onPartialSpeechResults: ((String) -> Boolean)? = null
) {

    companion object {
        private val GOOGLE_RECOGNIZER_PACKAGES = setOf(
            "com.google.android.googlequicksearchbox",
            "com.google.android.tts"
        )
        private const val VOICE_RECOGNITION_SERVICE_SETTING = "voice_recognition_service"
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val originalStreamVolumes = mutableMapOf<Int, Int>()
    private var audioMutedByRecognizer = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingAudioRestoreRunnable: Runnable? = null
    private var pendingRestartRunnable: Runnable? = null
    private val streamsToMute = intArrayOf(
        AudioManager.STREAM_SYSTEM,
        AudioManager.STREAM_NOTIFICATION,
        AudioManager.STREAM_ALARM,
        AudioManager.STREAM_DTMF,
        AudioManager.STREAM_ACCESSIBILITY
    )

    var isListening = false
        private set

    fun muteAudio(mute: Boolean) {
        if (!mute) {
            restoreRecognitionAudio(force = false)
            return
        }

        pendingAudioRestoreRunnable?.let(mainHandler::removeCallbacks)
        pendingAudioRestoreRunnable = null

        try {
            if (!audioMutedByRecognizer) {
                for (stream in streamsToMute) {
                    try {
                        if (!originalStreamVolumes.containsKey(stream)) {
                            originalStreamVolumes[stream] = audioManager.getStreamVolume(stream)
                        }
                        audioManager.setStreamVolume(stream, 0, 0)
                    } catch (_: Exception) {}
                }
                audioMutedByRecognizer = true
            }
        } catch (e: Exception) {
            Log.d("SpeechRecManager", "Error silenciando pitido de reconocimiento: ${e.message}")
        }
    }

    private fun restoreRecognitionAudio(force: Boolean) {
        if (!force && isModeActive()) return

        val volumesToRestore = originalStreamVolumes.toMap()
        originalStreamVolumes.clear()
        audioMutedByRecognizer = false

        volumesToRestore.forEach { (stream, volume) ->
            try {
                // Restore only the levels we changed; preserve any pre-existing mute.
                audioManager.setStreamVolume(stream, volume, 0)
            } catch (e: Exception) {
                Log.d("SpeechRecManager", "Error restaurando volumen del stream $stream: ${e.message}")
            }
        }
    }

    private fun scheduleRecognitionAudioRestore(delayMs: Long = 900L) {
        pendingAudioRestoreRunnable?.let(mainHandler::removeCallbacks)
        val restore = Runnable {
            pendingAudioRestoreRunnable = null
            restoreRecognitionAudio(force = true)
        }
        pendingAudioRestoreRunnable = restore
        mainHandler.postDelayed(restore, delayMs)
    }

    private fun safeRestart(delayMs: Long = 400L) {
        val r = pendingRestartRunnable
        if (r != null) {
            mainHandler.removeCallbacks(r)
        }
        val runnable = Runnable {
            pendingRestartRunnable = null
            if (isModeActive()) {
                onErrorRestart()
            } else {
                onErrorStopWaiting()
            }
        }
        pendingRestartRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun setupSpeechRecognizer(): Boolean {
        if (speechRecognizer != null) return true
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.e("SpeechRecManager", "Speech Recognition no disponible en este dispositivo")
            return false
        }

        val googleComponent = try {
            val configuredGoogleService = ComponentName.unflattenFromString(
                Settings.Secure.getString(
                    context.contentResolver,
                    VOICE_RECOGNITION_SERVICE_SETTING
                )
            )?.takeIf { GOOGLE_RECOGNIZER_PACKAGES.contains(it.packageName) }

            configuredGoogleService ?: context.packageManager.queryIntentServices(
                Intent(RecognitionService.SERVICE_INTERFACE),
                0
            ).firstOrNull { resolveInfo ->
                val packageName = resolveInfo.serviceInfo?.packageName
                packageName != null && packageName in GOOGLE_RECOGNIZER_PACKAGES
            }?.serviceInfo?.let {
                ComponentName(it.packageName, it.name)
            }
        } catch (e: Exception) {
            Log.e("SpeechRecManager", "Error buscando el proveedor Google configurado: " + e.message, e)
            null
        }
        if (googleComponent == null) {
            Log.w(
                "SpeechRecManager",
                "No se encontró un servicio Google configurado; se usará el reconocedor predeterminado de Android."
            )
        }

        return try {
            speechRecognizer = if (googleComponent != null) {
                SpeechRecognizer.createSpeechRecognizer(context, googleComponent)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
            speechRecognizer?.setRecognitionListener(speechListener)
            speechRecognizer != null
        } catch (e: Exception) {
            Log.e("SpeechRecManager", "Error creando el reconocedor de voz: " + e.message, e)
            speechRecognizer = null
            false
        }
    }

    private val speechListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d("SpeechRecManager", "Google Speech listo; escuchando")
            isListening = true
            onReady()
        }

        override fun onBeginningOfSpeech() {
            Log.d("SpeechRecManager", "Google detectó inicio de voz")
        }
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            Log.d("SpeechRecManager", "Google detectó fin de voz; esperando transcripción")
            // The request is still in flight until onResults or onError arrives.
            muteAudio(true)
        }

        @SuppressLint("SwitchIntDef")
        override fun onError(error: Int) {
            if (!isListening && error == SpeechRecognizer.ERROR_CLIENT) {
                Log.d("SpeechRecManager", "Se ignoró la cancelación intencionada de Google Speech")
                scheduleRecognitionAudioRestore()
                return
            }

            if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                val reason = if (error == SpeechRecognizer.ERROR_NO_MATCH) {
                    "Google no encontró una transcripción (ERROR_NO_MATCH)"
                } else {
                    "Google no detectó voz antes del timeout (ERROR_SPEECH_TIMEOUT)"
                }
                Log.d("SpeechRecManager", reason)
                isListening = false
                if (isModeActive()) {
                    muteAudio(true)
                    safeRestart(300L)
                } else {
                    scheduleRecognitionAudioRestore()
                    onErrorStopWaiting()
                }
                return
            }

            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                Log.e("SpeechRecManager", "Sin permiso de micrófono RECORD_AUDIO. Deteniendo reinicios.")
                isListening = false
                scheduleRecognitionAudioRestore()
                onErrorStopWaiting()
                return
            }

            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Error de audio"
                SpeechRecognizer.ERROR_CLIENT -> "Error del cliente"
                SpeechRecognizer.ERROR_NETWORK -> "Error de red"
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Tiempo de espera de red agotado"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Reconocedor ocupado"
                SpeechRecognizer.ERROR_SERVER -> "Error del servidor"
                12 -> "Idioma no soportado (Error 12)"
                else -> "Error desconocido: $error"
            }

            Log.e("SpeechRecManager", "Error de reconocimiento [$error]: $message")
            isListening = false
            if (isModeActive()) {
                muteAudio(true)
            } else {
                scheduleRecognitionAudioRestore()
            }

            if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                error == SpeechRecognizer.ERROR_CLIENT ||
                error == SpeechRecognizer.ERROR_SERVER ||
                error == 12
            ) {
                resetSpeechRecognizer()
            }

            if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                if (ShellUtils.isRootAvailable()) {
                    Thread {
                        try {
                            val pkg = context.packageName
                            val uid = android.os.Process.myUid()
                            val userId = android.os.Process.myUserHandle().hashCode()

                            ShellUtils.executeCommand("cmd appops set --user $userId $pkg RECORD_AUDIO allow")
                            ShellUtils.executeCommand("cmd appops set $uid RECORD_AUDIO allow")
                            ShellUtils.executeCommand("appops set $uid RECORD_AUDIO allow")

                            ShellUtils.executeCommand("cmd appops set --user $userId $pkg PROJECT_MEDIA allow")
                            ShellUtils.executeCommand("cmd appops set $uid PROJECT_MEDIA allow")
                            ShellUtils.executeCommand("appops set $uid PROJECT_MEDIA allow")

                            ShellUtils.executeCommand("pm grant $pkg android.permission.RECORD_AUDIO")
                        } catch (e: Exception) {
                            Log.e("SpeechRecManager", "Error recuperación ROOT: ${e.message}")
                        }
                    }.start()
                }
            }

            if (isModeActive()) {
                safeRestart(500L)
            } else {
                onErrorStopWaiting()
            }
        }

        override fun onResults(results: Bundle?) {
            isListening = false
            if (isModeActive()) {
                muteAudio(true)
            } else {
                scheduleRecognitionAudioRestore()
            }

            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull { it.isNotBlank() }?.trim()
            if (!text.isNullOrEmpty()) {
                Log.i("SpeechRecManager", "🎤 Texto reconocido: '$text'")
                onSpeechResults(text)
            } else {
                Log.w("SpeechRecManager", "⚠️ Se recibió un resultado de voz vacío; no se enviará como comando")
                if (isModeActive()) {
                    safeRestart(300L)
                } else {
                    onErrorStopWaiting()
                }
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull { it.isNotBlank() }?.trim()
            if (!text.isNullOrEmpty()) {
                onPartialSpeechResults?.invoke(text)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun startListening(): Boolean {
        if (isListening) return true

        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            if (ShellUtils.isRootAvailable()) {
                try {
                    val pkg = context.packageName
                    val uid = android.os.Process.myUid()
                    ShellUtils.executeCommand("pm grant $pkg android.permission.RECORD_AUDIO")
                    ShellUtils.executeCommand("appops set $uid RECORD_AUDIO allow")
                } catch (e: Exception) {
                    Log.e("SpeechRecManager", "Error concediendo permiso por Root: ${e.message}")
                }
            }
        }

        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e("SpeechRecManager", "Sin permiso de micrófono RECORD_AUDIO. Deteniendo reinicios.")
            isListening = false
            onErrorStopWaiting()
            return false
        }

        if (!setupSpeechRecognizer()) return false
        val recognizer = speechRecognizer ?: return false

        return try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            muteAudio(true)
            isListening = true
            recognizer.startListening(intent)
            true
        } catch (e: Exception) {
            Log.e("SpeechRecManager", "Error al iniciar captura de voz: ${e.message}", e)
            isListening = false
            scheduleRecognitionAudioRestore()
            false
        }
    }

    fun stopListening() {
        val wasListening = isListening
        isListening = false
        val r = pendingRestartRunnable
        if (r != null) {
            mainHandler.removeCallbacks(r)
        }
        pendingRestartRunnable = null
        if (wasListening) {
            try { speechRecognizer?.cancel() } catch (_: Exception) {}
        }
        scheduleRecognitionAudioRestore()
    }

    fun resetSpeechRecognizer() {
        try { speechRecognizer?.destroy() } catch (_: Exception) {}
        speechRecognizer = null
        isListening = false
    }

    fun destroy() {
        stopListening()
        resetSpeechRecognizer()
        pendingRestartRunnable?.let(mainHandler::removeCallbacks)
        pendingRestartRunnable = null
    }
}
