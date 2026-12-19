package com.jaylizapp.demonitalk_pro

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import androidx.core.content.edit

class CommandRepository(private val context: Context) {
    private val gson = Gson()
    private val prefs = context.getSharedPreferences("DemoniTalkPrefs", Context.MODE_PRIVATE)
    private val COMMANDS_KEY = "commands"
    private val DARK_MODE_KEY = "dark_mode"
    private val EXPORT_PATH_KEY = "export_path"
    private val AI_ENABLED_KEY = "ai_enabled"
    private val EXECUTION_MODE_KEY = "execution_mode"
    private val SPEECH_ENGINE_KEY = "speech_engine"
    private val SECRET_MODE_KEY = "is_secret_mode"
    private val GEMINI_ENGINE_ENABLED_KEY = "gemini_engine_enabled"
    private val FREE_AI_ENGINE_ENABLED_KEY = "free_ai_engine_enabled"
    private val AI_INSTRUCTIONS_KEY = "ai_instructions"
    private val AI_MEMORY_KEY = "ai_memory"
    private val WAKE_RESPONSES_KEY = "wake_responses"
    private val GROQ_API_KEY_KEY = "groq_api_key"
    private val AI_MODEL_KEY = "ai_model"
    private val GROQ_CUSTOM_MODEL_KEY = "groq_custom_model"
    private val AI_MODE_TYPE_KEY = "ai_mode_type"

    fun saveWakeWordResponses(responses: List<String>) {
        prefs.edit { putString(WAKE_RESPONSES_KEY, gson.toJson(responses)) }
    }

    fun getWakeWordResponses(): List<String> {
        val json = prefs.getString(WAKE_RESPONSES_KEY, null)
        if (json.isNullOrEmpty()) {
            return getDefaultWakeWordResponses()
        }
        val type = object : TypeToken<List<String>>() {}.type
        return try {
            gson.fromJson<List<String>>(json, type)
        } catch (_: Exception) {
            getDefaultWakeWordResponses()
        }
    }

    private fun getDefaultWakeWordResponses(): List<String> {
        return listOf(
            "¿Abrimos el Super?",
            "Que dice mi socio",
            "Dime",
            "como esta la cosa Bro",
            "Soy todo oídos",
            "Que dice mi Amo",
            "¿Necesitas algo?",
            "¿Qué sacrificio pides?",
            "Tus deseos son órdenes",
            "Habla",
            "Te escucho",
            "¿Qué hay?",
            "Ordena"
        )
    }

    fun saveExecutionMode(mode: String) {
        prefs.edit { putString(EXECUTION_MODE_KEY, mode) }
    }

    fun getExecutionMode(): String {
        return prefs.getString(EXECUTION_MODE_KEY, "HYBRID") ?: "HYBRID"
    }

    fun saveSpeechEngine(engine: String) {
        prefs.edit { putString(SPEECH_ENGINE_KEY, engine) }
    }

    fun getSpeechEngine(): String {
        return prefs.getString(SPEECH_ENGINE_KEY, "VOSK") ?: "VOSK"
    }

    fun saveSecretMode(active: Boolean) {
        prefs.edit { putBoolean(SECRET_MODE_KEY, active) }
    }

    fun isSecretMode(): Boolean {
        return prefs.getBoolean(SECRET_MODE_KEY, false)
    }

    fun saveGeminiEngineEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(GEMINI_ENGINE_ENABLED_KEY, enabled) }
    }

    fun isGeminiEngineEnabled(): Boolean {
        return prefs.getBoolean(GEMINI_ENGINE_ENABLED_KEY, true)
    }

    fun saveFreeAiEngineEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(FREE_AI_ENGINE_ENABLED_KEY, enabled) }
    }

    fun isFreeAiEngineEnabled(): Boolean {
        return prefs.getBoolean(FREE_AI_ENGINE_ENABLED_KEY, true)
    }

    fun saveAiInstructions(instructions: String) {
        prefs.edit { putString(AI_INSTRUCTIONS_KEY, instructions) }
    }

    fun getAiInstructions(): String {
        return prefs.getString(AI_INSTRUCTIONS_KEY, "") ?: ""
    }

    fun saveAiMemory(memory: String) {
        prefs.edit { putString(AI_MEMORY_KEY, memory) }
    }

    fun getAiMemory(): String {
        return prefs.getString(AI_MEMORY_KEY, "") ?: ""
    }

    fun saveGroqApiKey(apiKey: String) {
        prefs.edit { putString(GROQ_API_KEY_KEY, apiKey) }
    }

    fun getGroqApiKey(): String {
        return prefs.getString(GROQ_API_KEY_KEY, "") ?: ""
    }

    fun saveAiModel(model: String) {
        prefs.edit { putString(AI_MODEL_KEY, model) }
    }

    fun getAiModel(): String {
        return prefs.getString(AI_MODEL_KEY, "groq-llama3-8b") ?: "groq-llama3-8b"
    }

    fun saveGroqCustomModel(model: String) {
        prefs.edit { putString(GROQ_CUSTOM_MODEL_KEY, model) }
    }

    fun getGroqCustomModel(): String {
        return prefs.getString(GROQ_CUSTOM_MODEL_KEY, "") ?: ""
    }

    private val GEMINI_API_KEY_KEY = "gemini_api_key"
    private val GEMINI_MODEL_KEY = "gemini_model"

    fun saveGeminiApiKey(apiKey: String) {
        prefs.edit { putString(GEMINI_API_KEY_KEY, apiKey) }
    }

    fun getGeminiApiKey(): String {
        return prefs.getString(GEMINI_API_KEY_KEY, "") ?: ""
    }

    fun saveGeminiModel(model: String) {
        prefs.edit { putString(GEMINI_MODEL_KEY, model) }
    }

    fun getGeminiModel(): String {
        return prefs.getString(GEMINI_MODEL_KEY, "gemini-1.5-flash") ?: "gemini-1.5-flash"
    }

    fun saveAiModeType(mode: String) {
        prefs.edit { putString(AI_MODE_TYPE_KEY, mode) }
    }

    fun getAiModeType(): String {
        return prefs.getString(AI_MODE_TYPE_KEY, "CHAT") ?: "CHAT"
    }

    fun appendAiMemory(fact: String) {
        val current = getAiMemory().trim()
        val cleanFact = fact.trim().removePrefix("•").trim()
        val newMemory = if (current.isEmpty()) {
            "• $cleanFact"
        } else {
            "$current\n• $cleanFact"
        }
        saveAiMemory(newMemory)
    }

    fun saveAiEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(AI_ENABLED_KEY, enabled) }
    }

    fun isAiEnabled(): Boolean {
        return prefs.getBoolean(AI_ENABLED_KEY, true)
    }

    fun saveDarkMode(enabled: Boolean) {
        prefs.edit { putBoolean(DARK_MODE_KEY, enabled) }
    }

    fun isDarkMode(): Boolean {
        return prefs.getBoolean(DARK_MODE_KEY, true)
    }

    fun saveExportPath(path: String) {
        prefs.edit { putString(EXPORT_PATH_KEY, path) }
    }

    fun getExportPath(): String {
        return prefs.getString(EXPORT_PATH_KEY, "") ?: ""
    }

    fun saveCommands(commands: List<VoiceCommand>) {
        prefs.edit { putString(COMMANDS_KEY, gson.toJson(commands)) }
    }

    fun clearCache() {
        prefs.edit { remove(COMMANDS_KEY) }
    }

    fun getBackupFiles(): List<File> {
        val customPath = getExportPath().trim()
        val dir = if (customPath.isNotEmpty()) {
            File(customPath)
        } else {
            android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
        }
        return dir.listFiles { _, name -> name.endsWith(".json") && name.startsWith("DemoniTalk_Backup_") }?.toList() ?: emptyList<File>()
    }

    fun loadCommands(): List<VoiceCommand> {
        // Read the latest saved list so the long-running speech service sees imports immediately.
        val json = prefs.getString(COMMANDS_KEY, null)
        val currentCommands = if (json == null) {
            getDefaultCommands()
        } else {
            val type = object : TypeToken<List<VoiceCommand>>() {}.type
            try {
                gson.fromJson<List<VoiceCommand>>(json, type)
            } catch (_: Exception) {
                getDefaultCommands()
            }
        }

        val uniqueCommands = currentCommands.distinctBy { it.trigger.lowercase().trim() }.toMutableList()
        
        val defaults = getDefaultCommands()
        var modified = false
        for (default in defaults) {
            if (uniqueCommands.none { it.trigger.lowercase().trim() == default.trigger.lowercase().trim() }) {
                uniqueCommands.add(default)
                modified = true
            }
        }

        if (modified) {
            prefs.edit { putString(COMMANDS_KEY, gson.toJson(uniqueCommands)) }
        }
        return uniqueCommands
    }

    private fun getDefaultCommands(): List<VoiceCommand> {
        return listOf(
            VoiceCommand("cámara", "com.android.camera"),
            VoiceCommand("reboot", "reboot", true),
            VoiceCommand("ajustes", "com.android.settings"),
            VoiceCommand("activar escucha", "internal_continuous_on"),
            VoiceCommand("modo verde", "internal_continuous_on"),
            VoiceCommand("modo continuo", "internal_continuous_on"),
            VoiceCommand("desactivar escucha", "internal_stop"),
            VoiceCommand("silencio", "internal_stop"),
            VoiceCommand("cállate", "internal_stop"),
            VoiceCommand("callate", "internal_stop"),
            VoiceCommand("activa c4", "internal_mode_blue"),
            VoiceCommand("modo azul", "internal_mode_blue"),
            VoiceCommand("pacto secreto", "internal_secret_mode"),
            VoiceCommand("invocar demonio", "internal_secret_mode"),
            VoiceCommand("modo secreto", "internal_secret_mode"),
            VoiceCommand("encender foco", "torch_on"),
            VoiceCommand("apagar foco", "torch_off"),
            VoiceCommand("primer chat", "click_first_chat"),
            VoiceCommand("mostrar números", "show_numbers"),
            VoiceCommand("actualizar", "show_numbers"),
            VoiceCommand("sube", "scroll_up"),
            VoiceCommand("subir", "scroll_up"),
            VoiceCommand("dale parriba", "scroll_up"),
            VoiceCommand("scroll arriba", "scroll_up"),
            VoiceCommand("baja", "scroll_down"),
            VoiceCommand("bajar", "scroll_down"),
            VoiceCommand("scroll abajo", "scroll_down"),
            VoiceCommand("baja para abajo", "scroll_down"),
            VoiceCommand("cerrar todo", "input keyevent 187 && sleep 1 && input tap 540 1800", true)
        )
    }
}
