# Third-Party Notices

This application bundles the following prebuilt `arm64-v8a` native binaries in `app/src/main/jniLibs/arm64-v8a/` to provide a self-contained non-root Linux execution layer (`PRoot`) without requiring Termux:

1. **PRoot** (`libproot.so`, `libproot-loader.so`)
   - Package: `proot` `5.1.107.106` (`aarch64`, Termux official repository)
   - Source: https://github.com/termux/proot
   - Package SHA-256 (`proot_5.1.107.106_aarch64.deb`): `0ac16044ed235e085e9f18ad834ae96220ef46d60a81449b60a65aa18de7c5fa`
   - License: GNU General Public License v2.0 (GPL-2.0)
   - Modifications: ELF `RUNPATH` set to `$ORIGIN` and `DT_NEEDED` entry `libtalloc.so.2` renamed to `libtalloc.so` using `patchelf` 0.18.0 for Android `nativeLibraryDir` loading compatibility.

2. **talloc** (`libtalloc.so`)
   - Package: `libtalloc` `2.6.0` (`aarch64`, Termux official repository)
   - Source: https://talloc.samba.org/
   - Package SHA-256 (`libtalloc_2.6.0_aarch64.deb`): `9e1a28ccd53d96cf3f45ee51275f006f642cada4ee551dc38a1a96d4978d753d`
   - License: GNU General Public License v3.0 (GPL-3.0, as packaged in Termux `usr/share/doc/libtalloc/copyright`)
   - Modifications: ELF `SONAME` set to `libtalloc.so` and Termux `RUNPATH` removed using `patchelf` 0.18.0.

3. **libandroid-shmem** (`libandroid-shmem.so`)
   - Package: `libandroid-shmem` `0.7` (`aarch64`, Termux official repository)
   - Source: https://github.com/termux/libandroid-shmem
   - Package SHA-256 (`libandroid-shmem_0.7_aarch64.deb`): `0da3a24d558b93c92bcf8d611e0826a99ff96e396b148e6cdf33b47c47c57ff6`
   - License: BSD 3-Clause License (Copyright (c) 2013 Sergii Pylypenko; Copyright (c) 2017 Fredrik Fornwall)
   - Modifications: Termux `RUNPATH` removed using `patchelf` 0.18.0.

## Downloaded On-Device (Not Bundled in APK)

- **Ubuntu Base 24.04.5 LTS ARM64** (`ubuntu-base-24.04.5-base-arm64.tar.gz`) — downloaded directly from Canonical (`https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/ubuntu-base-24.04.5-base-arm64.tar.gz`, SHA-256 `a91d5a93010193712d346d761372b7c9db6dfcf093893161c64ca107f05914f2`) under Ubuntu/Debian component licenses.
- **NousResearch/hermes-agent** — cloned directly from `https://github.com/NousResearch/hermes-agent.git` under the MIT License.

## Design & Palette Inspiration

- **Hy4ri/hermes-mobile** (`https://github.com/Hy4ri/hermes-mobile`, Apache License 2.0) — navigation grouping (`Converse / Automate / Configure / Inspect`), Slate Teal/Monochrome/Gruvbox/Nord/Garnet/AMOLED color palette references, and mobile-first Models/Skills Hub/Cron/Chat control layout patterns. All application code in this repository is written natively in Kotlin/Compose for this project.
- **ccch1mneyyy/dsh-go** (`https://github.com/ccch1mneyyy/dsh-go`, AGPL-3.0) — conceptual feature inspiration only (no source code copied or reused): collapsible completed step summaries, reply style/font size reading options, Simple Mode navigation filtering, one-tap host switching, hide-in-Recents privacy toggle, and Ubuntu common-tools/proxy ergonomics. All implementation in Hermes Native is original Kotlin/Compose code under the MIT License.
