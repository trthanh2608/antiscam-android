# Changelog

All notable changes to **Offline VN Anti-Scam (`vn.antiscam.android`)** are documented in this file.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/).

## [Unreleased] — `v1.0.1` (Closed Testing Patch Queue)

### Planned
- Collect feedback from 14-day Google Play Closed Testing (`>= 12` active testers on Samsung, Xiaomi, Oppo).
- Add any newly reported real-world false-positive SMS/app samples into `ScamBenchmark60Test` and tune rule weights.
- Populate real-device 48-hour OEM hardening & 2-device pairing measurements in [docs/06_TEST_PLAN_OEM.md](docs/06_TEST_PLAN_OEM.md) and [docs/08_OWASP_MASVS_AUDIT.md](docs/08_OWASP_MASVS_AUDIT.md).

---

## [2.0.0] — Sprint 6 (`6.1.1`, `6.1.2`, `6.2.1`, `6.2.2`)

### Added
- **Module 4 — Family Guardian (Privacy-by-Design, Opt-in)**:
  - `:core-security`: `FamilyPairingProtocol` (6-digit + 256-bit `SecureRandom` secret, 5-minute TTL, single-use, constant-time compare, max 3 guardians) and `FamilyAlertPayloadBuilder` (minimal metadata without raw SMS text, **AES-256-GCM** encrypt/decrypt, plain-Vietnamese SMS fallback text).
  - `:core-data`: `FamilyGuardianEntity`, `FamilyGuardianDao`, Room `AntiScamDatabase` (`version = 4`), `familyOptInEnabled` / `familySmsFallbackEnabled` (both default OFF), and `PrivacyVaultRepository.wipeAllData()` cleanup.
  - `:app`: `QrBitmapGenerator` (`com.google.zxing:core:3.5.3`, zero `CAMERA` permission), `FamilyAlertDispatcher` (HTTPS-only encrypted relay + offline `ACTION_SENDTO` `smsto:` fallback), and `FamilyGuardianScreen` (explicit consent card, QR/6-digit pairing, 1-tap unlink, selective `HIGH`/`CRITICAL` history sharing).
- **Security Audit & Portfolio Case Study**:
  - [docs/08_OWASP_MASVS_AUDIT.md](docs/08_OWASP_MASVS_AUDIT.md) — OWASP MASVS v2 self-audit with concrete file evidence, honest `v2.1` hardening backlog, and 2-device checklist (`PENDING_TWO_DEVICE_RUN`).
  - [docs/09_CASE_STUDY_PORTFOLIO.md](docs/09_CASE_STUDY_PORTFOLIO.md) — Full 6-module engineering & cybersecurity case study.
- **Verified `v2.0.0` Metrics**:
  - **122 / 122** unit tests passing (`:core-security`: **89**, `:core-data`: **4**, `:app`: **29**).
  - JaCoCo (`:core-security`): **96.91% LINE** (`1848/1907`), **92.71% INSTRUCTION**, **76.97% BRANCH**.
  - R8 Release `.aab`: **3.67 MB** (`3,849,806` bytes, gate `< 15 MB`); unsigned `.apk`: **1.53 MB** (`1,608,618` bytes).

### Changed
- Updated [PRIVACY_POLICY.md](PRIVACY_POLICY.md) and [README.md](README.md) for `v2.0.0` (all 6 modules complete).
- Bumped `versionCode = 3`, `versionName = "2.0.0"`.

---

## [1.1.0] — Sprint 5 (`5.1.1`, `5.1.2`, `5.2.1`, `5.2.2`)

### Added
- **Module 5 — Scam Education (100% offline)**:
  - `app/src/main/assets/scam_education_scenarios.json`: 20 Vietnamese scenarios (`EDU-01..EDU-20`: 14 scams + 6 legitimate) across SMS/Zalo and 6 categories.
  - Pure-Kotlin zero-dependency `SimpleJsonParser`, `ScamScenarioParser`, `ScamEducationRepository`, `QuizSpeechBuilder`, and `ScamQuizScreen` with inline suspicious-phrase highlighting, Vietnamese TTS playback, and DataStore progress persistence.
  - `SafetyGuideRepository` (9 plain-Vietnamese cards, exactly 3 bullets per card, zero IT jargon) and `SafetyGuideScreen` with category filter chips and TTS.
- **Module 6 Advanced — Ed25519 Signed Rulepack Sync (Opt-in, Zero Telemetry)**:
  - `:core-security`: `Ed25519RulepackVerifier` (`net.i2p.crypto:eddsa:0.3.0`), `RulepackJsonParser`, `RulepackModels`, and `ScamDetectionEngine` dynamic rulepack overlay.
  - `tools/sign_rulepack.py` offline RFC 8032 Ed25519 CLI (`keygen` / `sign` / `verify`) and bundled `app/src/main/assets/rulepack_default.json`.
  - `:app`: HTTPS-only `HttpsRulepackFetcher`, fail-closed `RulepackSyncManager` (rejects unpinned keys, tampered payloads, downgrades, and non-HTTPS URLs; falls back cleanly when offline), `RulepackSyncWorker` (WorkManager 24h periodic opt-in sync, default OFF), and Settings UI controls.
- **Verified `v1.1.0` Metrics**:
  - **112 / 112** unit tests passing (`:core-security`: **83**, `:core-data`: **4**, `:app`: **25**).
  - JaCoCo (`:core-security`): **97.09% LINE** (`1702/1753`), **92.94% INSTRUCTION**, **78.35% BRANCH**.
  - R8 Release `.aab`: **3.58 MB** (`3,753,206` bytes, gate `< 15 MB`); unsigned `.apk`: **1.50 MB**.

### Changed / Security
- Added `android.permission.INTERNET` in `v1.1.0` **solely** for opt-in one-way HTTPS GET downloads of Ed25519-signed static rulepacks (zero telemetry, default OFF).
- `BIND_ACCESSIBILITY_SERVICE`, `CALL_PHONE`, and `READ_SMS` remain strictly forbidden and absent (enforced by `ManifestComplianceTest` and CI).
- Updated [PRIVACY_POLICY.md](PRIVACY_POLICY.md), `app/proguard-rules.pro` (`net.i2p.crypto.eddsa` keep + `-dontwarn sun.security.x509.X509Key`), and `.github/workflows/android-ci.yml`.
- Bumped `versionCode = 2`, `versionName = "1.1.0"`.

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
