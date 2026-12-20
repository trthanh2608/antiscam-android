# Changelog

All notable changes to **Offline VN Anti-Scam (`vn.antiscam.android`)** are documented in this file.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/).

## [Unreleased] — `v1.0.1` (Closed Testing Patch Queue)

### Planned
- Collect feedback from 14-day Google Play Closed Testing (`>= 12` active testers on Samsung, Xiaomi, Oppo).
- Add any newly reported real-world false-positive SMS/app samples into `ScamBenchmark60Test` and tune rule weights.
- Populate real-device 48-hour OEM hardening measurements in [docs/06_TEST_PLAN_OEM.md](docs/06_TEST_PLAN_OEM.md).

---

## [1.0.0-rc1] — Sprint 4 (`4.1.1`, `4.1.2`, `4.2.1`, `4.2.2` repo kit)

### Added
- **JaCoCo coverage gate (`>= 80%` LINE)** in [core-security/build.gradle.kts](core-security/build.gradle.kts) and [.github/workflows/android-ci.yml](.github/workflows/android-ci.yml).
- Expanded `:core-security` test suite from **29 → 76** unit tests (**94/94** total tests passing across `:core-security`, `:core-data`, `:app`).
  - Measured coverage: **98.92% LINE** (`1562/1579`), **96.35% INSTRUCTION**, **81.98% BRANCH** (`637/777`).
- R8/ProGuard release rules ([app/proguard-rules.pro](app/proguard-rules.pro)) and optional keystore signing config in [app/build.gradle.kts](app/build.gradle.kts).
  - Verified release artifacts: `app-release.aab` = **3.10 MB** (`3,255,377` bytes, gate `< 15 MB`), `app-release-unsigned.apk` = **1.31 MB** (`1,371,089` bytes).
- Bilingual privacy policy [PRIVACY_POLICY.md](PRIVACY_POLICY.md) (Vietnamese + English, GitHub Pages ready).
- Test plan & OEM 48h hardening guide [docs/06_TEST_PLAN_OEM.md](docs/06_TEST_PLAN_OEM.md).
- Google Play Closed Testing & Data Safety compliance package [docs/07_PLAY_STORE_COMPLIANCE.md](docs/07_PLAY_STORE_COMPLIANCE.md).
- 14-day Closed Testing tracker, `v1.0.1` hotfix SOP, Production Access questionnaire draft, and community seeding drafts in [docs/07B_CLOSED_TESTING_AND_LAUNCH.md](docs/07B_CLOSED_TESTING_AND_LAUNCH.md).

### Security
- Added `keystore.properties` to `.gitignore` alongside `*.jks`, `*.keystore`, `*.aab`, and `*.apk`.
- Verified **0** forbidden permissions (`INTERNET`, `BIND_ACCESSIBILITY_SERVICE`, `CALL_PHONE`, `READ_SMS`) and **0** `android.util.Log` / `println(` calls in `src/main`.

---

## [0.8.0] — Sprint 3 (`v0.8-v1-feature-complete`)

### Added
- **Module 3 (Alert & Rescue)**:
  - `FullScreenAlertActivity` (`singleTask`, lock-screen display, single-back blocking, 3-second hold-to-dismiss).
  - `VoiceAlertPlayer` (`TextToSpeech` `vi-VN` at `0.92f` rate with `ToneGenerator` fallback) and `AlertSpeechBuilder`.
  - `IncidentPlaybookRepository` (4 incident response scenarios, `113`/`156`, 10 Vietnamese bank hotlines) and `RescueScreen` (`ACTION_DIAL` only).
  - Practice Alert button on `HomeScreen`.
- **Module 6 Core (Privacy Vault)**:
  - `CustomRuleEntity`, `CustomRuleDao`, `AntiScamDatabase` (Room `version = 3`), `PrivacyVaultRepository.wipeAllData()`.
  - `AlertHistoryScreen`, `TrustRulesScreen` (custom Whitelist/Blacklist), `PrivacyCenterScreen` (PIN-confirmed Wipe All Data).
  - `OemAutoStartGuide` covering Samsung One UI, Xiaomi HyperOS/MIUI, Oppo ColorOS, Vivo, and Generic Android.

---

## [0.4.0] — Sprint 2 (`v0.4-module2`)

### Added
- **Module 2 (APK & Permission Guardian)**:
  - `InstallSourceClassifier`, `PackageSecurityAuditor` (`APK-01..09`), `OfficialVnAppsRegistry` (23 official VN government, EVN utility, banking, and e-wallet apps), and `AppImpersonationDetector` (`IMP-01..05`).
  - `TrustedAppEntity` and `TrustedAppDao` in `:core-data`.
  - `AndroidPackageAuditMapper` (API 26–35, `InstallSourceInfo`, `SigningInfo` SHA-256, `getPackageArchiveInfo`), `ApkScanDebouncer`, `GuardianAlertNotifier`.
  - `ProtectionForegroundService` (`foregroundServiceType="specialUse"`), `ApkDownloadWatcher` (`FileObserver` + `MediaStore.Downloads`), `PackageAddedReceiver`, `BootReceiver`, `InstalledAppsScanner`, and `AppGuardianScreen`.

---

## [0.2.0] — Sprint 1 (`v0.2-module1`)

### Added
- **Module 1 (Scam Detection Engine & Onboarding)**:
  - Pure-JVM `:core-security` pipeline: `TextNormalizer`, `OfficialDomainRegistry`, `UrlAnalyzer` (`URL-01..12`), `TextPsychologyAnalyzer` (`PSY-01..10`), `VnScenarioMatcher` (`SCN-01..08`), `RiskScoreAggregator`, `ExplainabilityFormatter`, `ScamDetectionEngine`.
  - 60-sample Vietnamese benchmark (`ScamBenchmark60Test`): **Recall = 92.5% (37/40)**, **False Positive = 0.0% (0/20)**, **AvgLatency = 0.67 ms** (measured on JDK 21 with JaCoCo run).
  - RAM-only `ScamNotificationListener` with 5-minute SHA-256 cooldown deduplication.
  - 4-step Onboarding, 4-digit PBKDF2-HMAC-SHA256 PIN lock, `HomeScreen`, `ScannerScreen`, `PinLockScreen`, `SettingsScreen`.

---

## [0.1.0] — Sprint 0

### Added
- Project rules, security policy, PRD, STRIDE threat model, Clean Architecture docs, 44-signal detection spec, and senior-friendly UX/Accessibility guide (`docs/01..05`, `PROJECT_RULES.md`, `SECURITY.md`).
- Multi-module Gradle 8.9 scaffold (`:core-security`, `:core-data`, `:app`), Ktlint `12.1.2`, and GitHub Actions CI permission-compliance workflow.
