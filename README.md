# Hermes Native (Android)

Aplikasi **Hermes Agent native Android** berbasis **Kotlin + Jetpack Compose (Material 3)** — ringan, cepat, tanpa Termux, tanpa PRoot, dan tanpa root wajib (opsional `su` untuk perangkat rooted). Terinspirasi dari **[NousResearch/hermes-agent](https://github.com/NousResearch/hermes-agent)**.

## Fitur Utama

- **UI Native Material 3 (OLED Gelap & Terang)** — desain obsidian bernuansa Hermes Amber/Gold, top bar dengan pemilih model cepat, komposer mengambang, renderer Markdown dengan salin blok kode, serta kartu *Alur berpikir* dan *Tool Trace*.
- **Auto-Fetch Daftar Model** — ambil daftar model langsung dari endpoint provider (`/v1/models` & fallback `/api/tags` Ollama) lengkap dengan pencarian dan info konteks.
- **Multi-Provider & Failover Otomatis** — mendukung OpenRouter, Nous Portal, OpenAI, Anthropic (Messages API native), Google Gemini, Mistral, Groq, DeepSeek, Ollama/server lokal, endpoint OpenAI-compatible kustom, dan mode **Remote Hermes Gateway**.
- **Memori Persisten (`SOUL.md`, `USER.md`, `MEMORY.md`)** — editor bawaan di aplikasi dengan pratinjau *diff* setiap kali memori diperbarui oleh agen.
- **Skill System (`SKILL.md`)** — format frontmatter YAML dengan pemanggilan cepat lewat `/slug` di chat dan pembuatan skill baru oleh agen.
- **Tool Android & Konfirmasi Izin** — manajemen file workspace terisolasi, `web_search` & `web_fetch`, info perangkat, clipboard, buka URL, shell lokal (`sh -c`), opsi shell root (`su -c`), dan penjadwalan tugas otomatis.
- **MCP Client (Streamable HTTP)** — hubungkan server MCP eksternal dari tab **Kapabilitas → Tool & MCP**.
- **Cron Terjadwal** — jalankan prompt otomatis secara berkala via Android WorkManager dengan notifikasi hasil.
- **Suara Native** — input dikte (`SpeechRecognizer`) dan pembacaan balasan (`TextToSpeech`).

## Struktur Singkat

- `data/` — model data, penyimpanan SQLite lokal, dan preferensi aplikasi.
- `core/` — klien streaming LLM, `ModelFetcher`, `MemoryManager`, `SkillManager`, `ToolRegistry`, `McpClient`, `AgentEngine`, dan `CronScheduler`.
- `ui/` — tema, komponen Compose, navigasi, serta layar Chat, Kapabilitas, Cron, dan Setelan.

## Build Lokal

Prasyarat: JDK 17+, Android SDK (`compileSdk 35`, `build-tools 35.0.0`), Gradle 8.8+.

```bash
gradle testDebugUnitTest assembleDebug
```

Untuk build rilis teroptimasi (R8 minify + shrink resources):

```bash
gradle assembleRelease
```

## Lisensi

Dirilis dengan lisensi [MIT](LICENSE).
