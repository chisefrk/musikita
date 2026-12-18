# Noctone v8 — Allowlist sisa penyebutan Metrolist/Musikita (2026-12-17)

Grep semua permukaan (strings 68 locale, Kotlin, Swift, manifest, res, fastlane,
workflows, scripts, packaging, aur): Metrolist/Musikita user-facing di luar
kategori di bawah = 0.

## A. Atribusi GPL / kredit (wajib dipertahankan)
- `credits_license_desc` — semua locale: "Noctone is based on Metrolist and licensed under GPL-3.0" (terlokalisasi).
- `credits_creator` — semua locale: "Creator of Metrolist" (terlokalisasi).
- `account_menu_license` (values): "GPL-3.0 MetrolistGroup".
- `iosApp/iosApp.swift:2` header copyright "Metrolist Project (C) 2026".
- `androidApp/src/main/res/drawable/shuffle.xml:1` komentar provenance.
- README: 27 penyebutan, semua atribusi (terverifikasi audit v7).

## B. Faktual migrasi (teks UI tentang data lama, bukan brand aktif)
- `onboarding_migration_description` — semua locale: menemukan database Metrolist mandiri untuk dimigrasi.
- `LegacySettingsMigration.kt:573` cek default lama "Visit Musikita".
- `AudioCacheManager.kt:683,708,2000,2001` folder legacy Metrolist/Musikita Downloads+Cache (baca-migrasi).
- `backup_rules.xml` / `data_extraction_rules.xml`: exclude folder legacy Metrolist + Musikita (Downloads/Cache) di samping Noctone.
- `LegacyDesktopDataMigration.kt`, `MatugenPalette.kt` (fallback path lama), `HistoryRepository` (~/.metrolist/history.db baca legacy), `MusicDatabase.ios.kt` + `GlyphmindStorage.ios.kt` + `iosApp.swift:38` (pindah file lama), `IosAutomaticBackupBridge.kt` (migrasi folder backup lama), `ListenTogetherState` legacyFile.
- `deleteSharedPreferences("metrolist_onboarding")`, tabel SQL `metrolist_data_repairs`.

## C. Identifier internal / kontrak eksternal (bukan teks user-facing)
- Package/namespace `com.metrolist.*`, `applicationId com.chisefrk.musikita`, repo `chisefrk/musikita`.
- Skema `metrolist-auth` (kontrak OAuth Discord): AndroidManifest.xml:210, iosApp Info.plist:32.
- Parsing link legacy: skema `metrolist` (iosApp Info.plist:34, iosApp.swift:196), pola host metrolist.cc (iosApp.swift:224), DesktopUrlHandler, faraday registry URL, discordButton2Url legacy-default check.
- iOS: bundle id `com.metrolist.MetrolistApp`, app group, kunci `MetrolistWidgetAppGroupIdentifier` (Info.plist:21, widget Info.plist:23, WidgetSupport.swift:21), kind widget + kunci UserDefaults `MetrolistWidget*` (identitas widget terpasang), nama struct MetrolistWidgets/MetrolistShortcuts/MetrolistApp, `MetrolistPlatform` (API KMP), token build METROLIST_VERSION.
- Secret-store: atribut `com.metrolist.desktop` / `metrolist-settings`, marker persisten `__metrolist_removed__.` / `__metrolist_clear__` (rename = secret yatim).
- Nama kelas internal: MetrolistIcons, MetrolistWidgetManager (komentar widget_expressive.xml:29).
- Dependensi: koordinat MetrolistGroup (innertubex/quackjs).

## D. CI / infrastruktur upstream (bukan permukaan produk)
- Slug proyek Sentry org upstream: `metrolist-kmp`, `project-slug: metrolist` (build-desktop.yml:177,205; reusable-ios-build.yml:287; upload-desktop-sentry:110; reusable-finalize-sentry:35) — fork tidak punya org Sentry sendiri.
- Checkout repo eksternal MetrolistManager + nama file manifest-nya (reusable-windows-manager.yml:36,112,131).
- `packaging/release.json`: pin rilis upstream v14.1.0 basi, direfresh workflow rilis.

## E. Yang SUDAH dibersihkan di v8 (bukan allowlist)
- 5 key strings (no_compatible_devices, equalizer_usage_warning, classic_recommendations_desc(_desktop), support_prompt_message) di semua locale; credits_license_desc diperbarui; rename key tray/menu/discord.
- Prefix backup iOS + staging Android → noctone-backup; folder backup iOS → Noctone + migrasi folder lama.
- Root data desktop/iOS → noctone + migrasi; nama binary/installer/asset → Noctone di semua workflow & packaging (flatpak, AUR, homebrew, winget, nix); updater → repo fork; MPRIS/PipeWire/Bonjour/scheme noctone://; intent actions com.noctone.music.action.*; ISSUE_TEMPLATE → Noctone; nucleus aumid/entry id → Noctone; NSMicrophoneUsageDescription → Noctone.
- Tombol "Putar semua": permukaan Moonlight, glyph play lime.

## F. Addendum 2026-12-18 — penutup vonis Miyu (desktop)
Vonis Miyu 2026-12-17 21:21 WIB: BELUM LOLOS karena (1) file allowlist ini belum
ter-push ke repo (link 404) dan (2) sisa user-facing di desktop. Keduanya
ditutup commit ini:

- File ini sekarang ada di `docs/identity/final/ALLOWLIST-V8.md`.
- `desktopApp/.../Main.kt` dialog error startup: "Noctone cannot initialize…"
  + judul "Noctone startup error" (sebelumnya Metrolist).
- `DesktopVideoLifecycle.kt` header ekspor statistik: "Noctone Video Stats for Nerds".
- `DiscordPlatform.desktop.kt` nama device Discord: "Noctone Desktop".
- Nama file ekspor: `noctone-playback-<timestamp>.txt` (desktop),
  `noctone-diagnostics.txt` (iOS share).
- `DesktopUpdateManager.kt`: pesan error instalasi → Noctone, dan cek launcher
  Windows `app/Noctone.exe` (sebelumnya `app/Metrolist.exe` — tidak cocok dengan
  packageName "Noctone"/workflow yang menghasilkan Noctone.exe).
- `DesktopWebViewStorage.kt` pesan error direktori WebView → Noctone.
- `DesktopBackupRestoreManager.kt` + `IosBackupRestoreManager.kt` pesan validasi backup → "Noctone data".
- `DesktopUpdateManager.kt` cek proses terdaftar `app/Noctone.exe` (kedua titik).

Sisa penyebutan desktop yang terklasifikasi sah (bukan user-facing):
- Header copyright "Metrolist Project (C) 2026" di file Kotlin desktop (atribusi, kategori A).
- Skema `metrolist-auth` + MIME `x-scheme-handler/metrolist-auth`
  (DesktopDiscordRegistration.kt — kontrak OAuth, kategori C).
- Path legacy yang dibaca untuk migrasi: `~/.metrolist/history.db`
  (HistoryRepository.kt:197), folder data lama di LegacyDesktopDataMigration.kt,
  direktori WebView lama `Metrolist/WebView` (DesktopWebViewStorage.kt:35 —
  path data terpasang; rename tanpa migrasi akan mengyatimkan sesi WebView).
- Identifier internal: nama thread ("MetrolistSingleInstance", "Metrolist audio",
  "Metrolist-mDNS"), kelas runtime `MetrolistMenuDelegate`, prefix file temp
  `.metrolist-` / `metrolist-history-import`, konstanta entropi secret
  `MetrolistDesktopSecretsV1` dan komentar header file settings
  "Metrolist desktop settings" (rename entropi = secret terenkripsi yatim),
  log "Metrolist starting up".
- Nama kelas MetrolistIcons (kategori C).

Perubahan addendum ini hanya menyentuh desktop/iOS-share dan dokumen; APK
Android v8 (8.0.0/159, d839b84) tidak berubah.

## Addendum G — cleanup flake.nix + AUR (catatan non-penghalang Miyu, 2026-12-18)

Dikerjakan di branch terpisah setelah PR #1 merge, sesuai urutan aman catatan
Miyu:

- `flake.nix`: description menjadi "Noctone desktop release packages", paket
  `metrolist` menjadi `noctone`, dan program `bin/metrolist` menjadi
  `bin/noctone` (recipe `packaging/nix/package.nix` dan `darwin.nix` sudah
  menghasilkan `bin/noctone`; path lama tidak akan pernah ada).
- `packaging/aur/noctone-bin/PKGBUILD`: ikon kini terpasang sebagai
  `noctone.png` (sebelumnya `metrolist.png` padahal `Icon=noctone`), dan
  maintainer menjadi chisefrk dengan atribusi paket upstream nyxiereal.
- `packaging/aur/noctone-bin/.SRCINFO`: diregenerasi mengikuti PKGBUILD
  (pkgbase/pkgname `noctone-bin`, url repo fork, provides/conflicts noctone).

Klasifikasi tersisa di permukaan packaging:

- `packaging/release.json` masih menunjuk aset rilis stabil upstream
  (MetrolistGroup/Metrolist v14.1.0). File ini hasil generate
  `scripts/generate_distribution.py` dari sebuah rilis stabil; fork belum
  memotong rilis desktop sendiri, jadi pointer ini dipertahankan apa adanya
  dan wajib diregenerasi dari rilis fork sebelum distribusi desktop pertama.
  Sha256 di PKGBUILD/.SRCINFO juga masih milik aset upstream dan harus
  diperbarui pada regenerasi yang sama.

APK Android v8 tidak tersentuh addendum ini.
