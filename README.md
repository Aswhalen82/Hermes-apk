# Hermes Native (Android)

Aplikasi **Hermes Agent native Android** berbasis **Kotlin + Jetpack Compose (Material 3)** — mendukung mode agen lokal yang ringan **maupun** runtime **Ubuntu 24.04.5 LTS ARM64** asli untuk menjalankan **[NousResearch/hermes-agent](https://github.com/NousResearch/hermes-agent)** secara langsung di perangkat **Non-Root (`PRoot`)** tanpa Termux dan **Root (`chroot`)**.

## Fitur Utama

- **Runtime Ubuntu 24.04.5 ARM64 Bawaan (Tab `Linux`)** — jalankan `NousResearch/hermes-agent` asli langsung di HP (`arm64-v8a`):
  - **Non-Root (`PRoot`)** — pustaka `PRoot` ARM64 bawaan di dalam APK (tanpa perlu memasang Termux).
  - **Root (`Native Chroot`)** — eksekusi native chroot tanpa overhead emulasi untuk perangkat rooted (`Magisk`, `KernelSU`, `APatch`).
  - **Wizard 4 Langkah** — unduh Ubuntu Base 24.04.5 ARM64 (verifikasi SHA-256), pasang dependensi `apt`, clone & pasang `NousResearch/hermes-agent`, lalu jalankan gateway lokal `127.0.0.1:8642`.
  - **Foreground Service & Log Live** — gateway tetap berjalan di latar belakang dengan notifikasi + tombol hentikan, terminal log monospace, shell Ubuntu interaktif, update `git pull`, tautan WebUI (`127.0.0.1:9120`), dan koneksi 1-ketuk ke tab **Chat**.
  - **Catatan Ukuran**: APK tetap ramping (~2 MB); Ubuntu Base diunduh saat pertama kali dipasang di perangkat (total instalasi awal sekitar 500 MB–1 GB, disarankan Wi-Fi & ruang kosong minimal 2,5 GB).
- **Pilihan Lingkungan Root & Non-Root** — deteksi otomatis status perangkat (`Magisk`, `KernelSU`, `APatch`, `Termux`, `chroot`) dengan tombol uji langsung dan konfirmasi opsional per perintah.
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
- **Hermes Mobile Control Edition (`v5.0.0`)**:
  - **Desain Bersih & Lega Ala Mobile Control** — terinspirasi dari `Hy4ri/hermes-mobile` (Apache-2.0): top bar chat minimalis (`[≡] Hermes [+] [⋮]`), kanvas kosong tenang (`Session created`), bar konteks tipis tepat di atas komposer (`token / limit` + `%`), dan komposer kapsul `24dp` dengan tombol `+` sheet alat, pill model+effort terpadu, serta tombol bulat pintar (`Mic` / `Send` / `Stop`).
  - **Navigasi Grup `AI Agent Control`** — sidebar terkelompok rapi (**CONVERSE**: `Chat`, `History`, `Profiles`, `Inbox` • **AUTOMATE**: `Cron`, `Kanban`, `Library` • **CONFIGURE**: `Skills`, `Models`, `Memory & MCP` • **INSPECT**: `Gateway & Ubuntu`, `Logs`, `Processes`, `Analytics`, `Files` • tombol kapsul `Settings` di bawah).
  - **Halaman Baru Terdedikasi**:
    - **Models** — kartu *Model Settings*, pencarian kapsul, *Pinned Models* dengan border aksen aktif, dan accordion provider dengan auto-fetch langsung.
    - **Skills (`Installed | Browse Hub`)** — jelajahi & pasang `SKILL.md` resmi langsung dari `NousResearch/hermes-agent` via GitHub.
    - **Cron** — kartu bersih dengan badge `Active / Paused` dan aksi cepat Edit, Jalankan, Pause/Resume, Hapus.
    - **History**, **Kanban** (*Todo / Dikerjakan / Selesai* + tombol *Kirim ke Chat*), **Logs**, **Processes**, **Analytics**, dan **Files**.
  - **11 Tema + Material You** — default baru **Slate Teal** gelap/terang, *Monochrome*, *Gruvbox*, *Catppuccin*, *Nord*, *Garnet*, *AMOLED Black*, *Cosmic Navy*, *Classic Amber*, *GitHub Light*, plus opsi warna dinamis Android 12+.
- **Hermes Desktop Edition (`v4.0.0`)**:
  - **Shell Desktop Responsif** — di tablet/layar lebar (`>= 840dp`) tampil dengan sidebar kiri menetap dan panel kanan **Workspace** sejajar (*split pane*); di HP tampil sebagai slide-out drawer & bottom sheet.
  - **Sidebar Kotak Machine → Agents → Nested Chats** — grup mesin (*Ubuntu 24.04 Lokal* / *Remote Gateway* / *On-Device Engine*), daftar agen berwarna yang bisa dilipat/dibuka, riwayat chat menjorok dengan garis pandu vertikal, bagian **Pinned**, **Hidden agents** terpisah di luar scroll, dan 3 kerapatan tampilan (*Default*, *Compact*, *Extra compact*).
  - **Command Palette (`⌘K`)** — lompat instan ke halaman, chat, pencarian isi pesan (FTS), aksi cepat, pergantian mode *Reasoning*, *Approval*, *Queue/Steer*, agen, maupun slash skill dari mana saja.
  - **Right Workspace Pane (`Files`, `Review`, `Terminal`, `Items`)** — jelajahi/edit file workspace, lihat *diff* berwarna hijau/merah, jalankan shell Ubuntu/sandbox langsung dari chat, dan salin snippet hasil percakapan.
  - **Halaman Baru: `Library`, `Inbox`, & `Agents`** — **Library** mengindeks blok kode, diff, dokumen markdown, dan file workspace lintas sesi; **Inbox** menyimpan riwayat hasil **Routines**, izin alat, balasan latar belakang, & peringatan dengan badge unread; **Agents** menyediakan tab *Overview*, *History*, dan *Settings* (buat, duplikat, edit model override, hide/show, set default).
  - **Mekanisme `Queue` / `Steer` / `Interrupt` & `Reasoning Effort`** — saat agen sibuk, pesan bisa diantrekan otomatis (**Queue Panel**), diarahkan di tengah langkah lokal (**Steer**), atau langsung memotong (**Cut**); pill `Off / Low / Med / High` diteruskan langsung ke OpenAI/Anthropic/Hermes Gateway; plus **Status Bar** collapsible menampilkan timer live, `tok/s`, meter konteks `%`, workspace, & mode izin alat.
- **Antarmuka Hermes Portal & Protokol Sesi Asli (`v3.0.0`)**:
  - **Palet Resmi Cosmic Navy** — kanvas `#0B0B24`, drawer `#0D0D1E`, komposer 3-baris `#171635` dengan garis aksen spektrum `#AA1515 -> #DDD61C`, aksen `#8585FF`, dan indikator live `#00F279`.
  - **Sidebar Drawer Sesi Live** — navigasi geser menggantikan bottom bar klasik, lengkap dengan pencarian sesi, status engine (*Ubuntu • Live* / *Gateway* / *Lokal*), tombol sinkron, aksi fork/ganti nama/hapus, dan pintasan halaman workspace.
  - **Sinkronisasi Gateway Native (`/api/sessions`)** — mendukung streaming SSE asli dari `NousResearch/hermes-agent` (`run.started`, `assistant.delta`, `assistant.commentary`, `tool.progress`, `tool.started`, `tool.completed`, `tool.failed`, `approval.request`, `assistant.completed`, `run.completed`), persetujuan aksi langsung (`/v1/runs/{id}/approval`), dan pembatalan run (`/v1/runs/{id}/stop`) dengan fallback otomatis ke `/v1/chat/completions`.
- **Fitur Mobile Modern (`v2.1.0`)**:
  - **Mode Live Voice (hands-free)** — siklus otomatis dengar → jawab → baca suara (`TTS`) dengan perintah keluar suara (`"stop"` / `"berhenti"`).
  - **Notifikasi Aksi Langsung & Latar Belakang** — tombol **Setujui / Tolak** langsung dari notifikasi saat agen meminta izin alat di latar belakang, plus notifikasi saat balasan selesai.
  - **WebUI In-App Aman** — buka `Hermes Webapp` (`127.0.0.1:9120`) langsung di dalam aplikasi (allowlist host, navigasi Back, tanpa akses file lokal).
  - **Persona Agen, Model Favorit & Insight Sesi** — profil cepat (*Hermes*, *Coder Linux*, *Riset Cepat*), bintang model favorit, meter konteks & ringkasan sesi (pesan/tool/token), serta opsi **Autostart Gateway Linux**.
  - **Shortcut Ikon Aplikasi, Share Gambar & Cek Update** — tahan ikon aplikasi untuk *Obrolan Baru*, *Ubuntu Linux*, atau *Live Voice*; bagikan teks/gambar dari aplikasi lain langsung ke komposer (tidak terkirim otomatis); dan cek rilis terbaru langsung dari GitHub di Setelan.

## Build Lokal

Prasyarat: JDK 17+, Android SDK (`compileSdk 35`, `build-tools 35.0.0`), Gradle 8.8+.

```bash
gradle testDebugUnitTest assembleDebug
```

Untuk build rilis teroptimasi (R8 minify + shrink resources):

```bash
gradle assembleRelease
```

## Lisensi & Atribusi

Kode aplikasi dirilis dengan lisensi [MIT](LICENSE). Atribusi komponen biner pihak ketiga tersedia di [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

