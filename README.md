# 👑 DemoniTalk Pro  ![Kotlin](https://img.shields.io/badge/Kotlin-181717?style=icon&logo=kotlin&logoColor=C81AEE) ![Flutter](https://img.shields.io/badge/Flutter-181717?style=icon&logo=flutter&logoColor=70B9EC) ![Rust](https://img.shields.io/badge/Rust-181717?style=icon&logo=rust&logoColor=FF6000) <img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/kotlin/kotlin-original.svg" height="25" alt="Kotlin"><a href="https://flutter.dev" target="_blank"><img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/flutter/flutter-original.svg" height="25" alt="Flutter" ><a href="https://www.rust-lang.org" target="_blank"><img src="https://rustacean.net/assets/rustacean-flat-happy.svg" height="25" alt="Rust" ></a>

<a href="https://github.com/Jaypsmall/DemoniTalk-Pro/releases/download/Rust/DemoniTalk_Pro_v2.0.2.apk">
    <img src="https://img.shields.io/badge/📥_DESCARGAR_DEMONITALK_PRO_v2.0.2_APK-181717?style=for-the-badge&logo=android&logoColor=00FF66" alt="Descargar APK">
  </a>
<a href="https://github.com/Jaypsmall/DemoniTalk-Pro/releases/download/Rust/DemoniTalk_Pro_v2.0.3.apk">
    <img src="https://img.shields.io/badge/📥_DESCARGAR_DEMONITALK_PRO_v2.0.3_APK-181717?style=for-the-badge&logo=android&logoColor=00FF66" alt="Descargar APK">
  </a>
<a href="https://github.com/Jaypsmall/DemoniTalk-Pro/releases/download/Rust/DemoniTalk_Pro_v2.0.4.apk">
    <img src="https://img.shields.io/badge/📥_DESCARGAR_DEMONITALK_PRO_v2.0.4_APK-181717?style=for-the-badge&logo=android&logoColor=00FF66" alt="Descargar APK">
  </a>
<a href="https://github.com/Jaypsmall/DemoniTalk-Pro/releases/download/Rust/DemoniTalk_Pro_v3.0.2.apk">
    <img src="https://img.shields.io/badge/📥_DESCARGAR_DEMONITALK_PRO_v2.0.999_APK-181717?style=for-the-badge&logo=android&logoColor=00FF66" alt="Descargar APK">
  </a>
<a href="https://github.com/Jaypsmall/DemoniTalk-Pro/releases/download/Rust/DemoniTalk_Pro_v3.0.55.beta.apk">
    <img src="https://img.shields.io/badge/📥_DEMONITALK_PRO_v3.0.55.beta_APK-181717?style=for-the-badge&logo=android&logoColor=00FF66" alt="Descargar APK">
  </a>

¡La versión más potente de **DemoniTalk Pro** reconstruida con **Flutter**, **Kotlin** y **Rust Native Engine**!

<p align="center">
  <a href="https://kotlinlang.org" target="_blank"><img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/kotlin/kotlin-original.svg" height="50" alt="Kotlin" /></a> &nbsp;&nbsp;
  <a href="https://flutter.dev" target="_blank"><img src="https://raw.githubusercontent.com/devicons/devicon/master/icons/flutter/flutter-original.svg" height="50" alt="Flutter" /></a> &nbsp;&nbsp;
  <a href="https://www.rust-lang.org" target="_blank"><img src="https://rustacean.net/assets/rustacean-flat-happy.svg" height="50" alt="Rust" /></a>
</p>

<p>
  <a href="https://github.com/Jaypsmall/DemoniTalk-Pro/issues/new">
    <img src="https://img.shields.io/badge/🐛_Reportar_fallo_/_Sugerir-1F2937?style=for-the-badge&logo=github&logoColor=yellow" alt="Reportar fallo o sugerir">
  </a>
  <a href="https://github.com/Jaypsmall/DemoniDraw/discussions">
    <img src="https://img.shields.io/badge/💬_Discussions-Feedback_y_PRs-111827?style=for-the-badge&logo=githubdiscussions&logoColor=yellow" alt="Discussions">
  </a>
</p>

> **💬 Feedback y aportes:** 100% gratis y sin anuncios. Si la pruebas en tu laboratorio o revisas el código, deja un reporte en **Issues**, abre un hilo en **Discussions** o envía un **Pull Request** indicando dispositivo, versión de Android y contexto de prueba
---

## 🚀 Arquitectura del Proyecto

```
demoni_pro/
├── lib/                             # Interfaz de Usuario e integración Flutter
│   └── main.dart                    # UI, Control de Ajustes, Importación/Exportación
├── native/
│   └── demoni_engine/               # ⚡ Motor de Reconocimiento y Procesamiento en RUST
│       ├── Cargo.toml               # Dependencias de Rust (regex, unicode-normalization, jni)
│       └── src/
│           ├── lib.rs               # Bindings JNI y C FFI
│           ├── normalizer.rs        # Normalizador ultra-rápido NFD de texto e alias
│           ├── wake_word.rs         # Detector de Wake Word ("demoni", "hermano", "amigo"...)
│           ├── fuzzy.rs             # Algoritmo de fuzzy matching (Levenshtein distance)
│           └── command_processor.rs # Procesador y parser de secuencias de comandos
└── android/                         # Servicios nativos Android en Kotlin
    └── app/src/main/kotlin/com/jaylizapp/demonitalk_pro/
        ├── NativeEngine.kt          # Wrapper JNI para comunicarse con Rust demoni_engine
        ├── VoiceTextNormalizer.kt   # Integración con motor nativo de normalización
        ├── CommandHandler.kt        # Ejecutor de comandos con fallback inteligente
        ├── VoskSpeechManager.kt     # Reconocimiento de voz Offline con Vosk
        └── FloatingButtonService.kt # Botón flotante y servicio de accesibilidad
```

---

## <a href="https://www.rust-lang.org" target="_blank"><img src="https://rustacean.net/assets/rustacean-flat-happy.svg" height="30" alt="Rust" /></a> Rust Native Engine (`demoni_engine`) <a href="https://www.rust-lang.org" target="_blank"><img src="https://rustacean.net/assets/rustacean-flat-happy.svg" height="30" alt="Rust" /></a> 

El motor nativo escrito en **Rust** proporciona procesamiento de voz y coincidencia de comandos con latencia inferior a 1 ms:

- **Normalización NFD Novedosa**: Eliminación de acentos, conversión a minúsculas y sustitución dinámica de alias ("demonio", "de money", "de moni", "d money" -> "demoni").
- **Detección de Wake Word**: Reconocimiento inmediato de palabras clave de activación.
- **División de Secuencias Complejas**: Parsea órdenes múltiples en una sola frase (ej. *"Abre WhatsApp y escribe hola luego enviar"*).
- **Fuzzy Matching**: Coincidencia difusa mediante distancia Levenshtein.
- **JNI y C-FFI Integrados**: Exporta métodos `Java_com_jaylizapp_demonitalk_1pro_NativeEngine_*` para Kotlin y símbolos `extern "C"` para Flutter `dart:ffi`.

---

## 📦 Compilación del Motor Rust (Opcional para Android)

Para compilar la librería nativa `.so` usando `cargo ndk`:

```bash
cd native/demoni_engine
cargo build --target aarch64-linux-android --release
```

Y copiar el binario generado (`libdemoni_engine.so`) a:
`android/app/src/main/jniLibs/arm64-v8a/libdemoni_engine.so`

Si la librería nativa no está compilada aún, **DemoniTalk Pro** cuenta con un **Fallback Inteligente a Kotlin** para garantizar que todas las funciones sigan operando perfectamente sin interrupción.

---

## 🔥 Características Principales

1. **Modo Demoníaco Híbrido**: Combina capacidades Root (Shell commands) y Accesibilidad de Android.
2. **Modos de Activación**:
   - 🟡 **Amarillo**: Escucha de orden única.
   - 🔵 **Azul (C4)**: Modo Vigilancia (Wake word).
   - 🟢 **Verde**: Escucha continua.
   - 🔴 **Rojo**: Detención total.
3. **Cerebro e Inteligencia Artificial**: Integración con asistente IA con memoria persistente.
4. **Respaldos e Importación/Exportación**: Importa y exporta la configuración de tus comandos pactados en formato JSON.

## 📸 Capturas de Pantalla

> Un vistazo al diseño infernal de **DemoniTalk Pro**, la gestión de comandos, el cerebro IA y el **Modo Secreto del Portal Demoníaco** con el avatar de Demoni y el tacógrafo de audio:

<p align="center" width="100%">
  <img src="docs/assets/demoni_1.png" width="40%" alt="Pantalla Principal" />
  <img src="docs/assets/demoni_2.png" width="40%" alt="Cerebro IA" />
<p align="center" width="100%">
  <img src="docs/assets/demoni_3.png" width="40%" alt="Ajustes del Sistema" />
  <img src="docs/assets/demoni_4.png" width="40%" alt="Guía y Funciones" />
<p align="center" width="100%">
  <img src="docs/assets/demoni_5.png" width="40%" alt="Modo Secreto" />
  <img src="docs/assets/demoni_6.png" width="40%" alt="Tacógrafo de Audio" />
</p>

---

## 🔗 Familia Demoni Apps

| Aplicación | Enlace | Descripción |
| :--- | :--- | :--- |
| **😈 DemoniTalk** | [GitHub Pages](https://jaypsmall.github.io/DemoniTalk/) | Edición estándar. |
| **👑 DemoniTalk Pro** *(actual)* | [GitHub Pages](https://jaypsmall.github.io/DemoniTalk-Pro/) | Doble reconocimiento de voz, accesibilidad y modo IA. |
| **🎨 DemoniDraw** | [GitHub Pages](https://jaypsmall.github.io/DemoniDraw/) | Automatización mediante gestos y figuras preconfiguradas. |
| **📡 DemoniWifi**  | [GitHub Pages](https://jaypsmall.github.io/DemoniWifi/) | Utilidades y auditoría Wi-Fi. |

---

## 📄 Licencia & Copyright

Copyright © 2026. Todos los derechos reservados. El código fuente de esta aplicación es propiedad privada del desarrollador. Se prohíbe la reproducción, distribución o modificación no autorizada de este software. 

***Desarrollado con 💜 por un desarrollador independiente.*** 


