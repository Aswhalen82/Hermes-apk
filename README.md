<div align="center">

# Hermes Native for Android

**Klien AI Agent & Runtime Ubuntu 24.04 ARM64 Native di Android**

Dibangun dengan **Kotlin** dan **Jetpack Compose (Material 3)** untuk menghadirkan pengalaman kontrol **Hermes Agent** yang cepat, rapi, dan mandiri — baik sebagai agen on-device, gateway lokal berbasis **Ubuntu 24.04.5 LTS**, maupun klien **Remote Gateway**.

[![Latest Release](https://img.shields.io/github/v/release/Aswhalen82/Hermes-apk?style=flat-square&color=80D5D2&labelColor=0F1416)](https://github.com/Aswhalen82/Hermes-apk/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/Aswhalen82/Hermes-apk/android-release.yml?style=flat-square&label=Release%20CI&color=81D692&labelColor=0F1416)](https://github.com/Aswhalen82/Hermes-apk/actions)
[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(arm64--v8a)-A3C9EC?style=flat-square&labelColor=0F1416)](https://github.com/Aswhalen82/Hermes-apk/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&labelColor=0F1416)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&labelColor=0F1416)](https://developer.android.com/compose)
[![License](https://img.shields.io/badge/License-MIT-E5E7EB?style=flat-square&labelColor=0F1416)](LICENSE)

[Unduh Rilis Terbaru](https://github.com/Aswhalen82/Hermes-apk/releases/latest) • [Laporkan Kendala](https://github.com/Aswhalen82/Hermes-apk/issues) • [Atribusi Pihak Ketiga](THIRD_PARTY_NOTICES.md)

</div>

---

## Ringkasan

**Hermes Native** menghadirkan antarmuka *Mobile Control* modern untuk **[NousResearch/hermes-agent](https://github.com/NousResearch/hermes-agent)** langsung di perangkat Android `arm64-v8a`. Aplikasi tetap ringan (~2 MB) dengan arsitektur modular: jalankan agen langsung dari endpoint model kompatibel, sambungkan ke server Hermes eksternal, atau pasang runtime **Ubuntu 24.04.5 LTS ARM64** asli di dalam aplikasi — mendukung perangkat **Non-Root (`PRoot`)** tanpa Termux maupun **Root (`Native Chroot`)**.

## Mode Operasi

| Mode | Kebutuhan | Mekanisme | Cocok Untuk |
| --- | --- | --- | --- |
| **On-Device Agent** | Endpoint model + koneksi internet | Mesin agen native Kotlin dengan tool lokal, SQLite, MCP, memori, & skill | Pemakaian harian cepat & hemat ruang |
| **Ubuntu 24.04 Lokal (`PRoot`)** | Android `arm64-v8a` (Non-Root), ~2,5 GB ruang kosong | Pustaka `PRoot` bawaan menjalankan `NousResearch/hermes-agent` asli di `127.0.0.1:8642` | Pengalaman penuh tanpa root & tanpa Termux |
| **Ubuntu 24.04 Lokal (`Chroot`)** | Perangkat rooted (`Magisk` / `KernelSU` / `APatch`) | Eksekusi native `chroot` langsung tanpa overhead emulasi | Performa maksimum di perangkat rooted |
| **Remote Gateway** | Server Hermes aktif (LAN / VPS / Tunnel) | Sinkronisasi protokol sesi native `/api/sessions`, SSE live, approval & stop | Mengontrol mesin desktop/server dari HP |

## Fitur Utama

### 1. Antarmuka Mobile Control & Tema Adaptif
- **Kanvas Chat Minimalis** — bilah atas bersih dengan emblem Hermes baru, area percakapan lega, meter konteks tipis tepat di atas komposer, dan komposer kapsul dengan tombol lampiran `+`, pemilih model & *Reasoning Effort*, serta tombol bulat pintar (*Mic / Send / Stop*).
- **Navigasi Terkelompok (`AI Agent Control`)** — sidebar rapi (**CONVERSE**: `Chat`, `History`, `Profiles`, `Inbox` • **AUTOMATE**: `Cron`, `Kanban`, `Library` • **CONFIGURE**: `Skills`, `Models`, `Memory & MCP` • **INSPECT**: `Agent Hub`, `Gateway & Ubuntu`, `Logs`, `Processes`, `Analytics`, `Files` • pintasan `Settings`).
- **Layout Responsif Tablet & Layar Lebar** — otomatis beralih ke *split pane* sejajar pada layar `>= 840dp` dengan **Workspace Pane** (`Files`, `Review`, `Terminal`, `Items`).
- **11 Tema + Material You** — default **Slate Teal** gelap/terang, *Monochrome*, *Gruvbox*, *Catppuccin*, *Nord*, *Garnet*, *AMOLED Black*, *Cosmic Navy*, *Classic Amber*, *GitHub Light*, serta dukungan warna dinamis Android 12+.
- **Adaptive Icon & Ikon Notifikasi Monokrom** — ikon aplikasi vektor baru bergaya *Slate Teal* dengan dukungan *themed icon* Android 13+ dan ikon status bar monokrom yang tajam.

### 2. Multi-Agent Hub di Ubuntu 24.04 (`v5.3.0`)
Kelola berbagai agen CLI dan antarmuka web lokal di dalam sandbox Ubuntu 24.04 ARM64 langsung dari menu **Agent Hub**:
- **DeepSeek Harness (`dsh`)** — `@deepseek-ai/dsh` (Node.js 22 LTS, *Start/Stop Web UI* lokal di `127.0.0.1:3080` langsung di *in-app* WebView)
- **OpenCode v2 (`opencode`)** — `@opencode/cli` (coding agent terminal multi-provider)
- **Claude Code (`claude`)** — `@anthropic-ai/claude-code`
- **OpenAI Codex CLI (`codex`)** — `@openai/codex`
- **Gemini CLI (`gemini`)** — `@google/gemini-cli`
- **Aider (`aider`)** — `aider-chat` melalui `uv` (Python terisolasi)
- Dilengkapi pemasangan otomatis **Node.js 22 LTS**, tombol *Pasang / Update / Uji CLI / Hapus*, filter status, dan lencana jumlah agen terpasang di sidebar.

### 3. Mesin Agen & Produktivitas
- **Mekanisme `Queue` / `Steer` / `Interrupt`** — kirim pesan susulan saat agen sibuk untuk diantrekan otomatis, diarahkan di tengah langkah lokal, atau memotong eksekusi.
- **Kontrol `Reasoning Effort`** — sakelar `Off / Low / Med / High` yang diteruskan ke endpoint yang mendukung.
- **Auto-Fetch Model, Custom Endpoint & Sinkronisasi Ubuntu** — tambahkan provider preset maupun endpoint OpenAI-compatible kustom langsung dari **Models** atau **Settings**, deteksi otomatis daftar model (`/v1/models` & fallback `/api/tags` Ollama), dan sinkronkan konfigurasi `model:` (`provider`, `base_url`, `default`) secara otomatis ke `/root/.hermes/` di Ubuntu.
- **Rencana Live, Delegasi & Kompresi** — `todo_write` / `todo_read`, dialog klarifikasi `clarify`, delegasi sub-agen `delegate_task`, manajemen proses background, dan kompresi konteks (`/compress`).
- **Memori, Skills Hub & MCP** — editor `SOUL.md` / `USER.md` / `MEMORY.md` dengan *diff* inline, **Skills Hub** (`Installed | Browse Hub`) terhubung ke katalog `SKILL.md` resmi `NousResearch/hermes-agent`, dan dukungan server **MCP** (*Streamable HTTP*).
- **Otomatisasi & Inspeksi** — penjadwalan **Cron** via `WorkManager`, papan tugas **Kanban**, **Library** lintas sesi (kode, diff, dokumen, file workspace), **Inbox** aktivitas, **Analytics**, **Command Palette**, serta **WebUI in-app** aman (`127.0.0.1:9120` & `127.0.0.1:3080`).
- **Suara & Integrasi Android** — mode *Live Voice* (*SpeechRecognizer* & *TextToSpeech* lazy-init), notifikasi izin alat (*Setujui / Tolak* langsung dari panel notifikasi), *App Shortcuts* (tekan lama ikon), dan *Share Intent* teks/gambar.

### 4. Stabilitas, Pembaruan Aman & Diagnostik (`v5.2.x`–`v5.3.0`)
- **Perlindungan Upgrade, R8 & Layar Laporan Crash Terisolasi** — aturan optimasi rilis menyeluruh untuk model data, enum, service, dan worker; pemulihan konfigurasi bertahap; serta layar laporan crash terpisah (`:crash`) dengan tombol **Salin Error** & **Reset Setelan**.
- **Inisialisasi Fault-Tolerant** — urutan deklarasi properti diuji otomatis sebelum rilis, *TextToSpeech* diinisialisasi malas saat dipakai, dan pemindaian workspace/memori dipindahkan ke *background thread* agar layar pertama tampil cepat.
- **Banner Pemulihan & Pencatat Crash Lokal (`Logs`)** — bila sesi sebelumnya berhenti tak terduga, banner tenang muncul di atas chat dengan pintasan sekali ketuk ke **Logs → Last Crash Log** (salin/hapus stacktrace).
- **Kenyamanan Baca, Mode Sederhana & Privasi** — lipatan langkah selesai (`StepGroupCard`), pilihan gaya balasan (*Polos / Kartu / Garis Sisi*), pengatur ukuran teks chat, **Mode Sederhana** di sidebar, sakelar **Lokal / Ubuntu / Remote** sekali ketuk, indikator host aktif di bilah atas chat, *bagikan* balasan/chat, tombol lompat ke bawah, opsi sembunyikan pratinjau di *Recents*, serta pintasan **Alat Umum** & *Network Proxy* opsional di **Gateway & Ubuntu**.

## Arsitektur Sistem

```mermaid
flowchart TD
    UI["Jetpack Compose UI (Material 3)"] --> VM["MainViewModel & StateFlow"]
    VM --> LOCAL["On-Device Agent Engine"]
    VM --> LINUX["UbuntuRuntimeManager (PRoot / Chroot)"]
    VM --> REMOTE["HermesSessionApiClient (SSE & /api/sessions)"]
    LOCAL --> TOOLS["ToolRegistry (Workspace, Search, Patch, Process, MCP)"]
    LOCAL --> LLM["ProviderRouter (Failover & Streaming)"]
    LINUX --> GW["Local Hermes Gateway (127.0.0.1:8642)"]
    GW --> FG["HermesLinuxService (Foreground Service)"]
    VM --> DB["SQLite (WAL) • Memory • Skills • Cron • Inbox • Kanban"]
```

## Persyaratan Sistem

- **OS**: Android 8.0 Oreo (`minSdk 26`) atau lebih baru (`targetSdk 35`)
- **Arsitektur CPU**: `arm64-v8a` (64-bit ARM)
- **Ruang Penyimpanan**:
  - ~15 MB untuk aplikasi dasar (mode On-Device / Remote Gateway)
  - Minimal **2,5 GB** ruang kosong disarankan jika memasang runtime **Ubuntu 24.04.5 LTS** lokal

## Mulai Cepat

1. Unduh berkas APK rilis terbaru dari halaman [GitHub Releases](https://github.com/Aswhalen82/Hermes-apk/releases/latest) dan pasang di perangkat Android Anda.
2. Pilih cara menjalankan Hermes:
   - **API / Provider**: buka **Models** atau **Settings**, tambahkan endpoint & autentikasi provider, lalu tekan **Fetch Models**.
   - **Ubuntu 24.04 Lokal**: buka **Gateway & Ubuntu**, pilih mode **Non-Root (`PRoot`)** atau **Root (`Chroot`)**, jalankan wizard 4 langkah (disarankan memakai Wi-Fi), lalu ketuk **Hubungkan ke Chat**.
   - **Remote Gateway**: atur alamat server Hermes di **Settings** untuk sinkronisasi sesi langsung.
3. Mulai percakapan di **Chat**, gunakan tanda `/` untuk perintah cepat, atau buka **Command Palette** dari menu `⋮`.

## Perintah Slash Bawaan

`/new` • `/sessions` • `/fork` • `/rename` • `/retry` • `/compress` • `/todo` • `/goal` • `/model` • `/skin` • `/accent` • `/export` • `/help`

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

## Struktur Proyek

```text
app/src/main/
├── assets/linux/        # Skrip bootstrap, instalasi, gateway, & pembaruan Ubuntu 24.04
├── java/com/hermes/nativeagent/
│   ├── core/
│   │   ├── agent/       # AgentEngine, PromptBuilder, ContextCompressor, SlashCommands
│   │   ├── cron/        # Penjadwalan & CronWorker (WorkManager)
│   │   ├── desktop/     # Inbox, Kanban, LibraryExtractor, BusySubmitResolver
│   │   ├── env/         # Deteksi Root/Non-Root & ExecutionProfile
│   │   ├── linux/       # UbuntuRuntimeManager, HermesLinuxService, TarGzExtractor
│   │   ├── llm/         # ProviderRouter, ModelFetcher, Gateway & Session API client
│   │   ├── memory/      # Memori persisten (SOUL/USER/MEMORY.md)
│   │   ├── notify/      # Notifikasi aksi langsung & penyelesaian balasan
│   │   ├── skills/      # SkillManager & OfficialSkillCatalog
│   │   ├── tools/       # ToolRegistry, Builtin/Parity/MCP tools, ApprovalGate
│   │   └── update/      # Pemeriksa pembaruan GitHub Releases
│   ├── data/            # Database SQLite, model, preferensi, penyimpanan terenkripsi
│   └── ui/              # Komponen, layar Compose, navigasi, tema, & ViewModel
└── res/                 # Adaptive icon, monochrome icon, notifikasi, tema, & shortcuts
```

## Pemecahan Masalah

- **Aplikasi tiba-tiba tertutup pada perangkat tertentu**: buka ulang aplikasi lalu periksa **Logs → Last Crash Log**. Salin stacktrace tersebut dan lampirkan pada [Issue baru](https://github.com/Aswhalen82/Hermes-apk/issues).
- **Instalasi Ubuntu berhenti di langkah unduh**: pastikan koneksi Wi-Fi stabil, ruang kosong >= 2,5 GB, dan periksa detail diagnosa di panel log **Gateway & Ubuntu**.
- **Pengenalan suara atau TTS tidak aktif**: pastikan izin mikrofon diberikan dan perangkat memiliki layanan suara sistem yang aktif.

## Lisensi & Atribusi

- Kode sumber aplikasi dirilis di bawah lisensi **[MIT](LICENSE)**.
- Informasi komponen pihak ketiga dan inspirasi desain antarmuka tercantum lengkap pada **[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)**.
