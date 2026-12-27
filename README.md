# Hermes Native (Android APK)

Aplikasi **Hermes Agent native Android** berbasis **Kotlin + Jetpack Compose (Material 3)** — ringan, tanpa Termux, tanpa PRoot, dan tanpa root wajib (dengan opsi `su` untuk HP rooted). Terinspirasi dari arsitektur **[NousResearch/hermes-agent](https://github.com/NousResearch/hermes-agent)** (MIT License).

## Fitur Utama

- **100% Native Kotlin + Jetpack Compose (Material 3)** — tema OLED gelap bernuansa Hermes Amber/Gold (plus mode Terang / Ikuti Sistem), renderer Markdown native dengan salin blok kode, kartu *Thinking/Reasoning* dan *Tool Execution* yang bisa dibuka-tutup.
- **Multi-Provider & Automatic Failover** — preset bawaan untuk OpenRouter, Nous Portal, OpenAI, Anthropic (native Messages API), Google Gemini, Mistral, Groq, DeepSeek, Ollama/server lokal, dan endpoint OpenAI-compatible kustom.
- **Remote Hermes Gateway Mode** — bisa langsung terhubung ke instance `hermes-agent` upstream di PC/VPS/PocketVPS.
- **Android Keystore Vault (AES-256-GCM)** — semua API key dan token disegel di Keystore hardware dan tidak ikut dalam backup JSON.
- **Memori Persisten (`SOUL.md`, `USER.md`, `MEMORY.md`)** — editor langsung di aplikasi + pratinjau *inline diff* setiap kali agen memperbarui memori.
- **Skill System (`SKILL.md`)** — format frontmatter YAML yang kompatibel dengan gaya Hermes, pemanggilan cepat lewat `/slug` di kolom chat, dan tool `skill_save` agar agen bisa menyimpan alur kerja baru.
- **Tool Android Bawaan + Approval Gate**
  - Memori (`memory_read`, `memory_append`, `memory_search`) & Skill (`skill_list`, `skill_read`, `skill_save`)
  - File workspace terisolasi (`file_list`, `file_read`, `file_write`, `file_delete` dengan proteksi path traversal)
  - Web (`web_search` DuckDuckGo Lite tanpa API key, `web_fetch`)
  - Perangkat (`device_info`, `clipboard_read`, `clipboard_write`, `android_open_url`)
  - Shell (`shell_exec` `sh -c` sandboxed + opsi **`root_shell_exec` `su -c`** khusus HP rooted yang *selalu* meminta konfirmasi manual)
  - Cron (`cron_list`, `cron_schedule`, `cron_delete` via Android WorkManager + notifikasi)
- **MCP Client (Streamable HTTP JSON-RPC 2.0)** — tambahkan server MCP eksternal dari tab **Kapabilitas → Tool & MCP**.
- **Suara Native** — input suara (`SpeechRecognizer`) dan pembaca balasan (`TextToSpeech`).

## Arsitektur

```
app/src/main/java/com/hermes/nativeagent/
├── HermesApp.kt                # DI container & NotificationChannels
├── MainActivity.kt             # Edge-to-edge UI + handler Share text
├── data/
│   ├── model/Models.kt         # Data models & provider presets
│   ├── crypto/KeystoreVault.kt # Hardware-backed AES-256-GCM vault
│   ├── db/HermesDatabase.kt    # SQLite WAL persistence
│   └── prefs/SettingsRepository.kt
├── core/
│   ├── llm/                    # SSE parser, OpenAI & Anthropic clients, failover router
│   ├── memory/MemoryManager.kt # SOUL.md / USER.md / MEMORY.md + diff
│   ├── skills/SkillManager.kt  # SKILL.md YAML registry + built-ins
│   ├── tools/                  # BuiltinTools, ApprovalGate, ToolRegistry, McpClient
│   ├── agent/                  # PromptBuilder & autonomous ReAct AgentEngine
│   └── cron/CronScheduler.kt   # WorkManager periodic/one-time runner
└── ui/
    ├── theme/Theme.kt
    ├── components/             # MarkdownView, HermesLogo, ToolTraceCard, ApprovalInlineCard, VoiceController
    ├── screens/                # Chat, Capabilities, Cron, Settings
    ├── navigation/HermesRoot.kt
    └── viewmodel/MainViewModel.kt
```

## Build & Uji

Prasyarat: JDK 17+, Android SDK (`compileSdk 35`, `build-tools 35.0.0`), Gradle 8.8+.

```bash
gradle testDebugUnitTest assembleDebug
```

APK debug dihasilkan di `app/build/outputs/apk/debug/app-debug.apk`.

Untuk release build bertanda tangan (R8 minify + shrink resources), set environment variable `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, dan `KEY_PASSWORD`, lalu jalankan:

```bash
gradle assembleRelease
```

Di GitHub Actions ([android-build.yml](.github/workflows/android-build.yml)), tambahkan secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, dan `KEY_PASSWORD` agar release APK selalu memakai sertifikat yang sama (untuk update in-place). Jika secrets belum diset, workflow otomatis membuat keystore sementara agar APK release tetap bisa langsung di-install.

## Lisensi

Proyek ini dirilis dengan lisensi [MIT](LICENSE).
