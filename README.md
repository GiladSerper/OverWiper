# OverWiper 🛡️

![OverWiper Banner](docs/assets/banner.png)

> **Offline Unallocated Flash Storage Overwriter for Android**  
> *High-entropy free-space saturation • Trade-in privacy helper • Open Source (Apache-2.0)*

| 🏷️ License | 🤖 Platform | 🛡️ Sanitization Methods | 🎨 UI Framework |
| :---: | :---: | :---: | :---: |
| **Apache-2.0** | **Android 7.0+ (API 24+)** | **NIST SP 800-88 / DoD / Zero-Fill** | **Jetpack Compose (M3)** |

---

## 📱 Screenshots

| Main Dashboard & Controls | Real-Time Flash Sector Matrix |
| :---: | :---: |
| ![Main Screen](docs/screenshots/main-screen.png) | ![Erase Screen](docs/screenshots/erase-screen.png) |
| **Storage Inspector**: Real-time breakdown, Trade-In protocol & safety buffer | **Active Sanitization**: 100-sector logical matrix & live write telemetry |

---

## 🔍 Why OverWiper Exists

When you delete a file on Android, the file system unlinks its directory entry rather than immediately zeroing out the underlying unallocated space. On older devices, unencrypted volumes, or removable microSD cards, deleted files can remain recoverable until overwritten by new data.

**OverWiper works without root access:**  
It writes high-entropy cryptographic random data (or fixed patterns) into dummy vault blocks inside its own sandboxed directory until unallocated space reaches your configured safety buffer. When finished, you can leave the dummy files in place for a final factory reset or purge them with one tap to reclaim your storage.

---

## ✨ Core Features

### 1. 🔲 Flash Sector Matrix Grid
- **100-Block Logical Matrix**: Visualizes real-time allocated space, overwritten unallocated space, and remaining free space.
- **Live Write Telemetry**: Displays write throughput (MB/s), elapsed time, dynamic ETA, active chunk phase, and remaining free bytes.

### 2. 🛡️ Anti-Freeze Buffer (ANR & System Stability Guard)
- Draining internal storage to `0 B` can stall Android background services (SQLite WAL checkpoints, system loggers, Play Services).
- Choose your **Safety Margin** directly from the dashboard or pre-flight checklist:
  - **50 MB (Recommended)**: Preserves OS stability while saturating >99.9% of free space.
  - **100 MB**: Extra headroom for daily-driver devices.
  - **25 MB**: Tighter margin.
  - **0 MB (Total Saturation)**: Writes until the kernel signals `ENOSPC` (No space left on device).

### 3. 📋 Pre-Sanitization Checklist
- Reminds you to empty Gallery/Photos trash ("Recently Deleted") and Downloads before starting, since trashed files are still allocated and cannot be overwritten.
- Includes shortcuts to Android Storage Settings and live battery-level warnings (advising a charger below 30%).

### 4. ⚙️ Overwrite Algorithms
- **NIST SP 800-88 Rev. 1 (Recommended)**: Single-pass cryptographic pseudo-random stream (`java.security.SecureRandom`) with periodic entropy refresh, followed by **SHA-256 read-back sampling** on up to 10 randomly selected written blocks.
- **DoD 5220.22-M (3-Pass)**: Three sequential passes (`0x00` → `0xFF` → pseudo-random). Note: causes 3× the flash write wear of single-pass methods.
- **Fast Zero-Fill**: Single-pass `0x00` fill for maximum speed.

### 5. 🚀 Multi-Phase Dynamic Chunk Stepping
Automatically scales block sizes as free space shrinks to balance throughput with granular saturation:
- **Phase 1 (> 500 MB remaining)**: 64 MB blocks
- **Phase 2 (50 MB – 500 MB remaining)**: 10 MB blocks
- **Phase 3 (5 MB – 50 MB remaining)**: 1 MB blocks
- **Phase 4 (< 5 MB remaining)**: 128 KB micro-blocks

### 6. 📊 Session Verification Summary
- Displays total bytes overwritten, vault block count, duration, average throughput, completion timestamp, and SHA-256 read-back verification count upon completion.

### 7. 🔒 Foreground Service & WakeLock Reliability
- Runs under a declared Android `dataSync` Foreground Service with a persistent progress notification (speed, saturation %, ETA, and Stop button) and a timed partial CPU WakeLock.

---

## 🥪 The Trade-In "Sandwich" Protocol

Recommended workflow before selling, donating, or trading in a device:

```
[ Step 1: Initial Factory Reset ]
   └── Removes user accounts, biometrics, apps, and active File-Based Encryption keys.
          │
[ Step 2: Run OverWiper ]
   └── Complete setup offline (skip account sign-in), install OverWiper, and run a
       single-pass NIST SP 800-88 overwrite across unallocated space.
          │
[ Step 3: Final Factory Reset ]
   └── Perform a final factory reset in Android Settings before handing over the device.
```

---

## ⚠️ Important Technical Limitations (Flash Storage & FBE)

Please read these hardware and OS realities before using OverWiper:

- **File-Based Encryption (FBE) on Modern Android:** Modern Android devices (Android 10+) use hardware-backed File-Based Encryption by default. Performing a factory reset performs *cryptographic erasure* by destroying the encryption keys—this is already the primary defense against data recovery. OverWiper serves as an optional defense-in-depth layer (and is most impactful on unencrypted removable SD cards or legacy devices).
- **NAND/UFS Wear-Leveling (FTL):** Flash storage controllers remap logical addresses across physical cells and maintain hidden over-provisioned blocks. No user-space app (without hardware-level ATA/UFS Secure Erase) can guarantee overwriting every remapped or worn-out physical NAND block.
- **Flash Write Wear:** Filling gigabytes of flash memory consumes NAND program/erase cycles. Prefer the single-pass **NIST SP 800-88** mode over 3-pass DoD mode to avoid unnecessary flash wear.

---

## 📦 Download & Installation

Prebuilt signed APKs are published under **GitHub Releases** (binary APKs are intentionally not tracked in git).

1. Download the latest signed `OverWiper-vX.Y.Z.apk` from the **Releases** tab and verify its SHA-256 checksum.
2. Transfer the APK to your Android device and tap it to install (enable *Install unknown apps* if prompted).
3. Requires **Android 7.0 (API 24)** or newer.

---

## 🛠️ Building from Source

### Prerequisites
- **JDK 17** or higher
- **Android SDK** with **API 36** (`compileSdk = 36`, minor API level 1)
- Gradle Wrapper (included via `./gradlew`)

### Build & Test Commands
```bash
# Run JVM unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Assemble the debug APK
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Assemble a minified release APK (requires signing environment variables)
KEYSTORE_PATH=/path/to/upload.jks \
STORE_PASSWORD=... \
KEY_PASSWORD=... \
./gradlew :app:assembleRelease
```

---

## 🔐 Privacy & Security

- **100% Offline (Zero Network Permissions):** The compiled APK declares **no** `INTERNET` or `ACCESS_NETWORK_STATE` permissions. Zero analytics, zero telemetry, zero third-party SDKs.
- **No Cloud Backup:** `android:allowBackup="false"` and explicit exclusion rules prevent app files or vault blocks from being copied to cloud backups or device transfers.
- **Strictly Sandboxed:** Internal storage overwrites stay confined to the app's private directory (`files/overwiper_vault`), and removable SD card overwrites stay confined to `Android/data/com.overwiper.android/files/overwiper_vault`. Existing user files, photos, and installed apps are never modified.
- **Instant Space Reclamation:** Tap *Purge Vault & Free Storage* at any time to delete all dummy blocks immediately.

---

## 📄 License

Licensed under the **Apache License, Version 2.0**. See [LICENSE](LICENSE) and [NOTICE](NOTICE) for full terms and attribution requirements.
