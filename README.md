# Hermes Native (Android)

Aplikasi **Hermes Agent native Android** berbasis **Kotlin + Jetpack Compose (Material 3)** — ringan, cepat, tanpa Termux, tanpa PRoot, dan tanpa root wajib (opsional `su` untuk perangkat rooted). Selaras dengan mekanisme dan tema **[NousResearch/hermes-agent](https://github.com/NousResearch/hermes-agent)**.

## Fitur Utama

- **Skin & Aksen Resmi Hermes** — pilihan skin *Nous Dark*, *Noir OLED*, *Catppuccin*, *Classic Amber*, dan *GitHub Light*, lengkap dengan 10 swatch warna aksen yang bisa diganti lewat Setelan atau perintah `/skin` dan `/accent`.
- **Auto-Fetch Daftar Model** — ambil daftar model langsung dari endpoint provider (`/v1/models` & fallback `/api/tags` Ollama) lengkap dengan pencarian dan info konteks.
- **Multi-Provider & Failover Otomatis** — mendukung OpenRouter, Nous Portal, OpenAI, Anthropic, Google Gemini, Mistral, Groq, DeepSeek, Ollama/server lokal, endpoint OpenAI-compatible kustom, dan mode **Remote Hermes Gateway**.
- **Mekanisme Agen Hermes Lengkap**:
  - **Rencana Tugas (`todo_write` / `todo_read`)** — checklist progres tampil live di atas komposer.
  - **Klarifikasi Interaktif (`clarify`)** — kartu opsi tombol langsung di dalam chat saat permintaan ambigu.
  - **Delegasi Sub-Agen (`delegate_task`)** — pecah analisis panjang ke sub-agen terisolasi.
  - **Kompresi Konteks (`ContextCompressor` & `/compress`)** — penghitung token live dan checkpoint ringkasan otomatis atau manual.
  - **Pencarian Lintas Sesi (`session_search`)**, **Fork Sesi (`/fork`)**, **Rename (`/rename`)**, dan **Retry (`/retry`)**.
  - **Memori Persisten (`SOUL.md`, `USER.md`, `MEMORY.md`)** — tambah, ganti, hapus dengan pratinjau *diff* inline.
  - **Skill System (`SKILL.md`)** — pemanggilan `/slug` dan pembuatan skill baru oleh agen.
  - **Perintah Slash Terintegrasi** — `/new`, `/sessions`, `/fork`, `/rename`, `/retry`, `/compress`, `/todo`, `/goal`, `/model`, `/skin`, `/accent`, `/export`, `/help`.
- **Markdown Kaya** — heading, blok kode dengan salin cepat, **tabel**, dan **task checklist** (`- [x]` / `- [ ]`).
- **Tool Android, MCP & Cron** — file workspace (termasuk `file_patch`), `web_search` & `web_fetch`, info perangkat, clipboard, buka URL, shell lokal (`sh -c`), opsi shell root (`su -c`), server MCP Streamable HTTP, Cron via WorkManager, dan suara native (`SpeechRecognizer` / `TextToSpeech`).

## Struktur Singkat

- `data/` — model data, penyimpanan SQLite lokal, dan preferensi aplikasi.
- `core/` — klien streaming LLM, `ModelFetcher`, `ContextCompressor`, `SlashCommands`, `MemoryManager`, `SkillManager`, `ToolRegistry`, `ToolLabels`, `McpClient`, `ClarifyGate`, `TodoStore`, `AgentEngine`, dan `CronScheduler`.
- `ui/` — skin & aksen Compose, komponen interaktif, navigasi, serta layar Chat, Kapabilitas, Cron, dan Setelan.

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
