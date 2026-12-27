package com.jaylizapp.demonitalk_pro

import android.content.Context
import android.util.Log
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class CommandStep(
    val action: String,
    val target: String? = null,
    val text: String? = null
)

data class CommandResponse(
    val intent: String = "accessibility_sequence",
    val steps: List<CommandStep> = emptyList(),
    val reply: String = ""
)

class AiAssistant(context: Context, private val ttsManager: TtsManager?) {

    private val repository = CommandRepository(context)

    fun isAiEnabled(): Boolean {
        return repository.isAiEnabled()
    }

    fun isAiAvailable(): Boolean {
        return isAiEnabled()
    }

    fun askFreeAi(prompt: String): String? {
        if (!isAiAvailable()) {
            Log.d("AiAssistant", "IA desactivada en preferencias.")
            ttsManager?.speakText("La inteligencia artificial está desactivada en las preferencias.")
            return null
        }

        val selectedModel = repository.getAiModel()
        val geminiKey = repository.getGeminiApiKey().trim()
        var geminiModel = repository.getGeminiModel().trim().ifEmpty { "gemini-1.5-flash" }
        if (geminiModel.contains("3.5") || geminiModel.contains("3-")) {
            geminiModel = "gemini-1.5-flash"
        }

        if (geminiKey.isNotEmpty()) {
            Log.d("AiAssistant", "Consultando API de Gemini con modelo: $geminiModel")
            val geminiResponse = fetchGeminiAi(prompt, geminiKey, geminiModel)
            if (!geminiResponse.isNullOrEmpty()) {
                Log.d("AiAssistant", "Respuesta obtenida via Gemini API ($geminiModel): $geminiResponse")
                return geminiResponse
            }
            Log.w("AiAssistant", "Gemini API ($geminiModel) no devolvió respuesta. Probando Groq / Pollinations...")
        }

        val groqKey = repository.getGroqApiKey().trim()
        val customModel = repository.getGroqCustomModel().trim()

        var groqModelCode = when {
            selectedModel == "groq-qwen-27b" -> if (customModel.isNotEmpty()) customModel else "qwen/qwen3.8-27b"
            selectedModel == "groq-custom" && customModel.isNotEmpty() -> customModel
            selectedModel == "groq-llama3-70b" -> "llama-3.3-70b-versatile"
            selectedModel == "groq-mixtral" -> "mixtral-8x7b-32768"
            selectedModel == "groq-llama3-8b" -> "llama-3.1-8b-instant"
            customModel.isNotEmpty() -> customModel
            else -> "qwen/qwen3.8-27b"
        }

        if (groqModelCode.startsWith("gwen/")) {
            groqModelCode = groqModelCode.replaceFirst("gwen/", "qwen/")
        }

        if (groqKey.isNotEmpty()) {
            Log.d("AiAssistant", "Consultando API de Groq con modelo: $groqModelCode")
            val groqResponse = fetchGroqAi(prompt, groqKey, groqModelCode)
            if (!groqResponse.isNullOrEmpty()) {
                Log.d("AiAssistant", "Respuesta obtenida via Groq API ($groqModelCode): $groqResponse")
                return groqResponse
            }
            Log.w("AiAssistant", "Groq API ($groqModelCode) no devolvió respuesta. Cayendo automáticamente a Pollinations.ai...")
        } else {
            Log.i("AiAssistant", "Sin API key de Groq. Usando Pollinations gratis automáticamente.")
        }

        val finalPrompt = buildPrompt(prompt)

        val targetPollinationsModel = if (selectedModel.startsWith("pollinations-")) {
            selectedModel.removePrefix("pollinations-")
        } else {
            "openai"
        }

        val primaryRes = fetchPollinationsPost(finalPrompt, targetPollinationsModel)
        if (!primaryRes.isNullOrEmpty()) {
            Log.d("AiAssistant", "Respuesta obtenida via Pollinations POST ($targetPollinationsModel): $primaryRes")
            return primaryRes
        }

        val fallbackModels = listOf("openai", "deepseek", "mistral", "grok", "unity")
        for (model in fallbackModels) {
            if (model == targetPollinationsModel) continue
            val resPost = fetchPollinationsPost(finalPrompt, model)
            if (!resPost.isNullOrEmpty()) {
                Log.d("AiAssistant", "Respuesta obtenida via Pollinations POST ($model): $resPost")
                return resPost
            }
        }

        for (model in listOf("openai", "mistral", "deepseek")) {
            val resGet = fetchPollinationsGet(finalPrompt, model)
            if (!resGet.isNullOrEmpty()) {
                Log.d("AiAssistant", "Respuesta obtenida via Pollinations GET ($model): $resGet")
                return resGet
            }
        }

        Log.w("AiAssistant", "Todos los motores de IA fallaron.")
        return null
    }

    internal fun fetchGroqAi(prompt: String, apiKey: String, modelCode: String = "llama-3.1-8b-instant"): String? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("https://api.groq.com/openai/v1/chat/completions")
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $apiKey")
            connection.connectTimeout = 8000
            connection.readTimeout = 10000
            connection.doOutput = true

            val isAssistantMode = repository.getAiModeType() == "ASSISTANT"
            val temperature = if (isAssistantMode) 0.0 else 0.7

            val instructions = repository.getAiInstructions().trim()
            val systemMessage = if (isAssistantMode) {
                """Eres el motor de comandos de un asistente de accesibilidad para Android. Tu ÚNICA función es convertir la orden del usuario en un objeto JSON válido con una lista de pasos secuenciales. NO escribas explicaciones, saludos ni bloques markdown. Devuelve SOLO el JSON puro.
Acciones permitidas: "open_app" (requiere "target" ej. "github", "whatsapp", "reloj"), "play_youtube" (requiere "text" o "target"), "create_note" (requiere "text"), "tap_item" (requiere "target" ej. "notificaciones", "first_chat", "send_button" o texto visible), "input_text" (requiere "text"), "set_alarm" (requiere "text" ej. "08:45"), "set_brightness" (requiere "target" "up"/"down"/"max"/"min"), "set_volume" (requiere "target"), "search_web" (requiere "text"), "send", "back", "home", "recents", "scroll_up", "scroll_down", "unknown".

Ejemplo 1: "abre github y abre notificaciones" -> {"intent": "github_notif", "steps": [{"action": "open_app", "target": "github"}, {"action": "tap_item", "target": "notificaciones"}], "reply": "Abriendo GitHub y notificaciones."}
Ejemplo 2: "pon una alarma a las 8 y 45" -> {"intent": "alarma", "steps": [{"action": "set_alarm", "text": "08:45"}], "reply": "Alarma programada a las 8 y 45."}
Ejemplo 3: "escríbele al primer chat de whatsapp que voy para allá" -> {"intent": "enviar_mensaje", "steps": [{"action": "open_app", "target": "whatsapp"}, {"action": "tap_item", "target": "first_chat"}, {"action": "input_text", "text": "Voy para allá"}, {"action": "send"}], "reply": "Enviando mensaje."}

Formato obligatorio: {"intent": "resumen", "steps": [{"action": "...", "target": "...", "text": "..."}], "reply": "Confirmación corta para TTS"}""".trimIndent()
            } else if (instructions.isNotEmpty()) {
                "Eres Demoni, asistente de voz en español. Sigue estas reglas del usuario: $instructions. Respuestas cortas en máximo 2 frases, SIN EMOJIS, SIN PUNTOS SUSPENSIVOS."
            } else {
                "Eres Demoni, asistente de voz en español. Responde directo con ingenio y corto en máximo 2 frases. REGLAS: SIN EMOJIS, SIN PUNTOS SUSPENSIVOS."
            }

            val escapedPrompt = com.google.gson.Gson().toJson(prompt)
            val escapedSystem = com.google.gson.Gson().toJson(systemMessage)

            val jsonInputString = if (isAssistantMode) {
                """
                {
                  "model": "$modelCode",
                  "temperature": 0.0,
                  "response_format": { "type": "json_object" },
                  "messages": [
                    {"role": "system", "content": $escapedSystem},
                    {"role": "user", "content": $escapedPrompt}
                  ]
                }
                """.trimIndent()
            } else {
                """
                {
                  "model": "$modelCode",
                  "temperature": 0.7,
                  "messages": [
                    {"role": "system", "content": $escapedSystem},
                    {"role": "user", "content": $escapedPrompt}
                  ]
                }
                """.trimIndent()
            }

            // [PUNTO A] LOGCAT OBLIGATORIO: Payload/prompt enviado a Groq
            Log.i("DEMONITALK_AI", "📤 [DEMONITALK_AI] Payload enviado a Groq:\n$jsonInputString")

            connection.outputStream.use { os ->
                val input = jsonInputString.toByteArray(charset("utf-8"))
                os.write(input, 0, input.size)
            }

            if (connection.responseCode == 200) {
                val responseText = connection.inputStream.use { stream ->
                    stream.bufferedReader().use { it.readText() }
                }.trim()

                // [PUNTO B] LOGCAT OBLIGATORIO: Respuesta JSON cruda recibida de Groq ANTES de parsear
                Log.i("DEMONITALK_AI", "📥 [DEMONITALK_AI] Respuesta JSON cruda recibida de Groq:\n$responseText")

                try {
                    val map: Map<*, *>? = com.google.gson.Gson().fromJson(responseText, Map::class.java) as? Map<*, *>
                    val choicesList = map?.get("choices") as? List<*>
                    if (choicesList != null && choicesList.isNotEmpty()) {
                        val firstChoice = choicesList[0] as? Map<*, *>
                        val messageMap = firstChoice?.get("message") as? Map<*, *>
                        val contentStr = messageMap?.get("content")?.toString()?.trim()
                        if (!contentStr.isNullOrBlank()) return contentStr
                    }
                } catch (e: Exception) {
                    Log.e("AiAssistant", "Error parseando respuesta de Groq: ${e.message}")
                }
            } else {
                Log.e("AiAssistant", "Groq error HTTP ${connection.responseCode}")
            }
            null
        } catch (e: Exception) {
            Log.e("AiAssistant", "Error en Groq API: ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun fetchGroqVision(prompt: String, jpegBytes: ByteArray, apiKey: String, modelCode: String = "Qwen/Qwen3.8-27B"): String? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("https://api.groq.com/openai/v1/chat/completions")
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $apiKey")
            connection.connectTimeout = 10000
            connection.readTimeout = 15000
            connection.doOutput = true

            val base64Image = android.util.Base64.encodeToString(jpegBytes, android.util.Base64.NO_WRAP)
            val systemMessage = "Eres un asistente de soporte visual rápido. Sé breve, claro y concreto."

            val jsonInputString = """
                {
                  "model": "$modelCode",
                  "temperature": 0.2,
                  "max_tokens": 512,
                  "messages": [
                    {
                      "role": "system",
                      "content": ${com.google.gson.Gson().toJson(systemMessage)}
                    },
                    {
                      "role": "user",
                      "content": [
                        {"type": "text", "text": ${com.google.gson.Gson().toJson(prompt)}},
                        {
                          "type": "image_url",
                          "image_url": {"url": "data:image/jpeg;base64,$base64Image"}
                        }
                      ]
                    }
                  ]
                }
            """.trimIndent()

            Log.i("DEMONITALK_AI", "👁️ [GROQ VISION] Enviando imagen + prompt a Groq ($modelCode)")

            connection.outputStream.use { os ->
                val input = jsonInputString.toByteArray(charset("utf-8"))
                os.write(input, 0, input.size)
            }

            if (connection.responseCode == 200) {
                val responseText = connection.inputStream.use { stream ->
                    stream.bufferedReader().use { it.readText() }
                }.trim()

                val map: Map<*, *>? = com.google.gson.Gson().fromJson(responseText, Map::class.java) as? Map<*, *>
                val choicesList = map?.get("choices") as? List<*>
                if (choicesList != null && choicesList.isNotEmpty()) {
                    val firstChoice = choicesList[0] as? Map<*, *>
                    val messageMap = firstChoice?.get("message") as? Map<*, *>
                    val contentStr = messageMap?.get("content")?.toString()?.trim()
                    if (!contentStr.isNullOrBlank()) return contentStr
                }
            }
            null
        } catch (e: Exception) {
            Log.e("AiAssistant", "Error en Groq Vision API: ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun buildPrompt(prompt: String): String {
        val instructions = repository.getAiInstructions().trim()
        val memory = repository.getAiMemory().trim()
        return buildString {
            appendLine("Eres Demoni, asistente de voz en español. Responde corto, claro y sin emojis.")
            if (instructions.isNotEmpty()) {
                appendLine()
                appendLine("Instrucciones del usuario:")
                appendLine(instructions)
            }
            if (memory.isNotEmpty()) {
                appendLine()
                appendLine("Memoria guardada:")
                appendLine(memory)
            }
            appendLine()
            appendLine("Usuario:")
            append(prompt.trim())
        }
    }

    internal fun fetchPollinationsPost(prompt: String, model: String = "openai"): String? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("https://text.pollinations.ai/")
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
            connection.connectTimeout = 8000
            connection.readTimeout = 10000
            connection.doOutput = true

            val instructions = repository.getAiInstructions().trim()
            val systemMessage = if (instructions.isNotEmpty()) {
                "Eres Demoni, asistente de voz en español. Sigue estas reglas del usuario: $instructions. REGLAS: Respuestas cortas en máximo 2 frases, SIN EMOJIS, SIN PUNTOS SUSPENSIVOS."
            } else {
                "Eres Demoni, asistente de voz en español. Responde directo con ingenio y corto en máximo 2 frases. REGLAS: SIN EMOJIS, SIN PUNTOS SUSPENSIVOS."
            }

            val escapedPrompt = com.google.gson.Gson().toJson(prompt)
            val escapedSystem = com.google.gson.Gson().toJson(systemMessage)
            val jsonInputString = """
                {
                  "model": "$model",
                  "messages": [
                    {"role": "system", "content": $escapedSystem},
                    {"role": "user", "content": $escapedPrompt}
                  ]
                }
            """.trimIndent()

            connection.outputStream.use { os ->
                val input = jsonInputString.toByteArray(charset("utf-8"))
                os.write(input, 0, input.size)
            }

            val responseCode = connection.responseCode
            if (responseCode == 200) {
                var responseText = connection.inputStream.use { stream ->
                    stream.bufferedReader().use { it.readText() }
                }.trim()

                if (responseText.isNotEmpty()) {
                    // Si la respuesta viene en formato JSON, la parseamos
                    if (responseText.startsWith("{")) {
                        try {
                            val map = com.google.gson.Gson().fromJson(responseText, Map::class.java)
                            val choices = map["choices"] as? List<*>
                            if (!choices.isNullOrEmpty()) {
                                val choice = choices[0] as? Map<*, *>
                                val message = choice?.get("message") as? Map<*, *>
                                val content = (message?.get("content") as? String)?.trim()
                                if (!content.isNullOrBlank()) return content
                            }
                        } catch (e: Exception) {
                            Log.e("AiAssistant", "Error parsing POST JSON ($model): ${e.message}")
                        }
                    }

                    // Si viene como texto plano rodeado de comillas, se las quitamos para evitar basura en el TTS
                    if (responseText.startsWith("\"") && responseText.endsWith("\"") && responseText.length >= 2) {
                        responseText = responseText.substring(1, responseText.length - 1).trim()
                    }

                    // Normalizamos saltos de línea y escapados
                    responseText = responseText.replace("\\n", " ").replace("\\\"", "\"").trim()

                    if (responseText.isNotEmpty()) {
                        return responseText
                    }
                }
            } else {
                try {
                    connection.errorStream?.use { it.readBytes() }
                } catch (_: Exception) {}
            }
            null
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun fetchGeminiAi(prompt: String, apiKey: String, modelCode: String = "gemini-1.5-flash"): String? {
        var connection: HttpURLConnection? = null
        return try {
            val isAssistantMode = repository.getAiModeType() == "ASSISTANT"

            val instructions = repository.getAiInstructions().trim()
            val systemMessage = if (isAssistantMode) {
                """Eres el motor de comandos de un asistente de accesibilidad para Android. Tu ÚNICA función es convertir la orden del usuario en un objeto JSON válido con una lista de pasos secuenciales. NO escribas explicaciones, saludos ni bloques markdown. Devuelve SOLO el JSON puro.
Acciones permitidas: "open_app" (requiere "target" ej. "github", "whatsapp", "reloj"), "play_youtube" (requiere "text" o "target"), "create_note" (requiere "text"), "tap_item" (requiere "target" ej. "notificaciones", "first_chat", "send_button" o texto visible), "input_text" (requiere "text"), "set_alarm" (requiere "text" ej. "08:45"), "set_brightness" (requiere "target" "up"/"down"/"max"/"min"), "set_volume" (requiere "target"), "search_web" (requiere "text"), "send", "back", "home", "recents", "scroll_up", "scroll_down", "unknown".

Ejemplo 1: "abre github y abre notificaciones" -> {"intent": "github_notif", "steps": [{"action": "open_app", "target": "github"}, {"action": "tap_item", "target": "notificaciones"}], "reply": "Abriendo GitHub y notificaciones."}
Ejemplo 2: "pon una alarma a las 8 y 45" -> {"intent": "alarma", "steps": [{"action": "set_alarm", "text": "08:45"}], "reply": "Alarma programada a las 8 y 45."}
Ejemplo 3: "escríbele al primer chat de whatsapp que voy para allá" -> {"intent": "enviar_mensaje", "steps": [{"action": "open_app", "target": "whatsapp"}, {"action": "tap_item", "target": "first_chat"}, {"action": "input_text", "text": "Voy para allá"}, {"action": "send"}], "reply": "Enviando mensaje."}

Formato obligatorio: {"intent": "resumen", "steps": [{"action": "...", "target": "...", "text": "..."}], "reply": "Confirmación corta para TTS"}""".trimIndent()
            } else if (instructions.isNotEmpty()) {
                "Eres Demoni, asistente de voz en español. Sigue estas reglas del usuario: $instructions. Respuestas cortas en máximo 2 frases, SIN EMOJIS, SIN PUNTOS SUSPENSIVOS."
            } else {
                "Eres Demoni, asistente de voz en español. Responde directo con ingenio y corto en máximo 2 frases. REGLAS: SIN EMOJIS, SIN PUNTOS SUSPENSIVOS."
            }

            val escapedSystem = com.google.gson.Gson().toJson(systemMessage)
            val escapedPrompt = com.google.gson.Gson().toJson(prompt)

            val jsonInputString = if (isAssistantMode) {
                """
                {
                  "system_instruction": {
                    "parts": {
                      "text": $escapedSystem
                    }
                  },
                  "contents": [
                    {
                      "parts": [
                        {"text": $escapedPrompt}
                      ]
                    }
                  ],
                  "generationConfig": {
                    "temperature": 0.0,
                    "responseMimeType": "application/json"
                  }
                }
                """.trimIndent()
            } else {
                """
                {
                  "system_instruction": {
                    "parts": {
                      "text": $escapedSystem
                    }
                  },
                  "contents": [
                    {
                      "parts": [
                        {"text": $escapedPrompt}
                      ]
                    }
                  ],
                  "generationConfig": {
                    "temperature": 0.7
                  }
                }
                """.trimIndent()
            }

            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelCode:generateContent?key=$apiKey")
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.connectTimeout = 8000
            connection.readTimeout = 10000
            connection.doOutput = true

            Log.i("DEMONITALK_AI", "📤 [DEMONITALK_AI] Payload enviado a Gemini ($modelCode):\n$jsonInputString")

            connection.outputStream.use { os ->
                val input = jsonInputString.toByteArray(charset("utf-8"))
                os.write(input, 0, input.size)
            }

            if (connection.responseCode == 200) {
                val responseText = connection.inputStream.use { stream ->
                    stream.bufferedReader().use { it.readText() }
                }.trim()

                Log.i("DEMONITALK_AI", "📥 [DEMONITALK_AI] Respuesta cruda recibida de Gemini:\n$responseText")

                val map: Map<*, *>? = com.google.gson.Gson().fromJson(responseText, Map::class.java) as? Map<*, *>
                val candidates = map?.get("candidates") as? List<*>
                if (!candidates.isNullOrEmpty()) {
                    val candidate = candidates[0] as? Map<*, *>
                    val contentMap = candidate?.get("content") as? Map<*, *>
                    val partsList = contentMap?.get("parts") as? List<*>
                    if (!partsList.isNullOrEmpty()) {
                        val partMap = partsList[0] as? Map<*, *>
                        val text = partMap?.get("text")?.toString()?.trim()
                        if (!text.isNullOrBlank()) return text
                    }
                }
            }
            null
        } catch (e: Exception) {
            Log.e("AiAssistant", "Error en Gemini API: ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun fetchPollinationsGet(prompt: String, model: String = "openai"): String? {
        var connection: HttpURLConnection? = null
        return try {
            val systemPrompt = "Eres Demoni, asistente de voz en español. Responde en máximo 2 frases. REGLAS: SIN EMOJIS, SIN PUNTOS SUSPENSIVOS."
            val encodedPrompt = URLEncoder.encode(prompt, "UTF-8")
            val encodedSystem = URLEncoder.encode(systemPrompt, "UTF-8")
            val urlString = "https://text.pollinations.ai/$encodedPrompt?system=$encodedSystem&model=$model"

            val url = URL(urlString)
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 8000
            connection.readTimeout = 10000

            if (connection.responseCode == 200) {
                val responseText = connection.inputStream.use { stream ->
                    stream.bufferedReader().use { it.readText() }
                }.trim()

                if (responseText.isNotEmpty()) {
                    if (responseText.startsWith("{")) {
                        try {
                            val map = com.google.gson.Gson().fromJson(responseText, Map::class.java)
                            val choices = map["choices"] as? List<*>
                            if (!choices.isNullOrEmpty()) {
                                val choice = choices[0] as? Map<*, *>
                                val message = choice?.get("message") as? Map<*, *>
                                val content = (message?.get("content") as? String)?.trim()
                                if (!content.isNullOrBlank()) return content
                            }
                        } catch (_: Exception) {}
                    }
                    return responseText
                }
            } else {
                try {
                    connection.errorStream?.use { it.readBytes() }
                } catch (_: Exception) {}
            }
            null
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun parseAssistantJsonResponse(jsonString: String): CommandResponse {
        var cleanJson = jsonString.trim()
        if (cleanJson.startsWith("```json")) {
            cleanJson = cleanJson.removePrefix("```json").removeSuffix("```").trim()
        } else if (cleanJson.startsWith("```")) {
            cleanJson = cleanJson.removePrefix("```").removeSuffix("```").trim()
        }

        val allowedActions = setOf(
            "open_app", "tap_item", "input_text", "send", "back", "home",
            "recents", "scroll_up", "scroll_down", "play_youtube", "create_note",
            "play_local_music", "open_playlist", "search_web", "set_alarm",
            "set_brightness", "set_volume", "paste", "paste_clipboard", "pegar", "unknown"
        )

        return try {
            val map: Map<*, *>? = com.google.gson.Gson().fromJson(cleanJson, Map::class.java) as? Map<*, *>
            val intent = map?.get("intent")?.toString() ?: "sequence"
            val reply = map?.get("reply")?.toString() ?: ""
            val rawSteps = map?.get("steps") as? List<*>
            val validSteps = mutableListOf<CommandStep>()

            if (rawSteps != null) {
                for (item in rawSteps) {
                    val stepObj = item as? Map<*, *> ?: continue
                    val action = stepObj["action"]?.toString()?.lowercase()?.trim() ?: "unknown"
                    if (allowedActions.contains(action) && action != "unknown") {
                        val target = stepObj["target"]?.toString()?.trim()
                        val text = stepObj["text"]?.toString()?.trim()
                        validSteps.add(CommandStep(action = action, target = target, text = text))
                    }
                }
            }

            CommandResponse(intent = intent, steps = validSteps, reply = reply)
        } catch (e: Exception) {
            Log.e("AiAssistant", "Error parseando JSON de asistente: ${e.message}")
            CommandResponse(intent = "error", steps = emptyList(), reply = "No pude estructurar la secuencia de comandos.")
        }
    }
}
