<div align="center">

<img src="docs/assets/hermes-icon.png" width="116" height="116" alt="Hermes Native Icon" />

# Hermes Native for Android

**Klien AI Agent & Runtime Ubuntu 24.04 ARM64 Native di Android**

Aplikasi Android modern berbasis **Kotlin** dan **Jetpack Compose (Material 3)** untuk mengoperasikan **[NousResearch/hermes-agent](https://github.com/NousResearch/hermes-agent)** serta berbagai agen coding CLI/WebUI langsung dari perangkat `arm64-v8a`.

[![Latest Release](https://img.shields.io/github/v/release/Aswhalen82/Hermes-apk?style=flat-square&label=Release&color=80D5D2&labelColor=0F1416)](https://github.com/Aswhalen82/Hermes-apk/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/Aswhalen82/Hermes-apk/android-build.yml?style=flat-square&label=CI&color=81D692&labelColor=0F1416)](https://github.com/Aswhalen82/Hermes-apk/actions)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20%28arm64--v8a%29-A3C9EC?style=flat-square&labelColor=0F1416)](https://github.com/Aswhalen82/Hermes-apk/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&labelColor=0F1416)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose-Material%203-4285F4?style=flat-square&labelColor=0F1416)](https://developer.android.com/compose)
[![License](https://img.shields.io/badge/License-MIT-E5E7EB?style=flat-square&labelColor=0F1416)](LICENSE)

<br />

[Unduh APK Terbaru](https://github.com/Aswhalen82/Hermes-apk/releases/latest) ·
[Mode Operasi](#mode-operasi) ·
[Multi-Agent Hub](#multi-agent-hub) ·
[Arsitektur](#arsitektur-sistem) ·
[Mulai Cepat](#mulai-cepat) ·
[Build](#build-dari-source) ·
[Issues](https://github.com/Aswhalen82/Hermes-apk/issues)

</div>

---

## Ringkasan

**Hermes Native** dirancang sebagai pusat kendali mobile yang ringan (~2 MB) dan mandiri untuk alur kerja AI agent di Android. Pengguna dapat memilih mode **On-Device Agent**, menjalankan **Ubuntu 24.04.5 LTS ARM64** asli di dalam aplikasi (**Non-Root `PRoot`** tanpa Termux maupun **Root `Chroot`**), atau terhubung ke server **Remote Gateway**.

Seluruh antarmuka memakai pendekatan *Mobile Control*: bersih, responsif untuk layar ponsel maupun tablet (`>= 840dp`), mendukung tema adaptif **Slate Teal**, serta dilengkapi **Agent Hub** untuk memasang dan menjalankan ekosistem agen CLI modern dalam satu lingkungan Linux terisolasi.

---

## Mode Operasi

| Mode | Kebutuhan Perangkat | Mekanisme | Rekomendasi Penggunaan |
| :--- | :--- | :--- | :--- |
| **On-Device Agent** | Android 8.0+ & koneksi internet | Mesin agen native Kotlin dengan SQLite, MCP, memori, & skill lokal | Pemakaian harian cepat & hemat penyimpanan |
| **Ubuntu Lokal (`PRoot`)** | `arm64-v8a` (Non-Root), ~2,5 GB kosong | Pustaka `PRoot` bawaan menjalankan `hermes-agent` asli di `127.0.0.1:8642` | Pengalaman Linux penuh tanpa root & tanpa Termux |
| **Ubuntu Lokal (`Chroot`)** | Perangkat rooted (`Magisk` / `KernelSU` / `APatch`) | Eksekusi `chroot` native tanpa overhead emulasi | Performa maksimum pada perangkat rooted |
| **Remote Gateway** | Server Hermes aktif (LAN / VPS / Tunnel) | Protokol `/api/sessions` dengan streaming SSE, izin alat, & kontrol stop | Mengendalikan instance desktop atau server dari HP |

---

## Multi-Agent Hub

Melalui menu **Agent Hub** di sidebar, runtime Ubuntu 24.04 ARM64 dapat memasang, memperbarui, memeriksa versi, menjalankan, dan menghapus agen berikut secara langsung:

| Agen | Paket Upstream | Runtime | Antarmuka |
| :--- | :--- | :--- | :--- |
| **Hermes Agent** | `NousResearch/hermes-agent` | Python (`uv`) | Gateway `:8642` & WebUI `:9120` |
| **DeepSeek Harness (`dsh`)** | `@deepseek-ai/dsh` | Node.js 22 LTS | CLI & WebUI in-app `:3080` |
| **OpenCode v2** | `@opencode/cli` | Node.js 22 LTS | Terminal TUI multi-provider |
| **Claude Code** | `@anthropic-ai/claude-code` | Node.js 22 LTS | Terminal CLI |
| **OpenAI Codex CLI** | `@openai/codex` | Node.js 22 LTS | Terminal CLI |
| **Gemini CLI** | `@google/gemini-cli` | Node.js 22 LTS | Terminal CLI |
| **Aider** | `aider-chat` | Python 3.12 (`uv`) | Terminal pair-programming (Git) |

> **Catatan:** Runtime `Node.js 22 LTS` disiapkan otomatis bila belum tersedia. Proses unduhan awal memerlukan koneksi internet stabil dan ruang penyimpanan yang cukup.

---

## Fitur Utama

### Antarmuka & Pengalaman Mobile
- **Kanvas Chat Minimalis** — bilah atas ringkas dengan indikator host aktif (`Lokal` / `Ubuntu` / `Remote`), meter konteks tipis tepat di atas komposer, dan komposer kapsul dengan tombol lampiran `+`, pemilih model, *Reasoning Effort*, serta tombol bulat adaptif (*Mic / Send / Stop*).
- **Sidebar Terkelompok** — `CONVERSE` (`Chat`, `History`, `Profiles`, `Inbox`) · `AUTOMATE` (`Cron`, `Kanban`, `Library`) · `CONFIGURE` (`Skills`, `Models`, `Memory & MCP`) · `INSPECT` (`Agent Hub`, `Gateway & Ubuntu`, `Logs`, `Processes`, `Analytics`, `Files`) · pintasan `Settings`.
- **Mode Tablet & Split-Pane** — otomatis menampilkan panel navigasi tetap dan **Workspace Pane** (`Files`, `Review`, `Terminal`, `Items`) pada layar `>= 840dp`.
- **11 Tema & Material You** — *Slate Teal* (default gelap/terang), *Monochrome*, *Gruvbox*, *Catppuccin*, *Nord*, *Garnet*, *AMOLED Black*, *Cosmic Navy*, *Classic Amber*, *GitHub Light*, ditambah warna dinamis Android 12+.
- **Kenyamanan Baca & Privasi** — lipatan otomatis langkah selesai (`StepGroupCard`), gaya balasan (*Polos / Kartu / Garis Sisi*), pengatur ukuran teks chat, **Mode Sederhana**, tombol lompat ke bawah, opsi sembunyikan pratinjau di *Recents*, dan dukungan *themed icon* Android 13+.

### Mesin Agen, Provider & Sinkronisasi Ubuntu
- **Multi-Provider & Custom Endpoint** — tambahkan preset (*OpenRouter*, *Nous Portal*, *OpenAI*, *Anthropic*, *Gemini*, *Mistral*, *Groq*, *DeepSeek*, *Ollama*) maupun endpoint OpenAI-compatible kustom langsung dari **Models** atau **Settings**, lengkap dengan deteksi model otomatis (`/v1/models` & fallback `/api/tags`).
- **Sinkronisasi Otomatis ke Ubuntu** — normalisasi Base URL, penulisan aman konfigurasi `model:` (`default`, `provider`, `base_url`) ke `/root/.hermes/config.yaml`, dan penyelarasan variabel lingkungan lokal ke `/root/.hermes/.env` (`0600`) dengan penyensoran kredensial pada log terminal.
- **Kontrol Eksekusi Lanjutan** — mekanisme `Queue` / `Steer` / `Interrupt` saat agen sibuk, sakelar *Reasoning Effort* (`Off / Low / Med / High`), failover provider otomatis, rencana live (`todo_write`), klarifikasi interaktif (`clarify`), delegasi sub-agen (`delegate_task`), dan kompresi konteks (`/compress`).
- **Memori, Skills Hub & MCP** — editor `SOUL.md` / `USER.md` / `MEMORY.md` dengan pratinjau *diff*, **Skills Hub** (`Installed | Browse Hub`) terhubung ke katalog `SKILL.md` resmi, serta integrasi **MCP** (*Streamable HTTP*).
- **Otomatisasi & Integrasi Android** — penjadwalan **Cron** (`WorkManager`), papan **Kanban**, **Library** artefak lintas sesi, **Inbox**, **Analytics**, **Command Palette**, *WebUI in-app* khusus loopback (`127.0.0.1:9120` & `127.0.0.1:3080`), *Live Voice*, notifikasi izin interaktif, *App Shortcuts*, *Share Intent*, serta opsi *Network Proxy* Ubuntu.

### Stabilitas & Diagnostik
- **Pembaruan Aman & Proteksi R8** — aturan optimasi rilis menyeluruh untuk model data, enum, service, dan worker; pemulihan konfigurasi bertahap untuk menjaga kompatibilitas upgrade lintas versi.
- **Pelapor Crash Terisolasi** — proses terpisah (`:crash`) menangkap error fatal lebih dini tanpa bergantung pada Compose/ViewModel/database, lengkap dengan aksi **Salin Error**, **Reset Setelan & Coba Lagi**, dan **Buka Ulang**.
- **Inisialisasi Terlindungi** — urutan deklarasi properti divalidasi oleh unit test otomatis, *TextToSpeech* diinisialisasi *lazy* saat dibutuhkan, serta pemindaian workspace berjalan di *background thread*.

---

## Arsitektur Sistem

```mermaid
flowchart TD
    UI["Jetpack Compose UI (Material 3)"] --> VM["MainViewModel & StateFlow"]
    VM --> LOCAL["On-Device Agent Engine"]
    VM --> LINUX["UbuntuRuntimeManager (PRoot / Chroot)"]
    VM --> REMOTE["HermesSessionApiClient (SSE & /api/sessions)"]
    LOCAL --> TOOLS["ToolRegistry (Workspace, Search, Patch, Process, MCP)"]
    LOCAL --> LLM["ProviderRouter (Failover & Streaming)"]
    LINUX --> SYNC["UbuntuProviderConfigBuilder & sync-provider.sh"]
    LINUX --> HUB["ExternalAgentCatalog & manage-agent.sh"]
    LINUX --> GW["Local Hermes Gateway (:8642) & DSH Web (:3080)"]
    GW --> FG["HermesLinuxService (Foreground Service)"]
    VM --> DB["SQLite (WAL) · Memory · Skills · Cron · Inbox · Kanban"]
    APP["HermesApp"] --> CRASH["CrashReportActivity (:crash)"]
```

---

## Persyaratan Sistem

| Komponen | Minimum | Rekomendasi |
| :--- | :--- | :--- |
| **Sistem Operasi** | Android 8.0 Oreo (`minSdk 26`) | Android 12+ (`targetSdk 35`) |
| **Arsitektur CPU** | `arm64-v8a` (64-bit ARM) | `arm64-v8a` |
| **Penyimpanan (Dasar)** | ~15 MB | 100 MB (workspace & riwayat) |
| **Penyimpanan (Ubuntu + Agen)** | ~2,5 GB | 4 GB+ (Node 22 + paket agen) |

---

## Mulai Cepat

1. **Pasang APK** — unduh rilis terbaru dari [GitHub Releases](https://github.com/Aswhalen82/Hermes-apk/releases/latest) dan instal pada perangkat `arm64-v8a`.
2. **Atur Koneksi Model** — buka **Models** → ketuk **`+ Tambah Provider`** (pilih preset atau *Custom OpenAI-Compatible*), lalu gunakan tombol sinkron untuk memuat daftar model.
3. **Jalankan Ubuntu (Opsional)** — buka **Gateway & Ubuntu**, pilih **Non-Root (`PRoot`)** atau **Root (`Chroot`)**, selesaikan wizard 4 langkah (disarankan memakai Wi-Fi), ketuk **Sinkron ke Ubuntu**, lalu **Hubungkan ke Chat**.
4. **Pasang Agen Tambahan (Opsional)** — buka **Agent Hub** untuk memasang `dsh`, `opencode`, `claude`, `codex`, `gemini`, atau `aider`.
5. **Mulai Bekerja** — gunakan tanda `/` di **Chat** untuk perintah cepat, atau buka **Command Palette** melalui menu `⋮`.

---

## Perintah Slash

| Perintah | Fungsi | Perintah | Fungsi |
| :--- | :--- | :--- | :--- |
| `/new` | Buat sesi percakapan baru | `/todo` | Lihat atau kelola daftar rencana aktif |
| `/sessions` | Buka daftar riwayat sesi | `/goal` | Tetapkan tujuan sesi saat ini |
| `/fork` | Gandakan percakapan dari titik aktif | `/model` | Ganti model aktif secara cepat |
| `/rename` | Ubah judul sesi | `/skin` | Ganti tema tampilan |
| `/retry` | Ulangi giliran asisten terakhir | `/accent` | Ubah warna aksen |
| `/compress` | Ringkas riwayat untuk hemat konteks | `/export` | Salin percakapan dalam format Markdown |
| `/help` | Tampilkan daftar perintah lengkap | | |

---

## Build dari Source

Prasyarat: **JDK 17+**, **Android SDK** (`compileSdk 35`, `build-tools 35.0.0`), dan **Gradle 8.8+**.

```bash
# Clone repositori
git clone https://github.com/Aswhalen82/Hermes-apk.git
cd Hermes-apk

# Jalankan unit test & build debug
gradle testDebugUnitTest assembleDebug

# Build rilis teroptimasi (R8 minify + shrink resources)
gradle assembleRelease
```

---

## Struktur Proyek

```text
app/src/main/
├── assets/linux/        # bootstrap-env, install-hermes, sync-provider, manage-agent, gateway
├── java/com/hermes/nativeagent/
│   ├── CrashReportActivity.kt   # Pelapor crash terisolasi (proses :crash)
│   ├── core/
│   │   ├── agent/       # AgentEngine, PromptBuilder, ContextCompressor, SlashCommands
│   │   ├── cron/        # Penjadwalan & CronWorker (WorkManager)
│   │   ├── desktop/     # Inbox, Kanban, LibraryExtractor, BusySubmitResolver
│   │   ├── env/         # Deteksi Root/Non-Root & ExecutionProfile
│   │   ├── linux/       # UbuntuRuntimeManager, ProviderConfigBuilder, ExternalAgentCatalog
│   │   ├── llm/         # ProviderRouter, ModelFetcher, Gateway & Session API client
│   │   ├── memory/      # Memori persisten (SOUL / USER / MEMORY.md)
│   │   ├── notify/      # Notifikasi izin alat interaktif & penyelesaian balasan
│   │   ├── skills/      # SkillManager & OfficialSkillCatalog
│   │   ├── tools/       # ToolRegistry, Builtin / Parity / MCP tools, ApprovalGate
│   │   └── update/      # Pemeriksa pembaruan GitHub Releases
│   ├── data/            # Database SQLite (WAL), model, preferensi, penyimpanan lokal aman
│   └── ui/              # Komponen, AgentHub, Models, Linux, Chat, navigasi, tema, ViewModel
└── res/                 # Adaptive icon, monochrome icon, notifikasi, tema, & shortcuts
docs/assets/             # Ikon vektor (SVG) & raster (PNG) untuk dokumentasi
```

---

## Pemecahan Masalah

- **Aplikasi berhenti mendadak** — salin detail error dari layar **Laporan Crash** (atau **Logs → Last Crash Log**), lalu lampirkan pada [Issue baru](https://github.com/Aswhalen82/Hermes-apk/issues).
- **Provider kustom belum terbaca oleh Hermes Ubuntu** — buka **Models**, pastikan Base URL & model benar, ketuk **Sinkron ke Ubuntu**, lalu tekan **Restart GW** jika Gateway sedang aktif.
- **Instalasi Ubuntu atau agen Node gagal** — pastikan koneksi Wi-Fi stabil, ruang kosong memadai (`>= 2,5 GB`), dan periksa detail diagnostik pada **Gateway & Ubuntu → Log Terminal**.
- **Suara / TTS tidak aktif** — berikan izin mikrofon dan pastikan layanan pengenalan/sintesis suara bawaan perangkat aktif.

---

## Lisensi & Atribusi

- Dirilis di bawah lisensi **[MIT](LICENSE)**.
- Informasi lisensi komponen pihak ketiga dan inspirasi desain antarmuka tersedia di **[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)**.
