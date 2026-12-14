package com.jaylizapp.demonitalk_pro

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class TtsManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private val pendingSpeechQueue = mutableListOf<Triple<String, (() -> Unit)?, (() -> Unit)?>>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    init {
        createTtsInstance()
    }

    private fun createTtsInstance() {
        if (tts != null) return
        try {
            var created = false
            try {
                tts = TextToSpeech(context, { status ->
                    mainHandler.post {
                        handleTtsInit(status)
                    }
                }, "com.google.android.tts")
                created = true
            } catch (_: Exception) {}

            if (!created || tts == null) {
                try {
                    tts = TextToSpeech(context, { status ->
                        mainHandler.post {
                            handleTtsInit(status)
                        }
                    }, "com.samsung.SMT")
                    created = true
                } catch (_: Exception) {}
            }

            if (!created || tts == null) {
                try {
                    tts = TextToSpeech(context) { status ->
                        mainHandler.post {
                            handleTtsInit(status)
                        }
                    }
                } catch (e: Exception) {
                    Log.e("TtsManager", "Fallo al crear TextToSpeech predeterminado: ${e.message}")
                }
            }
        } catch (e: Exception) {
            isTtsReady = false
            Log.e("TtsManager", "Error creando instancia TextToSpeech: ${e.message}")
        }
    }

    private fun handleTtsInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            try {
                var result = tts?.setLanguage(Locale.forLanguageTag("es-ES"))
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    result = tts?.setLanguage(Locale.forLanguageTag("es"))
                }
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.getDefault())
                }

                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                tts?.setAudioAttributes(audioAttributes)

                isTtsReady = true
                Log.i("TtsManager", "TTS inicializado correctamente en español")
                flushPendingQueue()
            } catch (e: Exception) {
                isTtsReady = false
                Log.e("TtsManager", "Error configurando TTS: ${e.message}")
            }
        } else {
            isTtsReady = false
            Log.e("TtsManager", "No se pudo inicializar TextToSpeech (status=$status)")
        }
    }

    private fun flushPendingQueue() {
        if (pendingSpeechQueue.isEmpty()) return
        val queueCopy = ArrayList(pendingSpeechQueue)
        pendingSpeechQueue.clear()
        for ((text, startCb, doneCb) in queueCopy) {
            speakText(text, startCb, doneCb)
        }
    }

    fun cleanTextForSpeech(text: String): String {
        if (text.isBlank()) return ""

        return text
            // 1. Eliminar etiquetas internas y comandos
            .replace(Regex("""\[CMD:.+?]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[REMEMBER:.+?]""", RegexOption.IGNORE_CASE), "")
            // 2. Eliminar emojis, símbolos, comillas curvas/normales y signos de puntuación que confunden al TTS
            .replace(Regex("""[\uD83C-\uDBFF\uDC00-\uDFFF\u2600-\u27BF\u1F300-\u1F9FF]"""), "")
            .replace(Regex("""[🚀😈🤖⚡🔥✨👍•\-*#_–—¿?¡!,;:.„“”‘’«»'"]"""), " ")
            // 3. Eliminar palabras de puntuación dictadas por LLMs ("punto", "punto y raya", "coma")
            .replace(Regex("""\b(punto y coma|punto y raya|punto final|coma|dos puntos|punto)\b""", RegexOption.IGNORE_CASE), "")
            // 4. Normalizar espacios múltiples
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun speakText(textToSpeak: String, onStartCallback: (() -> Unit)? = null, onDoneCallback: (() -> Unit)? = null) {
        if (!isTtsReady || tts == null) {
            Log.w("TtsManager", "TTS aún no está listo. Encolando texto: '$textToSpeak'")
            pendingSpeechQueue.add(Triple(textToSpeak, onStartCallback, onDoneCallback))
            createTtsInstance()
            return
        }

        try {
            audioManager.mode = AudioManager.MODE_NORMAL
            audioManager.isSpeakerphoneOn = true
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)

            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (currentVol == 0) {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val targetVol = if (maxVol > 0) (maxVol * 0.7f).toInt().coerceAtLeast(1) else 5
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
            }
        } catch (_: Exception) {}

        Log.d("TtsManager", "Hablando en voz alta por altavoz: '$textToSpeak'")

        // Fallback timer calibrado dinámicamente al tamaño del texto (hasta 2 minutos para frases largas)
        val estimatedDurationMs = (textToSpeak.length * 120L + 4000L).coerceIn(3000L, 120000L)
        var doneCalled = false
        val fallbackRunnable = Runnable {
            if (!doneCalled) {
                doneCalled = true
                Log.w("TtsManager", "Fallback timer alcanzado ($estimatedDurationMs ms) para: '$textToSpeak'")
                mainHandler.post { onDoneCallback?.invoke() }
            }
        }
        mainHandler.postDelayed(fallbackRunnable, estimatedDurationMs)

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                mainHandler.post { onStartCallback?.invoke() }
            }

            override fun onDone(id: String?) {
                if (!doneCalled) {
                    doneCalled = true
                    mainHandler.removeCallbacks(fallbackRunnable)
                    mainHandler.post { onDoneCallback?.invoke() }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (!doneCalled) {
                    doneCalled = true
                    mainHandler.removeCallbacks(fallbackRunnable)
                    mainHandler.post { onDoneCallback?.invoke() }
                }
            }
        })

        try {
            val utteranceId = "DemoniSpeech_${System.currentTimeMillis()}"
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            }

            val result = tts?.speak(
                textToSpeak,
                TextToSpeech.QUEUE_FLUSH,
                params,
                utteranceId
            )
            if (result == TextToSpeech.ERROR) {
                Log.e("TtsManager", "Error en tts.speak para: '$textToSpeak'")
                if (!doneCalled) {
                    doneCalled = true
                    mainHandler.removeCallbacks(fallbackRunnable)
                    onDoneCallback?.invoke()
                }
            }
        } catch (e: Exception) {
            Log.e("TtsManager", "Error ejecutando TTS: ${e.message}")
            onDoneCallback?.invoke()
        }
    }

    fun stopSpeaking() {
        pendingSpeechQueue.clear()
        try {
            tts?.stop()
            Log.i("TtsManager", "Lectura/TTS detenida inmediatamente.")
        } catch (e: Exception) {
            Log.e("TtsManager", "Error al detener TTS: ${e.message}")
        }
    }

    fun destroy() {
        isTtsReady = false
        stopSpeaking()
        tts?.let {
            try { it.shutdown() } catch (_: Exception) {}
        }
        tts = null
    }
}
