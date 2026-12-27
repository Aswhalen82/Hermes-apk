# Hermes Native (Android)

Aplikasi **Hermes Agent native Android** berbasis **Kotlin + Jetpack Compose (Material 3)** — ringan, cepat, mendukung perangkat **Non-Root** maupun **Root** (`su` & Linux `chroot`). Selaras dengan mekanisme dan tema **[NousResearch/hermes-agent](https://github.com/NousResearch/hermes-agent)**.

## Fitur Utama

- **Pilihan Lingkungan Root & Non-Root** — deteksi otomatis status perangkat (`Magisk`, `KernelSU`, `APatch`, `Termux`, `chroot`) dengan tombol uji langsung dan pilihan profil:
  - **Non-Root (Sandbox)** — aman untuk semua perangkat tanpa akses root.
  - **Root (`su`)** — opsional dengan konfirmasi manual per perintah.
  - **Root + Chroot Linux** — jalankan perintah di dalam rootfs Linux (Ubuntu/Debian/PocketVPS).
- **Skin & Aksen Resmi Hermes** — *Nous Dark*, *Noir OLED*, *Catppuccin*, *Classic Amber*, dan *GitHub Light*, lengkap dengan 10 swatch warna aksen (`/skin`, `/accent`).
- **Auto-Fetch Model & Multi-Provider** — ambil daftar model langsung dari endpoint provider (`/v1/models` & fallback `/api/tags` Ollama), mendukung failover otomatis serta inspeksi status **Remote Hermes Gateway** (`/v1/health`, skill, toolset).
- **Vision & Lampiran File** — lampirkan gambar (model multimodal) maupun file teks/kode langsung dari komposer chat.
- **Mekanisme Agen Hermes**:
  - Rencana tugas live (`todo_write` / `todo_read`) & klarifikasi pilihan ganda interaktif (`clarify`).
  - Delegasi sub-agen (`delegate_task`) & kompresi konteks otomatis/manual (`/compress`).
  - Manajemen proses background (`shell_bg_start`, `process_list`, `process_log`, `process_kill`).
  - Pencarian workspace (`file_search`, `file_grep`, `file_patch`) & lintas sesi (`session_search`).
  - Memori persisten (`SOUL.md`, `USER.md`, `MEMORY.md`) dengan *diff* inline.
  - **Skills Hub** — kelola `SKILL.md` lokal maupun pasang langsung dari URL raw GitHub.
  - 13 perintah slash (`/new`, `/sessions`, `/fork`, `/rename`, `/retry`, `/compress`, `/todo`, `/goal`, `/model`, `/skin`, `/accent`, `/export`, `/help`).
  - Markdown kaya (heading, blok kode, tabel, task checklist), server MCP Streamable HTTP, Cron via WorkManager, dan suara native (`SpeechRecognizer` / `TextToSpeech`).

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
