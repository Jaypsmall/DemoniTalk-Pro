package com.jaylizapp.demonitalk_pro

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import java.util.Locale
import androidx.core.net.toUri

class AccessibilityController(
    private val context: Context
) {

    companion object {
        private const val TAG = "AccessibilityController"
    }

    fun executeStepSequence(steps: List<CommandStep>, stepDelayMs: Long = 800L): Boolean {
        if (steps.isEmpty()) return false

        for ((index, step) in steps.withIndex()) {
            if (index > 0) {
                try {
                    Thread.sleep(stepDelayMs)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return false
                }
            }

            Log.d(TAG, "Ejecutando paso ${index + 1}/${steps.size}: action=${step.action}, target=${step.target}, text=${step.text}")

            val success = when (step.action) {
                "open_app" -> {
                    val target = step.target ?: ""
                    if (target.isNotBlank()) execute("open_app:$target") else false
                }
                "tap_item" -> {
                    val target = step.target ?: ""
                    when {
                        target == "first_chat" || target == "primer_chat" -> execute("click_first_chat")
                        target == "send_button" || target == "send" || target == "enviar" -> execute("click_send")
                        target.isNotBlank() -> execute("click_text:$target")
                        else -> false
                    }
                }
                "input_text" -> {
                    val textToInput = step.text ?: ""
                    if (textToInput.isNotBlank()) execute("type:$textToInput") else false
                }
                "search_web" -> {
                    val query = step.text ?: step.target ?: ""
                    if (query.isNotBlank()) execute("search_web:$query") else false
                }
                "set_alarm" -> {
                    val time = step.text ?: step.target ?: ""
                    if (time.isNotBlank()) setAlarm(time) else false
                }
                "set_timer" -> {
                    val duration = step.text ?: step.target ?: "5 minutos"
                    setTimer(duration)
                }
                "set_brightness" -> {
                    val mode = step.target ?: step.text ?: "up"
                    setBrightnessLevel(mode)
                }
                "set_volume" -> {
                    val mode = step.target ?: step.text ?: "up"
                    setVolumeLevel(mode)
                }
                "send" -> execute("click_send")
                "back" -> execute("global_back")
                "home" -> execute("global_home")
                "recents" -> execute("global_recents")
                "scroll_up" -> execute("scroll_up")
                "scroll_down" -> execute("scroll_down")
                "play_youtube" -> {
                    val query = step.text ?: step.target ?: ""
                    if (query.isNotBlank()) playYouTube(query) else launchAppByName("youtube")
                }
                "create_note" -> {
                    val content = step.text ?: step.target ?: ""
                    createNote(content)
                }
                "play_local_music" -> {
                    val query = step.text ?: step.target ?: ""
                    playLocalMusic(query)
                }
                "open_playlist" -> {
                    launchAppByName("musica") || launchAppByName("spotify") || launchAppByName("music")
                }
                "paste", "paste_clipboard", "pegar" -> pasteClipboard()
                else -> false
            }

            if (!success) {
                Log.w(TAG, "Falló la ejecución del paso ${index + 1}: ${step.action}")
            }
        }
        return true
    }

    fun execute(action: String): Boolean {
        val cleanAction = action.trim()

        if (cleanAction.isEmpty()) {
            return false
        }

        Log.d(TAG, "Ejecutando acción: $cleanAction")

        if (cleanAction.startsWith("open_app:")) {
            val appName = cleanAction.removePrefix("open_app:").trim()
            if (appName.isEmpty()) return false
            return launchAppByName(appName)
        }

        if (isPackageName(cleanAction)) {
            return launchPackage(cleanAction)
        }

        val service = DemoniAccessibilityService.instance

        if (service == null) {
            Log.w(TAG, "AccessibilityService no está activo para: $cleanAction. Intentando lanzamiento directo.")
            return false
        }

        return try {
            when {
                cleanAction.startsWith("type:") -> {
                    val text = cleanAction.removePrefix("type:").trim()
                    if (text.isEmpty()) return false
                    Log.d(TAG, "Escribiendo texto: $text")
                    service.typeText(text)
                }

                cleanAction == "click_send" -> service.clickSendButton()
                cleanAction == "global_back" -> service.performBack()
                cleanAction == "global_home" -> service.performHome()
                cleanAction == "global_recents" -> service.performRecents()
                cleanAction == "click_first_chat" -> service.clickFirstConversation()

                cleanAction.startsWith("click_text:") -> {
                    val targetText = cleanAction.removePrefix("click_text:").trim()
                    if (targetText.isEmpty()) false else service.clickText(targetText)
                }

                cleanAction.startsWith("click_number:") -> {
                    val number = cleanAction.removePrefix("click_number:").trim()
                    if (number.isEmpty()) false else service.clickNumber(number)
                }

                cleanAction.startsWith("search_web:") -> {
                    val query = cleanAction.removePrefix("search_web:").trim()
                    if (query.isEmpty()) false else searchWeb(query)
                }

                cleanAction.startsWith("set_alarm:") -> {
                    val time = cleanAction.removePrefix("set_alarm:").trim()
                    if (time.isEmpty()) false else setAlarm(time)
                }

                cleanAction.startsWith("set_timer:") -> {
                    val duration = cleanAction.removePrefix("set_timer:").trim()
                    if (duration.isEmpty()) false else setTimer(duration)
                }

                cleanAction.startsWith("set_brightness:") -> {
                    val mode = cleanAction.removePrefix("set_brightness:").trim()
                    setBrightnessLevel(mode)
                }

                cleanAction.startsWith("set_volume:") -> {
                    val mode = cleanAction.removePrefix("set_volume:").trim()
                    setVolumeLevel(mode)
                }

                cleanAction.startsWith("play_music:") -> {
                    val query = cleanAction.removePrefix("play_music:").trim()
                    if (query.isEmpty()) false else playMusic(query)
                }

                cleanAction == "media_next" -> sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
                cleanAction == "media_previous" -> sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                cleanAction == "media_pause" -> sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE)
                cleanAction == "media_play" -> sendMediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY)
                cleanAction == "show_grid" -> { service.showGrid(); true }
                cleanAction == "show_numbers" -> { service.showNumbers(); true }
                cleanAction == "hide_overlays" -> { service.hideOverlays(); true }
                cleanAction == "scroll_up" -> service.scrollUp()
                cleanAction == "scroll_down" -> service.scrollDown()
                cleanAction == "paste" || cleanAction == "paste_clipboard" || cleanAction == "pegar" -> pasteClipboard()

                else -> {
                    Log.w(TAG, "Acción no soportada: $cleanAction")
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error ejecutando acción de accesibilidad: $cleanAction", e)
            false
        }
    }

    private fun launchAppByName(name: String): Boolean {
        val searchName = name.trim().lowercase(Locale.getDefault())
        if (searchName.isEmpty()) return false

        val settingsIntents = mapOf<String, String>(
            "bateria" to android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS,
            "batería" to android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS,
            "wifi" to android.provider.Settings.ACTION_WIFI_SETTINGS,
            "wi-fi" to android.provider.Settings.ACTION_WIFI_SETTINGS,
            "bluetooth" to android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,
            "pantalla" to android.provider.Settings.ACTION_DISPLAY_SETTINGS,
            "sonido" to android.provider.Settings.ACTION_SOUND_SETTINGS,
            "volumen" to android.provider.Settings.ACTION_SOUND_SETTINGS,
            "aplicaciones" to android.provider.Settings.ACTION_APPLICATION_SETTINGS,
            "apps" to android.provider.Settings.ACTION_APPLICATION_SETTINGS,
            "almacenamiento" to android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
            "ubicacion" to android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS,
            "gps" to android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS
        )

        val settingsAction = settingsIntents[searchName]
        if (settingsAction != null) {
            try {
                val intent = Intent(settingsAction).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                Log.d(TAG, "Ajustes específicos abiertos: $searchName")
                return true
            } catch (_: Exception) {}
        }

        val knownPackages = mapOf<String, String>(
            "whatsapp" to "com.whatsapp",
            "wasap" to "com.whatsapp",
            "wasat" to "com.whatsapp",
            "guatsap" to "com.whatsapp",
            "guasa" to "com.whatsapp",
            "camara" to "com.android.camera",
            "camera" to "com.android.camera",
            "ajustes" to "com.android.settings",
            "configuracion" to "com.android.settings",
            "settings" to "com.android.settings",
            "youtube" to "com.google.android.youtube",
            "instagram" to "com.instagram.android",
            "facebook" to "com.facebook.katana",
            "tiktok" to "com.zhiliaoapp.musically",
            "spotify" to "com.spotify.music",
            "telegram" to "org.telegram.messenger",
            "calculadora" to "com.google.android.calculator",
            "galeria" to "com.google.android.apps.photos",
            "chrome" to "com.android.chrome",
            "navegador" to "com.android.chrome",
            "internet" to "com.android.chrome",
            "reloj" to "com.google.android.deskclock",
            "alarma" to "com.google.android.deskclock",
            "mapas" to "com.google.android.apps.maps",
            "maps" to "com.google.android.apps.maps",
            "notas" to "com.google.android.keep",
            "keep" to "com.google.android.keep",
            "notes" to "com.google.android.keep",
            "github" to "com.github.android",
            "git hub" to "com.github.android",
            "musica" to "com.google.android.apps.youtube.music",
            "music" to "com.google.android.apps.youtube.music"
        )

        val directPackage = knownPackages[searchName]
        if (directPackage != null) {
            val success = launchPackage(directPackage)
            if (success) return true
        }

        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val apps = try {
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        } catch (e: Exception) {
            Log.e(TAG, "Error buscando aplicaciones", e)
            emptyList<android.content.pm.ResolveInfo>()
        }

        val exactMatch = apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().trim().lowercase(Locale.getDefault())
            label == searchName
        }

        val foundApp = exactMatch ?: apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().trim().lowercase(Locale.getDefault())
            label.contains(searchName) || searchName.contains(label)
        }

        if (foundApp != null) {
            val packageName = foundApp.activityInfo.packageName
            return launchPackage(packageName)
        }

        Log.e(TAG, "Aplicación no encontrada: $name")
        return false
    }

    private fun searchWeb(query: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(android.app.SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            try {
                val browserIntent = Intent(Intent.ACTION_VIEW, "https://www.google.com/search?q=$query".toUri())
                browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(browserIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun playMusic(query: String): Boolean {
        return try {
            val intent = Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(android.app.SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun setAlarm(timeStr: String): Boolean {
        var success = false
        try {
            val parsed = parseSpanishTime(timeStr)
            val hour = parsed?.first ?: 8
            val minute = parsed?.second ?: 30

            val intent = Intent(android.provider.AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(android.provider.AlarmClock.EXTRA_HOUR, hour)
                putExtra(android.provider.AlarmClock.EXTRA_MINUTES, minute)
                putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Log.d(TAG, "Alarma programada para las $hour:$minute")
            success = true
        } catch (e: Exception) {
            Log.e(TAG, "Error programando alarma via Intent: ${e.message}")
        }

        if (!success) {
            Log.d(TAG, "Lanzando aplicación de Reloj como alternativa...")
            return launchAppByName("reloj") || launchAppByName("clock")
        }
        return true
    }

    private fun setTimer(timerStr: String): Boolean {
        return try {
            val lower = timerStr.lowercase(Locale.getDefault()).trim()
            val numStr = lower.replace(Regex("[^0-9]"), "").trim()
            val numericValue = numStr.toIntOrNull() ?: parseSpanishNumberWordAll(lower) ?: 5

            val totalSeconds = when {
                lower.contains("segundo") -> numericValue
                lower.contains("hora") -> numericValue * 3600
                else -> numericValue * 60
            }

            val intent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "DemoniTalk Timer")
                putExtra(android.provider.AlarmClock.EXTRA_LENGTH, totalSeconds)
                putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Log.d(TAG, "Temporizador iniciado por $totalSeconds segundos ($numericValue)")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error iniciando temporizador: ${e.message}")
            launchAppByName("reloj") || launchAppByName("clock")
        }
    }

    private fun parseSpanishNumberWordAll(text: String): Int? {
        val wordMap = mapOf(
            "un" to 1, "una" to 1, "uno" to 1,
            "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5,
            "seis" to 6, "siete" to 7, "ocho" to 8, "nueve" to 9, "diez" to 10,
            "once" to 11, "doce" to 12, "trece" to 13, "catorce" to 14, "quince" to 15,
            "dieciseis" to 16, "diecisiete" to 17, "dieciocho" to 18, "diecinueve" to 19,
            "veinte" to 20, "veintiuno" to 21, "veintidos" to 22, "veintitres" to 23, "veinticuatro" to 24,
            "veinticinco" to 25, "veintiseis" to 26, "veintisiete" to 27, "veintiocho" to 28, "veintinueve" to 29,
            "treinta" to 30, "cuarenta" to 40, "cincuenta" to 50, "sesenta" to 60,
            "setenta" to 70, "ochenta" to 80, "noventa" to 90
        )
        val tokens = text.split(Regex("\\s+"))
        for (token in tokens) {
            if (wordMap.containsKey(token)) {
                return wordMap[token]
            }
        }
        return null
    }

    private fun parseSpanishTime(text: String): Pair<Int, Int>? {
        var lower = text.lowercase(Locale.getDefault()).trim()
        val triggerPrefixes = listOf(
            "pon una alarma para las ", "pon una alarma a las ", "pon alarma para las ", "pon alarma a las ",
            "pon una alarma ", "pon alarma ", "alarma a las ", "alarma para las ", "alarma ", "a las ", "para las ", "un alarma a las ", "una alarma a las "
        )
        for (prefix in triggerPrefixes) {
            if (lower.contains(prefix)) {
                lower = lower.substringAfter(prefix).trim()
                break
            }
        }

        var hour = -1
        var minute = 0

        when {
            lower.contains("y media") || lower.contains("y treinta") || lower.contains("y 30") -> {
                minute = 30
                lower = lower.replace("y media", "").replace("y treinta", "").replace("y 30", "").trim()
            }
            lower.contains("y cuarto") || lower.contains("y quince") || lower.contains("y 15") -> {
                minute = 15
                lower = lower.replace("y cuarto", "").replace("y quince", "").replace("y 15", "").trim()
            }
            lower.contains("menos cuarto") -> {
                minute = 45
                lower = lower.replace("menos cuarto", "").trim()
                val h = parseSpanishHourNumber(lower)
                if (h != null) {
                    hour = if (h == 1) 12 else h - 1
                }
            }
            lower.contains(":") -> {
                val parts = lower.split(":")
                hour = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: -1
                minute = parts.getOrNull(1)?.trim()?.take(2)?.toIntOrNull() ?: 0
            }
            else -> {
                if (lower.contains(" y ")) {
                    val parts = lower.split(" y ", limit = 2)
                    hour = parseSpanishHourNumber(parts[0]) ?: -1
                    minute = parseSpanishMinuteWords(parts[1])
                } else {
                    hour = parseSpanishHourNumber(lower) ?: -1
                    minute = 0
                }
            }
        }

        return if (hour in 0..23 && minute in 0..59) Pair(hour, minute) else null
    }

    private fun parseSpanishMinuteWords(text: String): Int {
        val clean = text.trim()
        if (clean.toIntOrNull() != null) return clean.toInt()

        var total = 0
        val tokens = clean.split(Regex("\\s+"))
        for (token in tokens) {
            when (token) {
                "cinco" -> total += 5
                "diez" -> total += 10
                "quince" -> total += 15
                "veinte" -> total += 20
                "veinticinco" -> total += 25
                "treinta" -> total += 30
                "cuarenta" -> total += 40
                "cincuenta" -> total += 50
                "media" -> total += 30
                "cuarto" -> total += 15
            }
        }
        return if (total in 0..59) total else 0
    }

    private fun parseSpanishHourNumber(text: String): Int? {
        val word = text.trim().split(Regex("\\s+")).firstOrNull() ?: return null
        val numberMap = mapOf(
            "una" to 1, "uno" to 1, "1" to 1,
            "dos" to 2, "2" to 2,
            "tres" to 3, "3" to 3,
            "cuatro" to 4, "4" to 4,
            "cinco" to 5, "5" to 5,
            "seis" to 6, "6" to 6,
            "siete" to 7, "7" to 7,
            "ocho" to 8, "8" to 8,
            "nueve" to 9, "9" to 9,
            "diez" to 10, "10" to 10,
            "once" to 11, "11" to 11,
            "doce" to 12, "12" to 12
        )
        return numberMap[word] ?: word.toIntOrNull()
    }

    private fun setBrightnessLevel(mode: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !android.provider.Settings.System.canWrite(context)) {
            try {
                val intent = Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${context.packageName}".toUri()).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                Log.w(TAG, "Se requiere permiso WRITE_SETTINGS para cambiar el brillo. Abriendo ajustes del sistema...")
            } catch (e: Exception) {
                Log.e(TAG, "Error abriendo ajustes de WRITE_SETTINGS: ${e.message}")
            }
        }

        val currentVal = try {
            android.provider.Settings.System.getInt(context.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS)
        } catch (_: Exception) {
            128
        }

        val targetVal = when (mode.lowercase()) {
            "max", "máximo", "maximo" -> 255
            "min", "mínimo", "minimo" -> 15
            "down", "bajar", "baja" -> (currentVal - 55).coerceIn(10, 255)
            "up", "subir", "sube" -> (currentVal + 55).coerceIn(10, 255)
            else -> (currentVal - 55).coerceIn(10, 255)
        }

        if (ShellUtils.isRootAvailable()) {
            ShellUtils.executeCommand("settings put system screen_brightness_mode 0")
            ShellUtils.executeCommand("settings put system screen_brightness $targetVal")
            Log.d(TAG, "Brillo cambiado vía Root a $targetVal")
            return true
        }

        return try {
            android.provider.Settings.System.putInt(
                context.contentResolver,
                android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE,
                android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            android.provider.Settings.System.putInt(
                context.contentResolver,
                android.provider.Settings.System.SCREEN_BRIGHTNESS,
                targetVal
            )
            Log.d(TAG, "Brillo cambiado vía System Settings a $targetVal")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error cambiando brillo en System Settings: ${e.message}")
            false
        }
    }

    private fun setVolumeLevel(mode: String): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        return try {
            when (mode.lowercase()) {
                "up", "subir", "sube" -> audioManager.adjustStreamVolume(
                    android.media.AudioManager.STREAM_MUSIC,
                    android.media.AudioManager.ADJUST_RAISE,
                    android.media.AudioManager.FLAG_SHOW_UI
                )
                "down", "bajar", "baja" -> audioManager.adjustStreamVolume(
                    android.media.AudioManager.STREAM_MUSIC,
                    android.media.AudioManager.ADJUST_LOWER,
                    android.media.AudioManager.FLAG_SHOW_UI
                )
                "max", "máximo", "maximo" -> audioManager.setStreamVolume(
                    android.media.AudioManager.STREAM_MUSIC,
                    audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC),
                    android.media.AudioManager.FLAG_SHOW_UI
                )
                "mute", "silencio" -> audioManager.setStreamVolume(
                    android.media.AudioManager.STREAM_MUSIC,
                    0,
                    android.media.AudioManager.FLAG_SHOW_UI
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun playYouTube(query: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, "https://www.youtube.com/results?search_query=$query".toUri()).apply {
                setPackage("com.google.android.youtube")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            try {
                val webIntent = Intent(Intent.ACTION_VIEW, "https://www.youtube.com/results?search_query=$query".toUri()).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
                true
            } catch (_: Exception) {
                launchAppByName("youtube")
            }
        }
    }

    private fun createNote(content: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, content)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            intent.setDataAndType(null as android.net.Uri?, "text/plain")
            val chooser = Intent.createChooser(intent, "Crear nota").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            launchAppByName("keep") || launchAppByName("notes") || launchAppByName("notas")
        }
    }

    private fun playLocalMusic(query: String): Boolean {
        return try {
            val intent = Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(android.app.SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            try {
                val intent = Intent(Intent.ACTION_VIEW)
                intent.setDataAndType(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "audio/*")
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } catch (_: Exception) {
                launchAppByName("musica") || launchAppByName("music") || launchAppByName("spotify")
            }
        }
    }

    private fun pasteClipboard(): Boolean {
        val service = DemoniAccessibilityService.instance
        if (service == null) {
            Log.w(TAG, "DemoniAccessibilityService no está activo para pegar.")
            if (ShellUtils.isRootAvailable()) {
                ShellUtils.executeCommand("input keyevent 279")
                return true
            }
            return false
        }
        return service.pasteClipboardProxy()
    }

    private fun sendMediaKey(keyCode: Int): Boolean {
        if (ShellUtils.isRootAvailable()) {
            ShellUtils.executeCommand("input keyevent $keyCode")
            if (keyCode == android.view.KeyEvent.KEYCODE_MEDIA_PLAY) {
                ShellUtils.executeCommand("am broadcast -a android.intent.action.MEDIA_BUTTON --ei android.intent.extra.KEY_EVENT $keyCode")
                ShellUtils.executeCommand("input keyevent 85") 
            }
            return true
        }

        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val event = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode)
            audioManager.dispatchMediaKeyEvent(event)
            val eventUp = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode)
            audioManager.dispatchMediaKeyEvent(eventUp)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun launchPackage(packageName: String): Boolean {
        val pm = context.packageManager
        val intent = try {
            pm.getLaunchIntentForPackage(packageName)
        } catch (e: Exception) {
            Log.e(TAG, "Error obteniendo LaunchIntent para $packageName", e)
            null
        }

        if (intent == null) {
            Log.e(TAG, "No existe LaunchIntent para: $packageName")
            return false
        }

        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(intent)
            Log.d(TAG, "Aplicación lanzada exitosamente: $packageName")
            true
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo lanzar $packageName", e)
            false
        }
    }

    private fun isPackageName(value: String): Boolean {
        return value.matches(Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$"))
    }
}
