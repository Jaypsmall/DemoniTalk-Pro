import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import 'conversador_gordo.dart';
import 'demoni_avatar_widget.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const DemoniTalkApp());
}

class DemoniTalkApp extends StatefulWidget {
  const DemoniTalkApp({super.key});

  @override
  State<DemoniTalkApp> createState() => _DemoniTalkAppState();
}

class _DemoniTalkAppState extends State<DemoniTalkApp> {
  bool _isDarkMode = true;

  @override
  void initState() {
    super.initState();
    _loadTheme();
  }

  Future<void> _loadTheme() async {
    final settings = await NativeBridge.getSystemSettings();
    setState(() {
      _isDarkMode = settings['isDarkMode'] as bool? ?? true;
    });
  }

  void _toggleTheme(bool dark) {
    setState(() {
      _isDarkMode = dark;
    });
    NativeBridge.saveSystemSettings(isDarkMode: dark);
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'DemoniTalk Pro',
      debugShowCheckedModeBanner: false,
      theme: _isDarkMode ? _darkTheme : _lightTheme,
      home: CommandScreen(
        isDarkMode: _isDarkMode,
        onThemeToggle: _toggleTheme,
      ),
    );
  }

  static const Color hellRed = Color(0xFFFF0600);
  static const Color brimstoneYellow = Color(0xFFFFD600);
  static const Color demoniPurple = Color(0xFF8A2BE2);
  static const Color obsidian = Color(0xFF121212);
  static const Color ashGrey = Color(0xFFB0BEC5);

  static final ThemeData _darkTheme = ThemeData(
    useMaterial3: true,
    brightness: Brightness.dark,
    scaffoldBackgroundColor: obsidian,
    appBarTheme: const AppBarTheme(
      scrolledUnderElevation: 0.0,
      surfaceTintColor: Colors.transparent,
      backgroundColor: obsidian,
    ),
    colorScheme: const ColorScheme.dark(
      primary: hellRed,
      secondary: brimstoneYellow,
      tertiary: demoniPurple,
      surface: Color(0xFF1E1E1E),
    ),
  );

  static final ThemeData _lightTheme = ThemeData(
    useMaterial3: true,
    brightness: Brightness.light,
    scaffoldBackgroundColor: const Color(0xFFE2E8F0),
    appBarTheme: const AppBarTheme(
      scrolledUnderElevation: 0.0,
      surfaceTintColor: Colors.transparent,
      backgroundColor: Color(0xFFE2E8F0),
    ),
    colorScheme: const ColorScheme.light(
      primary: hellRed,
      secondary: brimstoneYellow,
      tertiary: demoniPurple,
      surface: Color(0xFFF1F5F9),
    ),
  );
}

class NativeBridge {
  static const platform = MethodChannel('com.jaylizapp.demonitalk_pro/channel');

  static Future<bool> checkAndRequestAudioPermission() async {
    try {
      final bool result = await platform.invokeMethod('checkAndRequestAudioPermission');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> hasAudioPermission() async {
    try {
      final bool result = await platform.invokeMethod('hasAudioPermission');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> startFloatingService() async {
    try {
      final bool result = await platform.invokeMethod('startFloatingService');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> stopFloatingService() async {
    try {
      final bool result = await platform.invokeMethod('stopFloatingService');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> sendControlIntent(String action) async {
    try {
      final bool result = await platform.invokeMethod('sendControlIntent', {'action': action});
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> isAccessibilityEnabled() async {
    try {
      final bool result = await platform.invokeMethod('isAccessibilityEnabled');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> openAccessibilitySettings() async {
    try {
      final bool result = await platform.invokeMethod('openAccessibilitySettings');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> canDrawOverlays() async {
    try {
      final bool result = await platform.invokeMethod('canDrawOverlays');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> openOverlaySettings() async {
    try {
      final bool result = await platform.invokeMethod('openOverlaySettings');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> requestRoot() async {
    try {
      final bool result = await platform.invokeMethod('requestRoot');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<List<Map<String, dynamic>>> getCommands() async {
    try {
      final List<dynamic> raw = await platform.invokeMethod('getCommands');
      return raw.map((e) => Map<String, dynamic>.from(e as Map)).toList();
    } catch (_) {
      return [];
    }
  }

  static Future<bool> saveCommands(List<Map<String, dynamic>> commands) async {
    try {
      final bool result = await platform.invokeMethod('saveCommands', {'commands': commands});
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<Map<String, dynamic>> getAiSettings() async {
    try {
      final Map raw = await platform.invokeMethod('getAiSettings');
      return Map<String, dynamic>.from(raw);
    } catch (_) {
      return {
        'aiEnabled': true,
        'instructions': '',
        'memory': '',
        'groqApiKey': '',
        'geminiApiKey': '',
        'geminiModel': 'gemini-1.5-flash',
        'aiModel': 'groq-qwen-27b',
        'groqCustomModel': 'qwen/qwen3.8-27b',
        'aiModeType': 'CHAT'
      };
    }
  }

  static Future<bool> saveAiSettings({
    required bool aiEnabled,
    required String instructions,
    required String memory,
    String groqApiKey = '',
    String geminiApiKey = '',
    String geminiModel = 'gemini-1.5-flash',
    String aiModel = 'groq-qwen-27b',
    String groqCustomModel = '',
    String aiModeType = 'CHAT',
  }) async {
    try {
      final bool result = await platform.invokeMethod('saveAiSettings', {
        'aiEnabled': aiEnabled,
        'instructions': instructions,
        'memory': memory,
        'groqApiKey': groqApiKey,
        'geminiApiKey': geminiApiKey,
        'geminiModel': geminiModel,
        'aiModel': aiModel,
        'groqCustomModel': groqCustomModel,
        'aiModeType': aiModeType,
      });
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> downloadVoskModel() async {
    try {
      final bool result = await platform.invokeMethod('downloadVoskModel');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<Map<String, dynamic>> getSystemSettings() async {
    try {
      final Map raw = await platform.invokeMethod('getSystemSettings');
      return Map<String, dynamic>.from(raw);
    } catch (_) {
      return {'executionMode': 'HYBRID', 'speechEngine': 'VOSK', 'exportPath': '', 'isDarkMode': true};
    }
  }

  static Future<bool> saveSystemSettings({
    String? executionMode,
    String? speechEngine,
    String? exportPath,
    bool? isDarkMode,
  }) async {
    try {
      final current = await getSystemSettings();
      final bool result = await platform.invokeMethod('saveSystemSettings', {
        'executionMode': executionMode ?? current['executionMode'] ?? 'HYBRID',
        'speechEngine': speechEngine ?? current['speechEngine'] ?? 'VOSK',
        'exportPath': exportPath ?? current['exportPath'] ?? '',
        'isDarkMode': isDarkMode ?? current['isDarkMode'] ?? true,
      });
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> clearCache() async {
    try {
      final bool result = await platform.invokeMethod('clearCache');
      return result;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> isSecretRequested() async {
    try {
      final bool? result = await platform.invokeMethod<bool>('isSecretRequested');
      return result ?? false;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> speakText(String text) async {
    try {
      final bool? result = await platform.invokeMethod<bool>('speakText', {'text': text});
      return result ?? false;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> saveSecretMode(bool active) async {
    try {
      final bool? result = await platform.invokeMethod<bool>('saveSecretMode', {'active': active});
      return result ?? false;
    } catch (_) {
      return false;
    }
  }

  static Future<String?> pickJsonFile() async {
    return platform.invokeMethod<String>('pickJsonFile');
  }

  static Future<bool> saveJsonFile(String content, String fileName) async {
    final bool? saved = await platform.invokeMethod<bool>('saveJsonFile', {
      'content': content,
      'fileName': fileName,
    });
    return saved ?? false;
  }
}

class CommandScreen extends StatefulWidget {
  final bool isDarkMode;
  final ValueChanged<bool> onThemeToggle;

  const CommandScreen({
    super.key,
    required this.isDarkMode,
    required this.onThemeToggle,
  });

  @override
  State<CommandScreen> createState() => _CommandScreenState();
}

class _CommandScreenState extends State<CommandScreen> {
  List<Map<String, dynamic>> _commands = [];
  bool _isEnglish = false;
  String _searchFilter = '';
  bool _isSecretMode = false;
  int _titleTapCount = 0;

  final ConversadorGordo _conversador = ConversadorGordo();
  int _demonAvatarState = 0;

  void _setSecretMode(bool active) {
    setState(() {
      _isSecretMode = active;
    });
    NativeBridge.saveSecretMode(active);
  }

  void _updateDemonMood(String reply) {
    int mood = 0;
    final lowerReply = reply.toLowerCase();
    if (lowerReply.contains('buenas') || lowerReply.contains('hola') || lowerReply.contains('pasa') || lowerReply.contains('dime')) {
      mood = 1; // Saludando (demoni22)
    } else if (lowerReply.contains('código') || lowerReply.contains('bug') || lowerReply.contains('servidor') || lowerReply.contains('programa') || lowerReply.contains('kernel')) {
      mood = 2; // Tramando algo (demoni33)
    } else if (lowerReply.contains('ostras') || lowerReply.contains('no me entero') || lowerReply.contains('recovecos') || lowerReply.contains('cuadros')) {
      mood = 3; // No sabe nada (demoni44)
    } else {
      mood = 0; // Normal (demoni11)
    }
    setState(() {
      _demonAvatarState = mood;
    });
  }

  @override
  void initState() {
    super.initState();
    _reloadCommands();
    _checkSecretRequested();

    NativeBridge.platform.setMethodCallHandler((call) async {
      if (call.method == 'openSecretMode') {
        if (mounted) {
          _setSecretMode(true);
        }
      } else if (call.method == 'onSecretDemonSpeech') {
        final args = Map<String, dynamic>.from(call.arguments as Map);
        final response = args['response']?.toString() ?? '';
        if (mounted && response.isNotEmpty) {
          _updateDemonMood(response);
        }
      }
    });
  }

  Future<void> _checkSecretRequested() async {
    final requested = await NativeBridge.isSecretRequested();
    if (requested && mounted) {
      _setSecretMode(true);
    }
  }

  Future<void> _reloadCommands() async {
    final list = await NativeBridge.getCommands();
    setState(() {
      _commands = list;
    });
  }

  Future<void> _saveAndRefreshCommands(List<Map<String, dynamic>> newCommands) async {
    await NativeBridge.saveCommands(newCommands);
    setState(() {
      _commands = newCommands;
    });
  }

  void _showSnackBar(String text) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(text),
        duration: const Duration(seconds: 2),
        backgroundColor: _DemoniTalkAppState.hellRed,
      ),
    );
  }

  Widget _buildTitle() {
    return GestureDetector(
      onTap: () {
        _titleTapCount++;
        if (_titleTapCount >= 5) {
          _titleTapCount = 0;
          _setSecretMode(!_isSecretMode);
          _showSnackBar(_isSecretMode ? "🔥 PORTAL DEMONÍACO INVOCADO 🔥" : "Portal cerrado");
        }
      },
      child: RichText(
        text: TextSpan(
          style: const TextStyle(
            fontSize: 25,
            fontWeight: FontWeight.w800,
            shadows: [
              Shadow(
                blurRadius: 4.0,
                color: Colors.black45,
                offset: Offset(0, 2),
              ),
            ],
          ),
          children: [
            const TextSpan(
              text: "De",
              style: TextStyle(color: _DemoniTalkAppState.hellRed),
            ),
            const TextSpan(
              text: "moni",
              style: TextStyle(color: _DemoniTalkAppState.brimstoneYellow),
            ),
            TextSpan(
              text: "Talk Pro ",
              style: TextStyle(
                color: widget.isDarkMode ? Colors.white : Colors.black87,
              ),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final filteredCommands = _commands.where((cmd) {
      final action = (cmd['action'] ?? '').toString();
      final trigger = (cmd['trigger'] ?? '').toString().toLowerCase();
      // Ocultar comandos internos, secretos, scroll y silencio de las tarjetas públicas
      const hiddenActions = {'internal_secret_mode', 'scroll_up', 'scroll_down', 'internal_stop'};
      const hiddenTriggers = {
        'pacto secreto', 'invocar demonio', 'modo secreto',
        'sube', 'subir', 'dale parriba', 'scroll arriba',
        'baja', 'bajar', 'scroll abajo', 'baja para abajo',
        'silencio', 'cállate', 'callate', 'desactivar escucha'
      };
      if (hiddenActions.contains(action) || hiddenTriggers.contains(trigger)) {
        return false;
      }
      if (_searchFilter.isEmpty) return true;
      final query = _searchFilter.toLowerCase();
      return trigger.contains(query) || action.toLowerCase().contains(query);
    }).toList();

    return Scaffold(
      appBar: AppBar(
        title: _buildTitle(),
        elevation: 0,
        backgroundColor: Theme.of(context).scaffoldBackgroundColor,
        actions: [
          IconButton(
            icon: Icon(widget.isDarkMode ? Icons.dark_mode : Icons.nights_stay),
            onPressed: () => widget.onThemeToggle(!widget.isDarkMode),
          ),
        ],
        bottom: PreferredSize(
          preferredSize: const Size.fromHeight(3.0),
          child: Container(
            height: 3,
            decoration: const BoxDecoration(
              gradient: LinearGradient(
                colors: [
                  Colors.transparent,
                  _DemoniTalkAppState.hellRed,
                  _DemoniTalkAppState.brimstoneYellow,
                  _DemoniTalkAppState.hellRed,
                  Colors.transparent,
                ],
              ),
            ),
          ),
        ),
      ),
      drawer: _buildDrawer(context),
      floatingActionButton: _isSecretMode
          ? null
          : FloatingActionButton(
              backgroundColor: _DemoniTalkAppState.hellRed,
              foregroundColor: Colors.white,
              elevation: 8,
              onPressed: () => _openAddEditDialog(),
              child: const Icon(Icons.add, size: 28),
            ),
      body: _isSecretMode ? _buildSecretDemonScreen(context) : _buildStandardScreen(filteredCommands),
    );
  }

  Widget _buildStandardScreen(List<Map<String, dynamic>> filteredCommands) {
    return Column(
      children: [
        const SizedBox(height: 8),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 14),
          child: Row(
            children: [
              Expanded(
                child: _buildDemoniButton(
                  text: _isEnglish ? "(ACCESSIBILITY)" : "(ACCESIBILIDAD)",
                  color: _DemoniTalkAppState.demoniPurple,
                  onPressed: () async {
                    final enabled = await NativeBridge.isAccessibilityEnabled();
                    if (!enabled) {
                      _showSnackBar(_isEnglish
                          ? "Enable DemoniTalk in Accessibility"
                          : "Habilita DemoniTalk en Accesibilidad");
                      await NativeBridge.openAccessibilitySettings();
                    } else {
                      _showSnackBar(_isEnglish
                          ? "Accessibility already enabled 😈"
                          : "Accesibilidad ya activada 😈");
                    }
                  },
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 6),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 14),
          child: Row(
            children: [
              Expanded(
                child: _buildDemoniButton(
                  text: _isEnglish ? "START FLOATING" : "INICIAR BOTÓN",
                  color: Theme.of(context).colorScheme.primary,
                  onPressed: () async {
                    final hasMic = await NativeBridge.hasAudioPermission();
                    if (!hasMic) {
                      await NativeBridge.checkAndRequestAudioPermission();
                      if (mounted) {
                        _showSnackBar(_isEnglish
                            ? "Allow microphone access, then tap START again."
                            : "Permite el micrófono y vuelve a pulsar INICIAR.");
                      }
                      return;
                    }
                    final canDraw = await NativeBridge.canDrawOverlays();
                    if (canDraw) {
                      await NativeBridge.startFloatingService();
                      _showSnackBar(_isEnglish
                          ? "Floating button active 😈"
                          : "Botón flotante activo 😈");
                    } else {
                      _showSnackBar(_isEnglish
                          ? "Grant overlay permission"
                          : "Concede el permiso para mostrar sobre otras apps");
                      await NativeBridge.openOverlaySettings();
                    }
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                child: _buildDemoniButton(
                  text: _isEnglish ? "REQUEST ROOT" : "SOLICITAR ROOT",
                  color: Colors.redAccent.shade700,
                  onPressed: () async {
                    _showSnackBar(_isEnglish ? "Checking Root..." : "Verificando Root...");
                    final granted = await NativeBridge.requestRoot();
                    _showSnackBar(granted
                        ? (_isEnglish ? "Root Granted! 😈" : "¡Root Concedido! 😈")
                        : (_isEnglish ? "Root Denied" : "Root Denegado / No disponible"));
                  },
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 8),
        Card(
          margin: const EdgeInsets.symmetric(horizontal: 14, vertical: 4),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
            side: BorderSide(color: _DemoniTalkAppState.hellRed.withValues(alpha: 0.3)),
          ),
          color: widget.isDarkMode ? const Color(0xFF1E1E1E) : Colors.white,
          elevation: 4,
          child: Padding(
            padding: const EdgeInsets.all(12),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  _isEnglish ? "QUICK ACTIONS" : "ACCIONES RÁPIDAS",
                  style: TextStyle(
                    fontSize: 11,
                    fontWeight: FontWeight.bold,
                    color: Theme.of(context).colorScheme.primary,
                    letterSpacing: 1.0,
                  ),
                ),
                const SizedBox(height: 10),
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    _buildControlCircle(_DemoniTalkAppState.brimstoneYellow, () {
                      NativeBridge.sendControlIntent("ACTION_MODE_YELLOW");
                      _showSnackBar("Modo Amarillo Activado");
                    }),
                    _buildControlCircle(Colors.blue, () {
                      NativeBridge.sendControlIntent("ACTION_MODE_BLUE");
                      _showSnackBar("Modo Azul Activado (Vigilancia)");
                    }),
                    _buildControlCircle(Colors.green, () {
                      NativeBridge.sendControlIntent("ACTION_MODE_GREEN");
                      _showSnackBar("Modo Verde Activado (Escucha Continua)");
                    }),
                    _buildControlCircle(_DemoniTalkAppState.hellRed, () {
                      NativeBridge.sendControlIntent("ACTION_MODE_RED");
                      _showSnackBar("Detenido");
                    }),
                  ],
                ),
              ],
            ),
          ),
        ),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 8),
          child: TextField(
            decoration: InputDecoration(
              hintText: _isEnglish ? "Filter commands..." : "Buscar comando...",
              prefixIcon: const Icon(Icons.search, size: 20),
              isDense: true,
              contentPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
              border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
            ),
            onChanged: (val) {
              final cleanVal = val.trim().toLowerCase();
              if (cleanVal == "pacto secreto" || cleanVal == "invocar demonio" || cleanVal == "modo secreto") {
                _setSecretMode(true);
                setState(() {
                  _searchFilter = '';
                });
                _showSnackBar("🔥 PORTAL DEMONÍACO INVOCADO 🔥");
                return;
              }
              setState(() {
                _searchFilter = val;
              });
            },
          ),
        ),
        Expanded(
          child: filteredCommands.isEmpty
              ? Center(
                  child: Text(
                    _isEnglish ? "No commands found." : "No hay comandos registrados.",
                    style: const TextStyle(color: Colors.grey),
                  ),
                )
              : ListView.builder(
                  padding: const EdgeInsets.only(bottom: 80, top: 4),
                  itemCount: filteredCommands.length,
                  itemBuilder: (context, index) {
                    final cmd = filteredCommands[index];
                    return _buildCommandCard(cmd);
                  },
                ),
        ),
      ],
    );
  }

  Widget _buildSecretDemonScreen(BuildContext context) {
    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      child: Column(
        children: [
          Container(
            padding: const EdgeInsets.all(20),
            width: double.infinity,
            decoration: BoxDecoration(
              color: const Color(0xFF0D021A),
              borderRadius: BorderRadius.circular(24),
              border: Border.all(
                color: _DemoniTalkAppState.demoniPurple,
                width: 3,
              ),
              boxShadow: [
                BoxShadow(
                  color: _DemoniTalkAppState.demoniPurple.withValues(alpha: 0.6),
                  blurRadius: 22,
                  spreadRadius: 4,
                ),
                BoxShadow(
                  color: _DemoniTalkAppState.hellRed.withValues(alpha: 0.4),
                  blurRadius: 32,
                  spreadRadius: 1,
                ),
              ],
            ),
            child: Column(
              children: [
                DemoniAvatarWidget(width: 330, height: 330, stateIndex: _demonAvatarState),
                const SizedBox(height: 20),
                const AudioTachometerWidget(),
              ],
            ),
          ),
          const SizedBox(height: 16),
          ElevatedButton.icon(
            style: ElevatedButton.styleFrom(
              backgroundColor: _DemoniTalkAppState.demoniPurple,
              foregroundColor: Colors.white,
              minimumSize: const Size(double.infinity, 50),
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
              elevation: 8,
            ),
            icon: const Icon(Icons.mic, color: _DemoniTalkAppState.brimstoneYellow, size: 24),
            label: const Text(
              "HABLAR AL DEMONIO (ESCUCHA DIRECTA)",
              style: TextStyle(fontWeight: FontWeight.w900, fontSize: 13),
            ),
            onPressed: () {
              NativeBridge.sendControlIntent("ACTION_MODE_YELLOW");
              _showSnackBar("Escuchando al Amo 😈");
            },
          ),
          const SizedBox(height: 16),
          OutlinedButton.icon(
            style: OutlinedButton.styleFrom(
              foregroundColor: _DemoniTalkAppState.hellRed,
              side: const BorderSide(color: _DemoniTalkAppState.hellRed, width: 2),
              padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 12),
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
            ),
            icon: const Icon(Icons.close),
            label: const Text(
              "CERRAR PORTAL (VOLVER A COMANDOS)",
              style: TextStyle(fontWeight: FontWeight.bold, fontSize: 11),
            ),
            onPressed: () {
              _setSecretMode(false);
            },
          ),
        ],
      ),
    );
  }

  Widget _buildControlCircle(Color color, VoidCallback onTap) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(22),
      child: Container(
        width: 44,
        height: 44,
        decoration: BoxDecoration(
          color: color,
          shape: BoxShape.circle,
          border: Border.all(color: Colors.white.withValues(alpha: 0.5), width: 2),
          boxShadow: [
            BoxShadow(
              color: color.withValues(alpha: 0.4),
              blurRadius: 8,
              offset: const Offset(0, 3),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildDemoniButton({
    required String text,
    required Color color,
    required VoidCallback onPressed,
  }) {
    return ElevatedButton(
      style: ElevatedButton.styleFrom(
        backgroundColor: color,
        foregroundColor: Colors.white,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        padding: const EdgeInsets.symmetric(vertical: 14),
        elevation: 6,
      ),
      onPressed: onPressed,
      child: Text(
        text,
        style: const TextStyle(fontWeight: FontWeight.w900, fontSize: 11),
      ),
    );
  }

  Widget _buildCommandCard(Map<String, dynamic> cmd) {
    final bool isRoot = cmd['isRoot'] as bool? ?? false;
    final String trigger = (cmd['trigger'] ?? '').toString();
    final String action = (cmd['action'] ?? '').toString();

    return Card(
      margin: const EdgeInsets.symmetric(horizontal: 14, vertical: 5),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: BorderSide(
          color: isRoot
              ? _DemoniTalkAppState.brimstoneYellow.withValues(alpha: 0.4)
              : _DemoniTalkAppState.hellRed.withValues(alpha: 0.4),
        ),
      ),
      color: widget.isDarkMode ? const Color(0xFF1E1E1E) : Colors.white,
      elevation: 4,
      child: InkWell(
        borderRadius: BorderRadius.circular(16),
        onTap: () => _openAddEditDialog(commandToEdit: cmd),
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      trigger.toUpperCase(),
                      style: TextStyle(
                        fontSize: 15,
                        fontWeight: FontWeight.w900,
                        color: isRoot
                            ? _DemoniTalkAppState.brimstoneYellow
                            : Theme.of(context).colorScheme.primary,
                        letterSpacing: 1.0,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      action,
                      style: const TextStyle(fontSize: 12, color: Colors.grey),
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ],
                ),
              ),
              IconButton(
                icon: const Icon(Icons.delete, color: _DemoniTalkAppState.hellRed),
                onPressed: () {
                  final newCmds = List<Map<String, dynamic>>.from(_commands)..remove(cmd);
                  _saveAndRefreshCommands(newCmds);
                  _showSnackBar(_isEnglish ? "Command deleted" : "Comando eliminado");
                },
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildDrawer(BuildContext context) {
    return Drawer(
      backgroundColor: Theme.of(context).scaffoldBackgroundColor,
      child: ListView(
        padding: EdgeInsets.zero,
        children: [
          DrawerHeader(
            decoration: BoxDecoration(
              color: Theme.of(context).colorScheme.surface,
            ),
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                _buildTitle(),
                const SizedBox(height: 12),
                Text(
                  "Version 2.0.999 Pro ",
                  style: TextStyle(
                    fontSize: 15,
                    color: widget.isDarkMode ? _DemoniTalkAppState.ashGrey : Colors.grey.shade700,
                  ),
                ),
              ],
            ),
          ),
          _buildDrawerItem(
            icon: Icons.settings,
            text: _isEnglish ? "Settings" : "Ajustes",
            onTap: () {
              Navigator.pop(context);
              _openSettingsDialog();
            },
          ),
          _buildDrawerItem(
            icon: Icons.language,
            text: _isEnglish ? "Language: English" : "Idioma: Español",
            onTap: () {
              setState(() {
                _isEnglish = !_isEnglish;
              });
              Navigator.pop(context);
            },
          ),
          _buildDrawerItem(
            icon: Icons.storage,
            text: _isEnglish ? "Storage & Database" : "Almacenamiento de Comandos",
            onTap: () {
              Navigator.pop(context);
              _openStorageDialog();
            },
          ),
          _buildDrawerItem(
            icon: Icons.file_upload_outlined,
            text: _isEnglish ? "Import JSON file" : "Importar archivo JSON",
            onTap: () {
              Navigator.pop(context);
              _importJsonDocument();
            },
          ),
          _buildDrawerItem(
            icon: Icons.file_download_outlined,
            text: _isEnglish ? "Export JSON file" : "Exportar archivo JSON",
            onTap: () {
              Navigator.pop(context);
              _exportJsonDocument();
            },
          ),
          _buildDrawerItem(
            icon: Icons.psychology,
            iconColor: _DemoniTalkAppState.demoniPurple,
            text: _isEnglish ? "AI Brain Config" : "Cerebro IA",
            onTap: () {
              Navigator.pop(context);
              _openAiConfigDialog();
            },
          ),
          _buildDrawerItem(
            icon: Icons.help_outline,
            iconColor: _DemoniTalkAppState.brimstoneYellow,
            text: _isEnglish ? "Help & Guide" : "Ayuda y Guía",
            onTap: () {
              Navigator.pop(context);
              _openHelpDialog();
            },
          ),
          const Divider(),
          Padding(
            padding: const EdgeInsets.all(16.0),
            child: Text(
              "Created by JAYLIZ with ❤️",
              textAlign: TextAlign.center,
              style: TextStyle(
                fontSize: 15,
                color: widget.isDarkMode ? _DemoniTalkAppState.ashGrey : Colors.grey,
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildDrawerItem({
    required IconData icon,
    required String text,
    Color? iconColor,
    required VoidCallback onTap,
  }) {
    return ListTile(
      leading: Icon(icon, color: iconColor ?? Theme.of(context).colorScheme.primary),
      title: Text(text, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
      onTap: onTap,
    );
  }

  void _openAddEditDialog({Map<String, dynamic>? commandToEdit}) {
    final isEdit = commandToEdit != null;
    final triggerController = TextEditingController(text: commandToEdit?['trigger'] ?? '');
    final actionController = TextEditingController(text: commandToEdit?['action'] ?? '');
    bool isRoot = commandToEdit?['isRoot'] as bool? ?? false;

    showDialog(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (context, setDialogState) => AlertDialog(
          title: Text(
            isEdit ? "EDITAR COMANDO" : "NUEVO COMANDO",
            style: const TextStyle(
              color: _DemoniTalkAppState.hellRed,
              fontWeight: FontWeight.w900,
            ),
          ),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              TextField(
                controller: triggerController,
                decoration: const InputDecoration(
                  labelText: "Palabra Clave",
                  hintText: "ej. cámara, primer chat, reproduce...",
                ),
              ),
              const SizedBox(height: 8),
              TextField(
                controller: actionController,
                decoration: const InputDecoration(
                  labelText: "Acción / Comando",
                  hintText: "ej. com.android.camera, type:hola...",
                ),
              ),
              const SizedBox(height: 8),
              CheckboxListTile(
                contentPadding: EdgeInsets.zero,
                title: const Text("Requiere Root 😈", style: TextStyle(fontSize: 13)),
                value: isRoot,
                onChanged: (val) {
                  setDialogState(() {
                    isRoot = val ?? false;
                  });
                },
              ),
            ],
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: const Text("CANCELAR", style: TextStyle(color: Colors.grey)),
            ),
            TextButton(
              onPressed: () {
                final t = triggerController.text.trim();
                final a = actionController.text.trim();
                if (t.isEmpty || a.isEmpty) return;

                final newCmd = {'trigger': t, 'action': a, 'isRoot': isRoot};
                final newCmds = List<Map<String, dynamic>>.from(_commands);

                if (isEdit) {
                  final idx = newCmds.indexOf(commandToEdit);
                  if (idx != -1) newCmds[idx] = newCmd;
                } else {
                  newCmds.add(newCmd);
                }

                _saveAndRefreshCommands(newCmds);
                Navigator.pop(ctx);
                _showSnackBar(isEdit ? "Comando actualizado" : "Comando guardado 😈");
              },
              child: const Text(
                "GUARDAR",
                style: TextStyle(color: _DemoniTalkAppState.hellRed, fontWeight: FontWeight.bold),
              ),
            ),
          ],
        ),
      ),
    );
  }

  void _openSettingsDialog() async {
    final system = await NativeBridge.getSystemSettings();
    if (!mounted) return;
    String currentMode = system['executionMode'] ?? 'HYBRID';
    String currentEngine = system['speechEngine'] ?? 'VOSK';
    final pathController = TextEditingController(text: system['exportPath'] ?? '');

    showDialog(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (context, setDialogState) => AlertDialog(
          title: const Text(
            "AJUSTES DEL SISTEMA",
            style: TextStyle(color: _DemoniTalkAppState.hellRed, fontWeight: FontWeight.w900),
          ),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text("MOTOR DE RECONOCIMIENTO DE VOZ:", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                RadioGroup<String>(
                  groupValue: currentEngine,
                  onChanged: (val) {
                    if (val != null) {
                      setDialogState(() => currentEngine = val);
                    }
                  },
                  child: Column(
                    children: [
                      RadioListTile<String>(
                        dense: true,
                        title: const Text("Vosk (Sin conexión / Offline)", style: TextStyle(fontSize: 12)),
                        value: "VOSK",
                      ),
                      RadioListTile<String>(
                        dense: true,
                        title: const Text("Google Speech (Con conexión / Online)", style: TextStyle(fontSize: 12)),
                        value: "GOOGLE",
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 12),
                const Text("RUTA DE EXPORTACIÓN", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                const SizedBox(height: 4),
                TextField(
                  controller: pathController,
                  decoration: const InputDecoration(
                    hintText: "/sdcard/Download",
                    isDense: true,
                  ),
                ),
                const SizedBox(height: 16),
                const Text("MODO DE EJECUCIÓN DE COMANDOS:", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                RadioGroup<String>(
                  groupValue: currentMode,
                  onChanged: (val) {
                    if (val != null) {
                      setDialogState(() => currentMode = val);
                    }
                  },
                  child: Column(
                    children: [
                      RadioListTile<String>(
                        dense: true,
                        title: const Text("Modo Demoníaco (Root + Accesibilidad)", style: TextStyle(fontSize: 12)),
                        value: "HYBRID",
                      ),
                      RadioListTile<String>(
                        dense: true,
                        title: const Text("Modo Root", style: TextStyle(fontSize: 12)),
                        value: "ROOT",
                      ),
                      RadioListTile<String>(
                        dense: true,
                        title: const Text("Modo Accesibilidad", style: TextStyle(fontSize: 12)),
                        value: "ACCESSIBILITY",
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: const Text("CANCELAR"),
            ),
            TextButton(
              onPressed: () async {
                await NativeBridge.saveSystemSettings(
                  executionMode: currentMode,
                  speechEngine: currentEngine,
                  exportPath: pathController.text.trim(),
                );
                if (!ctx.mounted) return;
                Navigator.pop(ctx);
                _showSnackBar("Ajustes guardados correctamente 😈");
              },
              child: const Text("GUARDAR", style: TextStyle(color: _DemoniTalkAppState.hellRed, fontWeight: FontWeight.bold)),
            ),
          ],
        ),
      ),
    );
  }

  void _openStorageDialog() {
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text("ALMACENAMIENTO DE COMANDOS", style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16)),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text("Total de entradas guardadas: ${_commands.length}", style: const TextStyle(fontSize: 13, fontWeight: FontWeight.bold)),
            const SizedBox(height: 12),
            Container(
              height: 180,
              width: double.maxFinite,
              decoration: BoxDecoration(
                border: Border.all(color: Colors.grey.withValues(alpha: 0.3)),
                borderRadius: BorderRadius.circular(8),
              ),
              child: ListView.builder(
                itemCount: _commands.length,
                itemBuilder: (context, i) {
                  final cmd = _commands[i];
                  return ListTile(
                    dense: true,
                    title: Text(cmd['trigger'] ?? '', style: const TextStyle(fontWeight: FontWeight.bold)),
                    subtitle: Text(cmd['action'] ?? '', maxLines: 1),
                  );
                },
              ),
            ),
          ],
        ),
        actions: [
          TextButton(
            onPressed: () async {
              await NativeBridge.clearCache();
              await _reloadCommands();
              if (!ctx.mounted) return;
              Navigator.pop(ctx);
              _showSnackBar("¡Base de datos restablecida!");
            },
            child: const Text("RESTABLECER", style: TextStyle(color: Colors.red)),
          ),
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text("CERRAR"),
          ),
        ],
      ),
    );
  }

  void _openAiConfigDialog() async {
    final ai = await NativeBridge.getAiSettings();
    if (!mounted) return;
    bool aiEnabled = ai['aiEnabled'] ?? true;
    String selectedModel = ai['aiModel'] ?? 'groq-qwen-27b';
    String aiModeType = ai['aiModeType'] ?? 'CHAT';
    final instructionsController = TextEditingController(text: ai['instructions'] ?? '');
    final memoryController = TextEditingController(text: ai['memory'] ?? '');
    final groqKeyController = TextEditingController(text: ai['groqApiKey'] ?? '');final geminiKeyController = TextEditingController(text: ai['geminiApiKey'] ?? '');
    final groqCustomModelController = TextEditingController(
      text: (ai['groqCustomModel'] ?? '').toString().isNotEmpty ? ai['groqCustomModel'] : 'qwen/qwen3.8-27b',
    );
    bool showApiKey = false;

    showDialog(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (context, setDialogState) => AlertDialog(
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
          title: Row(
            children: const [
              Icon(Icons.psychology, color: _DemoniTalkAppState.demoniPurple, size: 28),
              SizedBox(width: 10),
              Text(
                "CONFIGURACIÓN DE IA",
                style: TextStyle(color: _DemoniTalkAppState.demoniPurple, fontWeight: FontWeight.w900, fontSize: 16),
              ),
            ],
          ),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  activeThumbColor: _DemoniTalkAppState.demoniPurple,
                  title: const Text("Respuesta conversacional de IA", style: TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
                  subtitle: const Text("Responde preguntas en cualquier modo (Amarillo/Azul/Verde)", style: TextStyle(fontSize: 10, color: Colors.grey)),
                  value: aiEnabled,
                  onChanged: (val) => setDialogState(() => aiEnabled = val),
                ),
                const SizedBox(height: 8),
                const Text("MODO DE FUNCIONAMIENTO DE IA", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.grey)),
                const SizedBox(height: 6),
                SegmentedButton<String>(
                  segments: const [
                    ButtonSegment<String>(
                      value: 'CHAT',
                      label: Text("💬 Conversación", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                    ),
                    ButtonSegment<String>(
                      value: 'ASSISTANT',
                      label: Text("🤖 Asistente (JSON)", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                    ),
                  ],
                  selected: {aiModeType},
                  onSelectionChanged: (newSelection) {
                    setDialogState(() => aiModeType = newSelection.first);
                  },
                ),
                Padding(
                  padding: const EdgeInsets.only(top: 4, bottom: 8),
                  child: Text(
                    aiModeType == 'CHAT'
                        ? "💬 Modo Conversación: Groq responde en texto libre para charlar o resolver dudas."
                        : "🤖 Modo Asistente: Pre-filtro local directo + Groq estructurado en JSON para ejecutar pasos en pantalla.",
                    style: const TextStyle(fontSize: 10, color: Colors.grey, fontStyle: FontStyle.italic),
                  ),
                ),
                const SizedBox(height: 10),
                const Text("MOTOR Y MODELO DE IA", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.grey)),
                const SizedBox(height: 6),
                DropdownButtonFormField<String>(
                  initialValue: selectedModel,
                  isExpanded: true,
                  decoration: InputDecoration(
                    contentPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                    border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
                  ),
                  items: const [
                    DropdownMenuItem(
                      value: "gemini-3.5-flash",
                      child: Text("✨ Google Gemini: 3.5 Flash", style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold, color: Colors.blue)),
                    ),
                    DropdownMenuItem(
                      value: "gemini-1.5-pro",
                      child: Text("🧠 Google Gemini: 1.5 Pro", style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold, color: Colors.blue)),
                    ),
                    DropdownMenuItem(
                      value: "gemini-2.0-flash",
                      child: Text("🚀 Google Gemini: 2.0 Flash", style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold, color: Colors.blue)),
                    ),
                    DropdownMenuItem(
                      value: "groq-qwen-27b",
                      child: Text("⚡ Groq: Qwen (qwen/qwen3.8-27b)", style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold)),
                    ),
                    DropdownMenuItem(
                      value: "groq-llama3-8b",
                      child: Text("⚡ Groq: Llama 3.1 8B Instant", style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold)),
                    ),
                    DropdownMenuItem(
                      value: "groq-llama3-70b",
                      child: Text("⚡ Groq: Llama 3.3 70B Versatile", style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold)),
                    ),
                    DropdownMenuItem(
                      value: "groq-mixtral",
                      child: Text("⚡ Groq: Mixtral 8x7B", style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold)),
                    ),
                    DropdownMenuItem(
                      value: "groq-custom",
                      child: Text("✏️ Groq: Modelo personalizado...", style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold, color: _DemoniTalkAppState.demoniPurple)),
                    ),
                    DropdownMenuItem(
                      value: "pollinations-openai",
                      child: Text("🌐 Pollinations: GPT-4o mini (Gratis sin Key)", style: TextStyle(fontSize: 12)),
                    ),
                    DropdownMenuItem(
                      value: "pollinations-deepseek",
                      child: Text("🌐 Pollinations: DeepSeek V3 (Gratis sin Key)", style: TextStyle(fontSize: 12)),
                    ),
                    DropdownMenuItem(
                      value: "pollinations-mistral",
                      child: Text("🌐 Pollinations: Mistral (Gratis sin Key)", style: TextStyle(fontSize: 12)),
                    ),
                    DropdownMenuItem(
                      value: "pollinations-grok",
                      child: Text("🌐 Pollinations: xAI Grok (Gratis sin Key)", style: TextStyle(fontSize: 12)),
                    ),
                  ],
                  onChanged: (val) {
                    if (val != null) {
                      setDialogState(() => selectedModel = val);
                    }
                  },
                ),
                if (selectedModel.startsWith("groq-")) ...[
                  const SizedBox(height: 10),
                  TextField(
                    controller: groqCustomModelController,
                    style: const TextStyle(fontSize: 12),
                    decoration: InputDecoration(
                      labelText: "ID del Modelo Groq (ej. qwen/qwen3.8-27b)",
                      hintText: "ej. qwen/qwen3.8-27b o llama-3.1-8b-instant",
                      border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
                    ),
                  ),
                ],
                const SizedBox(height: 14),
                const Text("CLAVE API DE GROQ (RECOMENDADO)", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: _DemoniTalkAppState.demoniPurple)),
                const SizedBox(height: 6),
                TextField(
                  controller: groqKeyController,
                  obscureText: !showApiKey,
                  style: const TextStyle(fontSize: 12),
                  decoration: InputDecoration(
                    labelText: "Groq API Key (gsk_...)",
                    hintText: "gsk_...",
                    border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
                    suffixIcon: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        IconButton(
                          icon: Icon(showApiKey ? Icons.visibility_off : Icons.visibility, size: 18),
                          onPressed: () => setDialogState(() => showApiKey = !showApiKey),
                        ),
                        IconButton(
                          icon: const Icon(Icons.content_paste, size: 18),
                          onPressed: () async {
                            final data = await Clipboard.getData('text/plain');
                            if (data?.text != null) {
                              groqKeyController.text = data!.text!.trim();
                              _showSnackBar("Clave pegada desde el portapapeles");
                            }
                          },
                        ),
                      ],
                    ),
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.only(top: 4, bottom: 12),
                  child: Text(
                    groqKeyController.text.trim().isEmpty
                        ? "💡 Sin clave Groq: La app usará Pollinations (gratis sin key) automáticamente."
                        : "✅ Clave de Groq activa. Respuesta ultra-rápida habilitada.",
                    style: TextStyle(
                      fontSize: 10,
                      fontWeight: FontWeight.bold,
                      color: groqKeyController.text.trim().isEmpty ? Colors.amber.shade800 : Colors.green,
                    ),
                  ),
                ),
                const SizedBox(height: 10),
                const Text("CLAVE API DE GOOGLE GEMINI", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.blue)),
                const SizedBox(height: 6),
                TextField(
                  controller: geminiKeyController,
                  obscureText: !showApiKey,
                  style: const TextStyle(fontSize: 12),
                  decoration: InputDecoration(
                    labelText: "Gemini API Key",
                    hintText: "Introduce tu API Key...",
                    border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
                    suffixIcon: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        IconButton(
                          icon: const Icon(Icons.content_paste, size: 18),
                          onPressed: () async {
                            final data = await Clipboard.getData('text/plain');
                            if (data?.text != null) {
                              geminiKeyController.text = data!.text!.trim();
                              _showSnackBar("Clave Gemini pegada");
                            }
                          },
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 14),
                const SizedBox(height: 14),
                const Text("MOTOR DE VOZ OFFLINE (OPCIONAL)", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.grey)),
                const SizedBox(height: 6),
                SizedBox(
                  width: double.infinity,
                  child: OutlinedButton.icon(
                    style: OutlinedButton.styleFrom(
                      foregroundColor: _DemoniTalkAppState.demoniPurple,
                      side: const BorderSide(color: _DemoniTalkAppState.demoniPurple),
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                    ),
                    icon: const Icon(Icons.download, size: 18),
                    label: const Text("Descargar Modelo de Voz Offline (Vosk 39 MB)", style: TextStyle(fontSize: 12, fontWeight: FontWeight.bold)),
                    onPressed: () async {
                      _showSnackBar("Iniciando descarga del modelo offline en segundo plano...");
                      final success = await NativeBridge.downloadVoskModel();
                      if (success) {
                        _showSnackBar("¡Modelo Vosk descargado y listo!");
                      } else {
                        _showSnackBar("Error al descargar el modelo offline");
                      }
                    },
                  ),
                ),
                const SizedBox(height: 14),
                TextField(
                  controller: instructionsController,
                  maxLines: 2,
                  style: const TextStyle(fontSize: 12),
                  decoration: InputDecoration(
                    labelText: "Instrucciones de Personalidad",
                    hintText: "ej. Sé sarcástico, responde en una sola frase...",
                    border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
                  ),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller: memoryController,
                  maxLines: 3,
                  style: const TextStyle(fontSize: 12),
                  decoration: InputDecoration(
                    labelText: "Memoria Guardada de la IA",
                    hintText: "ej. • Mi nombre es Pepe\n• Me gusta el fútbol...",
                    border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
                  ),
                ),
              ],
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: const Text("CANCELAR"),
            ),
            ElevatedButton(
              style: ElevatedButton.styleFrom(
                backgroundColor: _DemoniTalkAppState.demoniPurple,
                foregroundColor: Colors.white,
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
              ),
              onPressed: () async {
                await NativeBridge.saveAiSettings(
                  aiEnabled: aiEnabled,
                  instructions: instructionsController.text.trim(),
                  memory: memoryController.text.trim(),
                  groqApiKey: groqKeyController.text.trim(),
                  geminiApiKey: geminiKeyController.text.trim(),
                  geminiModel: selectedModel.startsWith("gemini-") ? selectedModel : "gemini-1.5-flash",
                  aiModel: selectedModel,
                  groqCustomModel: groqCustomModelController.text.trim(),
                  aiModeType: aiModeType,
                );
                if (!ctx.mounted) return;
                Navigator.pop(ctx);
                _showSnackBar("Configuración de IA guardada 😈");
              },
              child: const Text("GUARDAR", style: TextStyle(fontWeight: FontWeight.bold)),
            ),
          ],
        ),
      ),
    );
  }

  void _openHelpDialog() {
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text("GUÍA Y FUNCIONAMIENTO", style: TextStyle(color: _DemoniTalkAppState.hellRed, fontWeight: FontWeight.w900)),
        content: SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: const [
              Text("FUNCIONAMIENTO GENERAL", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: _DemoniTalkAppState.hellRed)),
              SizedBox(height: 4),
              Text("DemoniTalk Pro te permite controlar tu Android mediante voz y acciones flotantes. Di 'Demoni' o 'Demonio' seguido de tu orden.", style: TextStyle(fontSize: 12)),
              SizedBox(height: 12),
              Text("MODOS DE ACTIVACIÓN:", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: _DemoniTalkAppState.brimstoneYellow)),
              SizedBox(height: 4),
              Text("• Amarillo: Escucha única\n• Azul: Modo Vigilancia (Wake word)\n• Verde: Escucha Continua\n• Rojo: Detener todo", style: TextStyle(fontSize: 12)),
              SizedBox(height: 12),
              Text("MODOS DE EJECUCIÓN:", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: _DemoniTalkAppState.demoniPurple)),
              SizedBox(height: 4),
              Text("• Modo Demoníaco: Intenta Root y cae suavemente a Accesibilidad.\n• Modo Root: Exclusivamente comandos Root Shell.\n• Modo Accesibilidad: Interacción táctil en pantalla sin Root.", style: TextStyle(fontSize: 12)),
            ],
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text("ENTENDIDO", style: TextStyle(color: _DemoniTalkAppState.hellRed, fontWeight: FontWeight.bold)),
          ),
        ],
      ),
    );
  }

  Future<void> _importJsonDocument() async {
    try {
      final jsonText = await NativeBridge.pickJsonFile();
      if (jsonText == null) return;

      final decoded = jsonDecode(jsonText);
      final List<dynamic> entries;
      if (decoded is List) {
        entries = decoded;
      } else if (decoded is Map && decoded['commands'] is List) {
        entries = (decoded['commands'] as List).cast<dynamic>();
      } else {
        throw const FormatException('El archivo debe contener una lista JSON de comandos.');
      }

      final imported = <Map<String, dynamic>>[];
      for (final entry in entries) {
        if (entry is! Map) {
          throw const FormatException('Hay un comando con formato no valido.');
        }
        final trigger = entry['trigger']?.toString().trim() ?? '';
        final action = entry['action']?.toString().trim() ?? '';
        if (trigger.isEmpty || action.isEmpty) {
          throw const FormatException('Cada comando debe incluir trigger y action.');
        }
        imported.add({
          'trigger': trigger,
          'action': action,
          'isRoot': entry['isRoot'] == true,
        });
      }

      final saved = await NativeBridge.saveCommands(imported);
      if (!saved) throw Exception('No se pudieron guardar los comandos.');
      if (!mounted) return;
      setState(() => _commands = imported);
      _showSnackBar(_isEnglish
          ? '${imported.length} commands imported from JSON.'
          : '${imported.length} comandos importados desde el archivo JSON.');
    } catch (e) {
      if (!mounted) return;
      _showSnackBar(_isEnglish ? 'Could not import JSON: $e' : 'No se pudo importar el JSON: $e');
    }
  }

  Future<void> _exportJsonDocument() async {
    try {
      final jsonText = const JsonEncoder.withIndent('  ').convert(_commands);
      final saved = await NativeBridge.saveJsonFile(jsonText, 'demonitalk_backup.json');
      if (!mounted || !saved) return;
      _showSnackBar(_isEnglish ? 'JSON backup saved.' : 'Respaldo JSON guardado.');
    } catch (e) {
      if (!mounted) return;
      _showSnackBar(_isEnglish ? 'Could not save JSON: $e' : 'No se pudo guardar el JSON: $e');
    }
  }
}

class AudioTachometerWidget extends StatefulWidget {
  const AudioTachometerWidget({super.key});

  @override
  State<AudioTachometerWidget> createState() => _AudioTachometerWidgetState();
}

class _AudioTachometerWidgetState extends State<AudioTachometerWidget> with SingleTickerProviderStateMixin {
  late AnimationController _controller;

  @override
  void initState() {
    super.initState();
    _controller = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 800),
    )..repeat(reverse: true);
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return RepaintBoundary(
      child: SizedBox(
        height: 100,
        child: AnimatedBuilder(
          animation: _controller,
          builder: (context, child) {
            return Container(
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
              decoration: BoxDecoration(
                color: const Color(0xFF14052B),
                borderRadius: BorderRadius.circular(18),
                border: Border.all(
                  color: const Color(0xFFFFD600),
                  width: 2,
                ),
                boxShadow: [
                  BoxShadow(
                    color: const Color(0xFF8A2BE2).withValues(alpha: 0.8),
                    blurRadius: 12,
                  ),
                ],
              ),
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Row(
                    children: const [
                      Icon(Icons.graphic_eq, color: Color(0xFFFFD600), size: 14),
                      SizedBox(width: 4),
                      Text(
                        "TACÓGRAFO DE AUDIO INFERNAL",
                        style: TextStyle(color: Color(0xFFFFD600), fontSize: 10, fontWeight: FontWeight.w900),
                      ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                    children: List.generate(20, (index) {
                      final double val = ((index * 0.12 + _controller.value) % 1.0);
                      final double barHeight = 6 + (val * 24);
                      final Color barColor = index % 3 == 0
                          ? const Color(0xFFFF0600)
                          : (index % 2 == 0 ? const Color(0xFF8A2BE2) : const Color(0xFFFFD600));
                      return Container(
                        width: 4,
                        height: barHeight,
                        decoration: BoxDecoration(
                          color: barColor,
                          borderRadius: BorderRadius.circular(4),
                        ),
                      );
                    }),
                  ),
                ],
              ),
            );
          },
        ),
      ),
    );
  }
}
