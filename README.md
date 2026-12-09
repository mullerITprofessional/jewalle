# ጀዋሌ (Jewale) — Mobile Phone Health, Security & Usage Analyzer

> **Understand your phone. Protect your privacy. Improve your digital habits.**  
> *የስልክዎ ደህንነት በጀዋሌ!*

**ጀዋሌ (Jewale)** is a native, local-first Android application built with **Kotlin** and **Jetpack Compose** that serves as a **Central Phone Health, Security, Privacy, Storage, Communication, and Digital Wellbeing Manager** — all **without requiring root access** or an external backend.

Rather than burying users in raw technical logs, Jewale correlates real on-device telemetry from supported Android APIs and explains what is happening inside your phone in clear, everyday language with actionable recommendations.

---

## Visual Overview

### Core 5-Tab Experience

| Home Dashboard | Applications & Risk Audit | Phone Activity |
| :---: | :---: | :---: |
| <img src="docs/screenshots/dashboard.png" width="240" alt="Jewale Home Dashboard"/> | <img src="docs/screenshots/applications.png" width="240" alt="Jewale Applications Inventory"/> | <img src="docs/screenshots/activity.png" width="240" alt="Jewale Phone Activity"/> |
| *Estimated security & health score, top smart recommendation, live device metrics, and VPN traffic monitor toggle.* | *Full package inventory, system/user/risky filters, hidden (non-launcher) app detection, and permission explanations.* | *Daily screen time vs. target, per-app usage breakdown, call analytics, and bandwidth/RAM telemetry.* |

| Central Phone Management | Smart Phone Insights |
| :---: | :---: |
| <img src="docs/screenshots/manage.png" width="240" alt="Jewale Phone Management"/> | <img src="docs/screenshots/insights.png" width="240" alt="Jewale Smart Insights"/> |
| *Internal storage gauge, SHA-256 duplicate file cleaner, large file finder (>100 MB), duplicate contact cleaner, and call limits.* | *Correlated, human-friendly recommendations with supporting measurements and one-tap remediation.* |

### Security, Network, Caller & Device Modules

| Local VPN & Network Activity | Caller Intelligence | APK & File Scanner | Device Intelligence |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/network_vpn.png" width="200" alt="Jewale Network Activity"/> | <img src="docs/screenshots/caller_intelligence.png" width="200" alt="Jewale Caller Intelligence"/> | <img src="docs/screenshots/security_scanner.png" width="200" alt="Jewale Security Scanner"/> | <img src="docs/screenshots/device_intelligence.png" width="200" alt="Jewale Device Intelligence"/> |

---

## Core Design Principles

1. **100% Real On-Device Data — Zero Fake Metrics:** Every counter, score, app list, storage gauge, call duration, and network connection is derived directly from live Android system APIs. Empty states are shown honestly when data or permissions are unavailable.
2. **No Root, No External VPN Server:** Operates strictly within Android's application sandbox. The local `VpnService` inspects packet headers on-device without routing traffic through third-party servers or performing TLS decryption.
3. **Honest About Android Platform Limitations:** Never claims to read other apps' private memory, bypass certificate pinning, or decrypt HTTPS payloads. Limitations are surfaced directly in the UI (e.g., on the Device Intelligence screen).
4. **Safe, User-Controlled Cleanup:** Destructive actions (deleting duplicate files, large files, or duplicate contacts) **never** happen automatically. Every deletion requires explicit user review and confirmation via a modal dialog showing item details and reclaimable space.
5. **Offline-First:** Threat detection, APK manifest inspection, duplicate detection, and smart insights work completely offline.

---

## Deep Module Breakdown

### 1. Home Dashboard (`feature/home/DashboardScreen.kt`)
- **Estimated Health & Security Score Arc (0–100):** Aggregates device posture, active threat findings, and monitoring state.
- **Top Smart Recommendation Card:** Highlights the highest-priority insight from `JewaleInsightsEngine` (e.g., low storage, dormant sensitive permissions, excessive screen time) with one-tap navigation.
- **2×2 Live Telemetry Grid:**
  - **Apps Installed** (`PackageManager`)
  - **Today's Screen Time** (`UsageStatsManager`)
  - **Storage Used %** (`StatFs`)
  - **RAM Usage %** (`ActivityManager.MemoryInfo`)
- **Traffic Monitor Control:** Prominent Start/Stop toggle for the local `JewaleVpnService` with runtime VPN permission handling.
- **Recent Security Findings:** Displays real findings persisted in Room or a clean empty state when no threats are detected.

### 2. Application & Hidden App Analyzer (`feature/apps/ApplicationsScreen.kt` + `AppRepository.kt`)
- Enumerates installed user and system applications via `PackageManager`.
- Identifies **applications without a launcher icon** (`pm.getLaunchIntentForPackage(pkg) == null`) and **disabled packages** (`!appInfo.enabled`) without falsely labeling them malware.
- Inspects **requested vs. granted permissions** and flags sensitive capabilities (Accessibility, Overlay, Camera, Microphone, Location, SMS, Contacts, Install Unknown Apps).
- Provides search and category filters (`All`, `System`, `User`, `Risky`) plus permission risk explanations via `PermissionRiskAnalyzer`.

### 3. Phone Activity Analyzer (`feature/activity/ActivityScreen.kt` + `UsageStatsRepository.kt`)
- **Screen Time:** Uses `UsageStatsManager` (`INTERVAL_DAILY`) to measure total foreground screen time against a configurable daily target, with per-app usage share percentages and Usage Access onboarding.
- **Call Analytics:** Aggregates `CallLog.Calls` into incoming, outgoing, and missed call counts, total talk duration, most-called contact, and longest-talked contact.
- **Network & RAM:** Displays uploaded/downloaded bytes, active connection count, VPN state, and system-wide RAM consumption.

### 4. Central Phone Management (`feature/manage/ManageScreen.kt` + `StorageAndFileManagerRepository.kt`)
- **Storage Intelligence:** Uses `StatFs` and `MediaStore` to compute total, used, and free internal storage along with category breakdowns (`Images`, `Videos`, `Audio`, `Documents`, `Archives`, `APKs`, `Downloads`).
- **Multi-Stage Duplicate File Cleaner:**
  1. *Stage 1 (Candidate Grouping):* Groups files by normalized size/extension/name metadata.
  2. *Stage 2 (Exact Content Verification):* Streams candidates in 8 KB chunks to compute **SHA-256** hashes so files with identical names but different content are never misclassified.
  3. *Stage 3 (Safe Deletion):* Calculates exact reclaimable storage and deletes only user-confirmed copies via `ContentResolver` / `File`.
- **Large File Analyzer:** Finds and ranks files larger than `100 MB` for user-confirmed cleanup.
- **Duplicate Contact Cleaner (`CallerRepository.kt`):**
  - Queries `ContactsContract` and normalizes phone numbers across **Ethiopian (`+251`, `09...`, `07...`, `011...`)** and international (`00...`, `+...`) formats.
  - Groups exact normalized-number duplicates and similar-name entries while keeping the primary record protected (`Keep`) and requiring explicit confirmation before removing a duplicate (`WRITE_CONTACTS`).
- **Call Duration Thresholds:** Tracks daily talk time against configurable healthy limits.

### 5. Smart Insights Engine (`detection/engine/JewaleInsightsEngine.kt` + `feature/insights/InsightsScreen.kt`)
Correlates live measurements across repositories into non-judgmental, actionable `PhoneInsight` cards categorized by `USAGE`, `CALLS`, `STORAGE`, `PRIVACY`, `SECURITY`, and `BATTERY`:
- **Excessive Screen Time & Dominant App Share:** Flags when daily screen time exceeds target or a single app accounts for >= 45% of daily usage.
- **Extended Call Duration & Missed Call Spikes:** Alerts when daily voice call duration crosses configured thresholds.
- **Duplicate Contacts & SHA-256 Duplicate Files:** Surfaces exact counts and reclaimable megabytes.
- **Critical Storage Warnings:** Flags when internal storage exceeds 85% / 90% capacity.
- **Hidden Non-System Apps & Dormant Sensitive Permissions:** Highlights user-installed apps without launcher icons and apps holding Camera/Microphone/Location permissions with zero recorded usage today.

### 6. Local VPN Network Monitor & Offline Detection (`monitoring/vpn/` + `detection/`)
- **`JewaleVpnService`:** Establishes a local TUN interface with foreground notification and safe lifecycle stop/revoke handling.
- **Packet Metadata Parsers:**
  - `PacketParser.kt` — IPv4/IPv6 headers, TCP/UDP ports, flags, and payload bounds checking (malformed packets never crash the service).
  - `DnsParser.kt` — Extracts queried domains and query types from UDP port 53 traffic.
  - `TlsClientHelloParser.kt` — Extracts unencrypted TLS SNI hostnames where visible without intercepting or decrypting TLS streams.
- **Offline Rule Engine (`DetectionEngine.kt`, `DetectionRules.kt`, `LocalIocDatabase.kt`):**
  - `MaliciousDestinationRule`, `SuspiciousDnsRule`, and `BeaconingRule` with 10-minute alert deduplication and Room persistence.

### 7. Caller Intelligence, File Scanner, Device Intelligence & Location Sharing
- **Caller Intelligence (`feature/phone/PhoneIntelligenceScreen.kt`):** Ethiopian (`Ethio Telecom`, `Safaricom Ethiopia`, fixed lines) and international number analysis, spam scoring, call log sync, and allow/block/report status management.
- **APK & File Security Scanner (`scanner/FileScanner.kt` + `feature/scanner/ScannerScreen.kt`):** Storage Access Framework (`SAF`) file selection, streaming SHA-256 digest calculation, APK package/version/permission extraction, and deep audit of all installed apps.
- **Device Intelligence (`feature/device/DeviceIntelligenceScreen.kt`):** OS version, API level, security patch, architecture, uptime, total/available RAM, Jewale's own memory footprint, and an explicit platform limitation disclosure.
- **Trusted Location Sharing (`feature/location/LocationScreen.kt`):** Permission-gated device coordinates and time-limited voluntary sharing sessions.

---

## Architecture & Project Structure

Jewale follows a modular **Clean Architecture + MVVM** design with Room persistence, DataStore preferences, and Kotlin Coroutines/Flow:

```text
app/src/main/java/com/jewale/
├── JewaleApplication.kt                # Application entry point
├── MainActivity.kt                     # Navigation host, drawer, 5-tab bar & runtime permission launchers
├── core/
│   ├── components/                     # Reusable Material 3 cards, gauges, chips, badges & navigation bars
│   ├── model/                          # Domain models (ManagementModels, AppSecurityInfo, NetworkConnection, etc.)
│   ├── security/                       # KeystoreManager (Android Keystore AES encryption utilities)
│   └── theme/                          # Dark/Light themes, Jewale navy/cyan/electric-blue palette & typography
├── data/
│   ├── database/                       # Room database (JewaleDatabase), Entities & DAOs
│   └── repository/                     # AppRepository, CallerRepository, UsageStatsRepository,
│                                       # StorageAndFileManagerRepository, NetworkAndThreatRepository,
│                                       # LocationAndSettingsRepository
├── detection/
│   ├── engine/                         # DetectionEngine, DetectionRule, JewaleInsightsEngine
│   ├── indicators/                     # LocalIocDatabase (offline IOC matching)
│   └── rules/                          # DetectionRules & PermissionRiskAnalyzer
├── feature/
│   ├── home/                           # DashboardScreen
│   ├── apps/                           # ApplicationsScreen
│   ├── activity/                       # ActivityScreen (Screen Time, Calls, Network & RAM)
│   ├── manage/                         # ManageScreen (Storage, Duplicate/Large Files, Duplicate Contacts, Call Limits)
│   ├── insights/                       # InsightsScreen
│   ├── network/                        # NetworkScreen
│   ├── phone/                          # PhoneIntelligenceScreen
│   ├── scanner/                        # ScannerScreen
│   ├── threats/                        # ThreatsScreen
│   ├── device/                         # DeviceIntelligenceScreen
│   ├── location/                       # LocationScreen
│   └── settings/                       # SettingsScreen (Theme, Language: English/Amharic, Monitoring toggles)
├── monitoring/
│   └── vpn/                            # JewaleVpnService + packet/ (PacketParser, DnsParser, TlsClientHelloParser)
└── scanner/
    └── FileScanner.kt                  # SAF URI SHA-256 & APK manifest/permission analyzer
```

---

## Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose, Material 3, Material Icons Extended, Navigation Compose |
| **Concurrency** | Kotlin Coroutines, `StateFlow`, `Flow` |
| **Persistence & Security** | Room (`ksp`), DataStore Preferences, Android Keystore (`security-crypto`), Biometric (`androidx.biometric`) |
| **Android System APIs** | `VpnService`, `PackageManager`, `UsageStatsManager`, `ActivityManager`, `CallLog.Calls`, `ContactsContract`, `MediaStore`, `StatFs`, Storage Access Framework |
| **Build System** | Gradle Kotlin DSL (`compileSdk = 34`, `minSdk = 26`, `targetSdk = 34`, Java 17) |

---

## Permissions & Platform Limitations

Jewale requests permissions only when their corresponding feature is used and handles denials gracefully:

| Permission | Purpose | Limitation / Honesty Note |
| :--- | :--- | :--- |
| `BIND_VPN_SERVICE` (user consent) | Local packet metadata inspection | Only one VPN can be active on Android at a time; HTTPS/DoH/DoT payloads are not decrypted. |
| `PACKAGE_USAGE_STATS` (Special Access) | Daily screen time & per-app foreground duration | Requires user grant in Android *Usage Access* settings. |
| `READ_CALL_LOG` | Call count, incoming/outgoing/missed stats & duration | Optional; subject to Android runtime grant and Play distribution policies for non-dialer apps. |
| `READ_CONTACTS` / `WRITE_CONTACTS` | Caller name lookup & user-confirmed duplicate removal | `WRITE_CONTACTS` is only invoked when the user confirms deleting a duplicate record. |
| `READ_MEDIA_*` / `READ_EXTERNAL_STORAGE` | Indexed media storage breakdown, large & duplicate file detection | Scoped to accessible storage/media; private app directories remain protected by Android's sandbox. |
| `ACCESS_FINE_LOCATION` / `COARSE` | Own-device location & voluntary sharing sessions | Never used for background covert tracking or phone-number-based GPS lookup. |

---

## Build, Test & Run

### Prerequisites
- Android Studio (with JDK 17+)
- Android SDK Platform 34 (`compileSdk = 34`)
- Physical Android device or Emulator (`minSdk = 26`, Android 8.0+)

### Commands (Windows PowerShell / CMD)

```powershell
# Run unit tests
.\gradlew.bat testDebugUnitTest

# Build debug APK
.\gradlew.bat assembleDebug

# Install on connected device or emulator
adb install -r app\build\outputs\apk\debug\app-debug.apk

# Launch the app
adb shell am start -n com.jewale.debug/com.jewale.MainActivity
```

---

## License & Brand

- **Application Name:** ጀዋሌ (Jewale)
- **Tagline:** *Monitor • Detect • Protect — Understand your phone. Protect your privacy. Improve your digital habits.*
