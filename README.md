<div align="center">

<h1>🧹 TV Cache Cleaner</h1>

<h3><strong>Universal D-Pad-First App Cache Cleaner, App Manager & Storage Monitor for Android TV</strong></h3>

<p>
  <img src="https://img.shields.io/badge/Platform-Android%20TV%20%7C%20Google%20TV%20%7C%20Fire%20TV-00E5FF?style=for-the-badge&logo=android" alt="Platform" />
  <img src="https://img.shields.io/badge/Min%20SDK-API%2026%20(Android%208.0+)-00E676?style=for-the-badge" alt="Min SDK" />
  <img src="https://img.shields.io/badge/Target%20SDK-API%2035%20(Android%2015)-FFB300?style=for-the-badge" alt="Target SDK" />
  <img src="https://img.shields.io/badge/Languages-6%20(RTL%20%26%20LTR)-A855F7?style=for-the-badge" alt="Languages" />
  <img src="https://img.shields.io/badge/License-MIT-F1F5F9?style=for-the-badge" alt="License" />
</p>

<p>
  Fast, lightweight, ad-free, and built specifically for TV remote controls (D-Pad).<br/>
  No root required — works on Xiaomi, Sony, TCL, Nvidia Shield, Chromecast, Fire TV, Android TV boxes, and custom-ROM smart TVs.
</p>

</div>

---

## ✨ Features

- **Smart Cache Cleanup (No Root)**
  - Direct **external cache** cleanup (`/sdcard/Android/data/<pkg>/cache`) on Android 8–10 with `requestLegacyExternalStorage="true"`.
  - Direct **App Info jump** & optional **Accessibility Auto-Clear** (single or batch) on Android 8–15 — clicks **only** `Clear Cache`, strictly refusing destructive `Clear Data` / `Uninstall` / `Force Stop` buttons across all 6 languages.
  - Automatic detection of restricted custom TV ROMs so you never get dumped into the main TV Settings unexpectedly, plus automatic shortcut detection for built-in system cleaners when present.
- **Full App Manager**
  - **Launch App** — launch any app, including sideloaded apps hidden from the stock TV launcher.
  - **Uninstall (Single & Batch)** — remove unwanted user apps one by one or queued in batch mode.
  - **Backup / Export APK** — export installed APKs to `Download/TV_Cache_Cleaner_Backups/`.
  - **Sort & Search** — sort by **Largest Cache**, **Largest Size**, **Name (A–Z)**, or **Newest**, plus live search by name or package ID.
- **Junk & Large File Cleaner**
  - Scans `Download`, `FileTransfer`, `Documents`, and `Movies` for leftover **`.apk` / `.apkm` / `.xapk`**, **temp/log files**, **empty folders**, and **large files (≥ 50 MB)**.
  - One-click **Clean Safe Junk** deletes only APKs, temp/log files, and empty folders — never auto-deletes large user files or your own backups!
- **Live Hardware & Storage Monitor**
  - Header pills for live **RAM**, **Free Storage**, and **Total Cache**.
  - Dedicated **Device Info** dashboard showing manufacturer, model, Android version/API, CPU ABIs (`armeabi-v7a` / `arm64-v8a`), resolution, local IP, RAM/storage bars, and TV ROM capability status.
- **6 Languages & 4 Neon Accent Themes**
  - Auto-detects device language on first launch with instant switching inside Settings:

| Language | Code | Layout | Accessibility Auto-Clear |
| :--- | :---: | :---: | :---: |
| English | `en` | LTR | ✅ |
| فارسی (Persian) | `fa` | RTL | ✅ |
| العربية (Arabic) | `ar` | RTL | ✅ |
| Türkçe (Turkish) | `tr` | LTR | ✅ |
| Azərbaycanca (Azerbaijani) | `az` | LTR | ✅ |
| Español (Spanish) | `es` | LTR | ✅ |

- **Accent Themes:** Cyan, Emerald, Violet, and Amber — persisted across restarts.

---

## 📱 How Cache Cleaning Works Across Android Versions

| Android Version | External Cache (`Android/data/<pkg>/cache`) | Internal Cache (`/data/data/<pkg>/cache`) |
| :--- | :--- | :--- |
| **Android 8 – 10 (API 26–29)** | Direct 1-click delete in-app (`requestLegacyExternalStorage`) | App Info shortcut or Accessibility Auto-Clear (single/batch) |
| **Android 11 – 15 (API 30–35)** | Restricted by Google Scoped Storage (OS sandbox) — use App Info or Accessibility Auto-Clear | App Info shortcut or Accessibility Auto-Clear (single/batch) |

> **Why?** Starting with Android 11, Google permanently locked `/Android/data/` and `/data/data/` from third-party apps (even with `MANAGE_EXTERNAL_STORAGE`). TV Cache Cleaner handles this transparently: it cleans directly wherever Android permits, and guides/automates the official system **Clear Cache** button everywhere else.

---

## 📸 Screenshots

> Screenshots can be placed in [`docs/screenshots/`](docs/screenshots/README.md) to populate this gallery automatically.

| Home & App Cache List | Junk & APKs Cleaner |
| :---: | :---: |
| ![Home](docs/screenshots/tv-apps.png) | ![Junk Cleaner](docs/screenshots/tv-junk.png) |

| Device Info Dashboard | Appearance & Languages |
| :---: | :---: |
| ![Device Info](docs/screenshots/tv-device-info.png) | ![Settings](docs/screenshots/tv-settings.png) |

---

## 🚀 Installation

### Option 1: Sideload via USB / File Manager
1. Download the latest signed APK from [**Releases**](https://github.com/Hadooshi/tv-cache-cleaner/releases).
2. Transfer it to your TV and install it using any file manager (e.g., Cx File Explorer, X-plore, Solid Explorer).

### Option 2: Install via ADB
```bash
adb connect <TV_IP>:5555
adb install -r TV_Cache_Cleaner_v1.0.0_Universal_TV.apk
```

---

## 🛠️ Build From Source

**Requirements:** JDK 17–21, Android SDK (`compileSdk 36`).

```bash
# Clone the repo
git clone https://github.com/Hadooshi/tv-cache-cleaner.git
cd tv-cache-cleaner

# Run unit tests
./gradlew :app:testReleaseUnitTest

# Build APK
./gradlew :app:assembleRelease

# Build Google Play App Bundle (AAB)
./gradlew :app:bundleRelease
```

### Release Signing (Google Play Ready)
To sign your own release builds, create `keystore.properties` in the project root (already excluded by `.gitignore`):

```properties
storeFile=keystore/your-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```

If `keystore.properties` is not present, release builds automatically fall back to the debug signing key so anyone can compile from source.

> **Google Play Note:** When publishing to Google Play Console, you will need to fill out the declaration forms for `QUERY_ALL_PACKAGES` (required to list installed apps for cache/app management) and review whether to keep `MANAGE_EXTERNAL_STORAGE` (optional junk scanning across `Download`/`Documents`/`Movies`) or use a Play-specific flavor using only MediaStore/SAF.

---

## 📄 License

This project is licensed under the **MIT License** — see [LICENSE](LICENSE) for details.

**Package ID:** `com.hadooshi.tvcachecleaner`  
**Maintainer:** [@Hadooshi](https://github.com/Hadooshi)
