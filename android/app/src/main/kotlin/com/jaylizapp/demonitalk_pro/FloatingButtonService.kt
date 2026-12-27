package com.jaylizapp.demonitalk_pro

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class FloatingButtonService : Service() {

    private lateinit var uiManager: FloatingUiManager
    private lateinit var speechManager: DualSpeechManager
    private lateinit var ttsManager: TtsManager

    private lateinit var commandHandler: CommandHandler
    private lateinit var repository: CommandRepository
    private lateinit var aiAssistant: AiAssistant

    private var isContinuousMode = false
    private var isVigilanceMode = false
    private var isWaitingForCommandAfterWake = false
    private var isServiceDestroyed = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val notificationId = 123
    private val channelId = "DemoniTalk_Silent_v3"
    private var restartRunnable: Runnable? = null
    private var wakeTimeoutRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (isServiceDestroyed) return START_NOT_STICKY

        if (!uiManager.isViewCreated() && Settings.canDrawOverlays(this)) {
            uiManager.createFloatingView()
        }

        when (intent?.action) {
            "ACTION_MODE_YELLOW" -> {
                stopPendingRestart()
                isContinuousMode = false
                isVigilanceMode = false
                isWaitingForCommandAfterWake = true
                updateButtonUI()
                startListening()
            }

            "ACTION_MODE_BLUE" -> {
                stopPendingRestart()
                isContinuousMode = false
                isVigilanceMode = true
                isWaitingForCommandAfterWake = false
                updateButtonUI()
                startListening()
            }

            "ACTION_MODE_GREEN" -> {
                stopPendingRestart()
                isContinuousMode = true
                isVigilanceMode = false
                isWaitingForCommandAfterWake = false
                updateButtonUI()
                startListening()
            }

            "ACTION_MODE_RED" -> stopEverything()
            "ACTION_START_SECRET_LISTENING" -> {
                repository.saveSecretMode(true)
                stopPendingRestart()
                startListening()
            }
            "ACTION_STOP_SECRET_LISTENING" -> {
                repository.saveSecretMode(false)
                stopEverything()
            }
            "ACTION_STOP_SERVICE" -> {
                stopEverything()
                stopSelf()
            }
        }

        return START_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        isServiceDestroyed = false

        createNotificationChannel()
        startForegroundService()
        registerScreenStateReceiver()

        if (::ttsManager.isInitialized) {
            ttsManager.destroy()
        }
        ttsManager = TtsManager(this)
        aiAssistant = AiAssistant(this, ttsManager)
        repository = CommandRepository(this)
        commandHandler = CommandHandler(this)


        uiManager = FloatingUiManager(
            context = this,
            onSingleTap = {
                isContinuousMode = false
                isVigilanceMode = false
                isWaitingForCommandAfterWake = true
                updateButtonUI()
                startListening()
            },
            onDoubleTap = {
                if (isVigilanceMode) {
                    stopEverything()
                } else {
                    isVigilanceMode = true
                    isContinuousMode = false
                    isWaitingForCommandAfterWake = false
                    updateButtonUI()
                    startListening()
                }
            },
            onTripleTap = {
                if (isContinuousMode) {
                    stopEverything()
                } else {
                    isContinuousMode = true
                    isVigilanceMode = false
                    isWaitingForCommandAfterWake = false
                    updateButtonUI()
                    startListening()
                }
            },
            onQuadrupleTap = {
                try {
                    val intent = Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    Log.e("FloatingButtonService", "Error abriendo MainActivity: ${e.message}")
                }
            },
            onQuintupleTap = {
                stopEverything()
                stopSelf()
            }
        )

        speechManager = DualSpeechManager(
            context = this,
            repository = repository,
            onReady = { updateButtonUI() },
            onSpeechResults = { text -> handleSpeechResults(text) },
            onErrorRestart = { scheduleListeningRestart(2000) },
            isModeActive = { isContinuousMode || isVigilanceMode },
            onPartialSpeechResults = null
        )

        commandHandler.setInternalListener { action ->
            mainHandler.post {
                if (isServiceDestroyed) return@post
                when (action) {
                    "internal_stop_speech" -> {
                        stopPendingRestart()
                        ttsManager.stopSpeaking()
                        if (isContinuousMode || isVigilanceMode) {
                            scheduleListeningRestart(300)
                        } else {
                            updateButtonUI()
                        }
                    }
                    "internal_stop" -> stopEverything()
                    "internal_continuous_on", "internal_mode_green" -> {
                        stopPendingRestart()
                        isContinuousMode = true
                        isVigilanceMode = false
                        isWaitingForCommandAfterWake = false
                        updateButtonUI()
                        startListening()
                    }

                    "internal_mode_blue", "internal_vigilance_on" -> {
                        stopPendingRestart()
                        isContinuousMode = false
                        isVigilanceMode = true
                        isWaitingForCommandAfterWake = false
                        updateButtonUI()
                        startListening()
                    }

                    "internal_mode_yellow" -> {
                        stopPendingRestart()
                        isContinuousMode = false
                        isVigilanceMode = false
                        isWaitingForCommandAfterWake = true
                        updateButtonUI()
                        startListening()
                    }

                    "internal_secret_mode" -> {
                        repository.saveSecretMode(true)
                        stopPendingRestart()
                        startListening()
                        try {
                            val intent = Intent(this, MainActivity::class.java).apply {
                                this.action = "ACTION_OPEN_SECRET_MODE"
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            }
                            startActivity(intent)
                        } catch (e: Exception) {
                            Log.e("FloatingButtonService", "Error abriendo Secret Mode: ${e.message}")
                        }
                    }

                    "internal_read_screen" -> {
                        val service = DemoniAccessibilityService.instance
                        if (service != null) {
                            val screenText = service.readScreenText()
                            if (screenText.isNotEmpty()) {
                                Log.i("DemoniTalk", "📖 Leyendo texto de pantalla/PDF (${screenText.length} caracteres)")
                                stopPendingRestart()
                                speechManager.stopListening()
                                ttsManager.speakText(
                                    textToSpeak = screenText,
                                    onStartCallback = {
                                        stopPendingRestart()
                                        speechManager.stopListening()
                                    },
                                    onDoneCallback = {
                                        if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                                            scheduleListeningRestart(500)
                                        } else {
                                            updateButtonUI()
                                        }
                                    }
                                )
                            } else {
                                ttsManager.speakText("No encontré ningún texto para leer en la pantalla.")
                            }
                        } else {
                            ttsManager.speakText("Activa el servicio de accesibilidad de DemoniTalk para que pueda leer tu pantalla o PDF.")
                        }
                    }

                    "internal_ai_mode_chat" -> {
                        repository.saveAiModeType("CHAT")
                        Log.i("DemoniTalk", "💬 IA cambiada a Modo Conversación (CHAT)")
                        stopPendingRestart()
                        speechManager.stopListening()
                        ttsManager.speakText("Modo Conversación activado.") {
                            if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                                scheduleListeningRestart(300)
                            } else {
                                updateButtonUI()
                            }
                        }
                    }

                    "internal_ai_mode_assistant" -> {
                        repository.saveAiModeType("ASSISTANT")
                        Log.i("DemoniTalk", "🤖 IA cambiada a Modo Asistente (ASSISTANT)")
                        stopPendingRestart()
                        speechManager.stopListening()
                        ttsManager.speakText("Modo Asistente activado.") {
                            if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                                scheduleListeningRestart(300)
                            } else {
                                updateButtonUI()
                            }
                        }
                    }

                    else -> {
                        if (action.startsWith("internal_analyze_screen:")) {
                            val prompt = action.removePrefix("internal_analyze_screen:").trim().ifEmpty { "¿Qué ves en esta pantalla?" }
                            val service = DemoniAccessibilityService.instance
                            if (service != null) {
                                stopPendingRestart()
                                speechManager.stopListening()
                                ttsManager.speakText("Analizando pantalla...") {
                                    val screenText = service.readScreenText()
                                    CoroutineScope(Dispatchers.IO).launch {
                                        val reply = if (screenText.isNotBlank()) {
                                            aiAssistant.askFreeAi("El usuario pregunta sobre su pantalla: '$prompt'. Basándote en el contenido textual actual extraído de su pantalla:\n$screenText\nAnaliza la pantalla y respóndele de forma útil, directa y concisa en una o dos frases.")
                                        } else {
                                            "No encontré ningún texto visible en la pantalla para analizar."
                                        }
                                        mainHandler.post {
                                            if (!isServiceDestroyed) {
                                                val speech = reply ?: "No pude analizar la pantalla."
                                                ttsManager.speakText(speech) {
                                                    if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                                                        scheduleListeningRestart(500)
                                                    } else {
                                                        updateButtonUI()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                ttsManager.speakText("El servicio de accesibilidad no está activo.")
                            }
                        } else if (action.startsWith("internal_repeat:")) {
                            val textToSpeak = action.removePrefix("internal_repeat:").trim()
                            if (textToSpeak.isNotEmpty()) {
                                Log.i("DemoniTalk", "😈 Demonio repitiendo en 1.5s: '$textToSpeak'")
                                stopPendingRestart()
                                speechManager.stopListening()
                                mainHandler.postDelayed({
                                    if (!isServiceDestroyed) {
                                        stopPendingRestart()
                                        speechManager.stopListening()
                                        ttsManager.speakText(
                                            textToSpeak = textToSpeak,
                                            onStartCallback = {
                                                stopPendingRestart()
                                                speechManager.stopListening()
                                            },
                                            onDoneCallback = {
                                                if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                                                    scheduleListeningRestart(400)
                                                } else {
                                                    updateButtonUI()
                                                }
                                            }
                                        )
                                    }
                                }, 1500)
                            }
                        }
                    }
                }
            }
        }

        if (Settings.canDrawOverlays(this)) {
            uiManager.createFloatingView()
        }
    }

    private fun cleanPromptForAi(text: String): String {
        var result: String = VoiceTextNormalizer.normalize(text)
        val wakeWords = listOf("demonio", "demoni", "hermano", "amigo", "maquina")
        for (w in wakeWords) {
            if (result.startsWith("$w ")) {
                result = result.removePrefix("$w ").trim()
            }
            if (result.endsWith(" $w")) {
                result = result.removeSuffix(" $w").trim()
            }
            if (result == w) {
                result = ""
            }
        }
        return result
    }

    private fun handleSpeechResults(text: String) {
        Log.i("DemoniTalk", "🎤 Voz reconocida: '$text'")
        CoroutineScope(Dispatchers.Default).launch {
            val lowerText = text.lowercase(Locale.getDefault())
            val wasWaiting = isWaitingForCommandAfterWake

            cancelWakeTimeout()

            if (repository.isSecretMode()) {
                val cleanPrompt = cleanPromptForAi(lowerText)
                val promptToProcess = if (cleanPrompt.isNotBlank()) cleanPrompt else text
                Log.i("DemoniTalk", "🔥 MODO SECRETO INSTANTÁNEO: Procesando con ConversadorGordo para '$promptToProcess'")
                val response = ConversadorGordo.procesar(promptToProcess)

                withContext(Dispatchers.Main) {
                    if (wasWaiting) {
                        isWaitingForCommandAfterWake = false
                    }
                    ttsManager.speakText(
                        textToSpeak = response,
                        onStartCallback = {
                            speechManager.stopListening()
                        },
                        onDoneCallback = {
                            if (!isServiceDestroyed) {
                                scheduleListeningRestart(150)
                            }
                        }
                    )
                    MainActivity.notifySecretDemonSpeech(promptToProcess, response)
                }
                return@launch
            }

            val result = try {
                commandHandler.execute(
                    text,
                    repository.loadCommands(),
                    requireWakeWord = isVigilanceMode && !wasWaiting,
                    isPartial = false
                )
            } catch (e: Exception) {
                Log.e("FloatingButtonService", "Error ejecutando comando: ${e.message}", e)
                CommandHandler.CommandResult.Ignored
            }
            Log.i("DemoniTalk", "Resultado del comando de voz: $result")

            withContext(Dispatchers.Main) {
                if (wasWaiting) {
                    isWaitingForCommandAfterWake = false
                }

                if (result == CommandHandler.CommandResult.WakeWordOnly) {
                    handleWakeWordResponse()
                    return@withContext
                }

                if (result == CommandHandler.CommandResult.Executed) {
                    if (isContinuousMode || isVigilanceMode) {
                        scheduleListeningRestart(500)
                    } else {
                        updateButtonUI()
                    }
                    return@withContext
                }

                if (result == CommandHandler.CommandResult.Ignored) {
                    val requiresWakeWord = isVigilanceMode && !wasWaiting
                    val wakeWordWasSpoken = VoiceTextNormalizer.findWakeWord(lowerText) != null
                    if (requiresWakeWord && !wakeWordWasSpoken) {
                        Log.d("DemoniTalk", "Pregunta ignorada en modo azul: no se detectó la palabra de activación")
                        scheduleListeningRestart(500)
                        return@withContext
                    }

                    val promptForAi = cleanPromptForAi(lowerText)
                    if (promptForAi.isNotEmpty() && aiAssistant.isAiAvailable()) {
                        Log.i("DemoniTalk", "Pregunta no comando detectada; enviando a la IA")
                        processWithAiAndSpeak(promptForAi)
                        return@withContext
                    } else if (promptForAi.isNotEmpty()) {
                        Log.w("DemoniTalk", "Pregunta no enviada: la IA está desactivada en ajustes")
                        isWaitingForCommandAfterWake = false
                        if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                            scheduleListeningRestart(500)
                        } else {
                            updateButtonUI()
                        }
                        return@withContext
                    }
                }

                if (isContinuousMode || isVigilanceMode) {
                    scheduleListeningRestart(500)
                } else {
                    updateButtonUI()
                }
            }
        }
    }

    private fun startListening() {
        if (isServiceDestroyed) return
        mainHandler.post {
            if (isServiceDestroyed) return@post
            stopPendingRestart()
            speechManager.startListening()
        }
    }

    private fun stopEverything() {
        isContinuousMode = false
        isVigilanceMode = false
        isWaitingForCommandAfterWake = false
        cancelWakeTimeout()
        stopPendingRestart()
        speechManager.stopListening()
        ttsManager.stopSpeaking()
        updateButtonUI()
    }

    private fun updateButtonUI() {
        uiManager.updateButtonUI(
            isWaitingForCommandAfterWake,
            isContinuousMode,
            isVigilanceMode
        )
    }

    private fun scheduleListeningRestart(delay: Long) {
        if (isServiceDestroyed) return
        stopPendingRestart()

        restartRunnable = Runnable {
            restartRunnable = null
            if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode) && !speechManager.isListening) {
                startListening()
            }
        }

        mainHandler.postDelayed(restartRunnable!!, delay)
    }

    private fun stopPendingRestart() {
        restartRunnable?.let { mainHandler.removeCallbacks(it) }
        restartRunnable = null
    }

    private fun cancelWakeTimeout() {
        wakeTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        wakeTimeoutRunnable = null
    }

    private fun scheduleWakeTimeout() {
        cancelWakeTimeout()
        wakeTimeoutRunnable = Runnable {
            wakeTimeoutRunnable = null
            if (isWaitingForCommandAfterWake && !isServiceDestroyed) {
                isWaitingForCommandAfterWake = false
                if (isContinuousMode || isVigilanceMode) {
                    startListening()
                } else {
                    updateButtonUI()
                }
            }
        }
        mainHandler.postDelayed(wakeTimeoutRunnable!!, 10000)
    }

    private fun handleWakeWordResponse() {
        if (isServiceDestroyed) return

        isWaitingForCommandAfterWake = true
        val responses = repository.getWakeWordResponses()
        val response = if (responses.isNotEmpty()) responses[kotlin.random.Random.nextInt(responses.size)] else "Te escucho"

        updateButtonUI()
        speechManager.stopListening()
        scheduleWakeTimeout()

        ttsManager.speakText(
            textToSpeak = response,
            onDoneCallback = {
                if (!isServiceDestroyed && isWaitingForCommandAfterWake) {
                    startListening()
                }
            }
        )
    }

    private fun processWithAiAndSpeak(prompt: String) {
        if (isServiceDestroyed) return

        speechManager.stopListening()

        if (!aiAssistant.isAiAvailable()) {
            isWaitingForCommandAfterWake = false
            if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                scheduleListeningRestart(500)
            } else {
                updateButtonUI()
            }
            return
        }

        val isAssistantMode = repository.getAiModeType() == "ASSISTANT"

        if (isAssistantMode) {
            val localResult = try {
                commandHandler.execute(
                    prompt,
                    repository.loadCommands(),
                    requireWakeWord = false,
                    isPartial = false
                )
            } catch (_: Exception) {
                CommandHandler.CommandResult.Ignored
            }

            if (localResult == CommandHandler.CommandResult.Executed) {
                Log.i("DemoniTalk", "⚡ PRE-FILTRO LOCAL ÉXITO: Orden '$prompt' ejecutada en local sin gastar red ni tokens Groq.")
                isWaitingForCommandAfterWake = false
                if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                    scheduleListeningRestart(500)
                } else {
                    updateButtonUI()
                }
                return
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            val aiReply = aiAssistant.askFreeAi(prompt)

            if (!aiReply.isNullOrBlank()) {
                if (isAssistantMode) {
                    val parsedResponse = aiAssistant.parseAssistantJsonResponse(aiReply)
                    val textToSpeak = parsedResponse.reply.ifEmpty { "Ejecutando secuencia." }

                    withContext(Dispatchers.Main) {
                        if (!isServiceDestroyed) {
                            ttsManager.speakText(textToSpeak) {
                                isWaitingForCommandAfterWake = false
                                if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                                    scheduleListeningRestart(500)
                                } else {
                                    updateButtonUI()
                                }
                            }
                        }
                    }

                    if (parsedResponse.steps.isNotEmpty()) {
                        Log.i("DemoniTalk", "🤖 Ejecutando secuencia de ${parsedResponse.steps.size} pasos de IA Asistente...")
                        val accessibilityController = AccessibilityController(this@FloatingButtonService)
                        accessibilityController.executeStepSequence(parsedResponse.steps)
                    }
                } else {
                    val cleanSpeech = ttsManager.cleanTextForSpeech(aiReply)
                    val finalSpeech = if (cleanSpeech.isNotEmpty()) cleanSpeech else aiReply.trim()
                    Log.i("DemoniTalk", "Respuesta de IA recibida (Chat); enviando texto al altavoz TTS: '$finalSpeech'")

                    withContext(Dispatchers.Main) {
                        if (!isServiceDestroyed) {
                            ttsManager.speakText(finalSpeech) {
                                isWaitingForCommandAfterWake = false
                                if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                                    scheduleListeningRestart(500)
                                } else {
                                    updateButtonUI()
                                }
                            }
                        }
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    if (!isServiceDestroyed) {
                        ttsManager.speakText("No pude conectar con la IA en este momento.") {
                            isWaitingForCommandAfterWake = false
                            if (!isServiceDestroyed && (isContinuousMode || isVigilanceMode)) {
                                scheduleListeningRestart(500)
                            } else {
                                updateButtonUI()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                channelId,
                "DemoniTalk Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setSound(null, null)
                enableVibration(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    private fun startForegroundService() {
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.icono_demoni2)
            .setContentTitle("DemoniTalk Pro Activo")
            .setContentText("Escuchando comandos de voz...")
            .setSilent(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    notificationId,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(notificationId, notification)
            }
        } catch (e: Exception) {
            Log.e("FloatingButtonService", "Error al iniciar Foreground Service: ${e.message}", e)
        }
    }

    private var screenStateReceiver: android.content.BroadcastReceiver? = null
    private var wasListeningBeforeScreenOff = false

    private fun registerScreenStateReceiver() {
        if (screenStateReceiver != null) return
        screenStateReceiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        wasListeningBeforeScreenOff = isContinuousMode || isVigilanceMode || isWaitingForCommandAfterWake
                        Log.d("FloatingButtonService", "Pantalla apagada: pausando micrófono para ahorrar batería.")
                        stopPendingRestart()
                        if (::speechManager.isInitialized) {
                            speechManager.stopListening()
                        }
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        Log.d("FloatingButtonService", "Pantalla encendida: reanudando escucha si estaba activa.")
                        if (wasListeningBeforeScreenOff && !isServiceDestroyed) {
                            scheduleListeningRestart(800)
                        }
                    }
                }
            }
        }
        val filter = android.content.IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(screenStateReceiver, filter)
            }
        } catch (_: Exception) {}
    }

    private fun unregisterScreenStateReceiver() {
        if (screenStateReceiver != null) {
            try {
                unregisterReceiver(screenStateReceiver)
            } catch (_: Exception) {}
            screenStateReceiver = null
        }
    }

    override fun onDestroy() {
        isServiceDestroyed = true
        cancelWakeTimeout()
        stopPendingRestart()
        unregisterScreenStateReceiver()

        isContinuousMode = false
        isVigilanceMode = false
        isWaitingForCommandAfterWake = false

        if (::speechManager.isInitialized) speechManager.destroy()
        if (::commandHandler.isInitialized) commandHandler.destroy()
        if (::ttsManager.isInitialized) ttsManager.destroy()
        if (::uiManager.isInitialized) uiManager.destroy()

        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
