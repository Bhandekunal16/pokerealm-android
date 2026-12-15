# PokéRealm 1.0.0 — Final Release Report

**Audit Date:** 2026-12-07  
**Distribution Channels:** GitHub Releases (`v1.0.0`) & itch.io (Free Android APK)  
**Final Release Decision:** **`NOT READY`**

---

## 1. Project Identity and Version

| Field | Value |
| :--- | :--- |
| **Application** | PokéRealm |
| **Package / Application ID** | `com.aistudio.pokerealm.vnxkpq` *(unchanged)* |
| **Namespace** | `com.example` *(unchanged)* |
| **Version Name** | `1.0.0` *(unchanged)* |
| **Version Code** | `4` *(unchanged)* |
| **SDK Levels** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1` |
| **Architecture** | Kotlin, Jetpack Compose, Material 3, MVVM / Clean Architecture |
| **Local Database** | Room `v7` (non-destructive migrations `MIGRATION_1_2` … `MIGRATION_6_7`) |
| **Cloud Sync / Auth** | Firebase Auth (Google Sign-In via Credential Manager + Guest) & Cloud Firestore |
| **API Chain** | PokéRealm → Free API Server (`https://free-api-server.vercel.app/`) → PokéAPI (`https://pokeapi.co/`) + direct `raw.githubusercontent.com/PokeAPI/sprites/` URLs |

---

## 2. Source & Configuration Audit Results

Inspected directly from source code and build outputs:

| Check | Result | Notes |
| :--- | :--- | :--- |
| Application ID & version metadata | **PASS** | `com.aistudio.pokerealm.vnxkpq`, `1.0.0`, `versionCode = 4` |
| Release manifest `debuggable` | **PASS** | `android:debuggable` absent (`false`) in merged release manifest |
| `allowBackup` & XML exclusions | **PASS** | `android:allowBackup="false"`; `backup_rules.xml` & `data_extraction_rules.xml` exclude `database`, `sharedpref`, and `datastore/` |
| HTTPS-only API enforcement | **PASS** | `PokemonApiService.normalizeBaseUrl` enforces `https://` |
| Hardcoded secrets/keys scan | **PASS** | Zero private keys, passwords, or hardcoded API tokens in `app/src/main/java/` |
| Release log PII redaction | **PASS** | `FirestoreErrorHelper.kt` logs only `operation` and exception class name when `!BuildConfig.DEBUG` |
| Firestore security rules | **PASS** | Owner-only, deny-by-default rules verified against emulator (`5/5`) |
| Room migrations (`1 → 7`) | **PASS** | `PokeRealmDatabase` `version = 7`, all 6 migrations registered |
| Credits screen & HTTPS links | **PASS** | `Settings → About & Legal → Credits & Acknowledgements` (`CreditsScreen.kt`) with clickable `Intent.ACTION_VIEW` links to `https://free-api-server.vercel.app/` and `https://pokeapi.co/` |
| ProGuard / R8 config | **INFO** | Production keep rules present in `app/proguard-rules.pro`; `isMinifyEnabled = false` retained for `1.0.0` |
| `.gitignore` signing coverage | **PASS** | Excludes `*.jks`, `*.keystore`, `*.p12`, `*.pepk`, `signing.properties`, `keystore.properties`, `.env`, `debug.keystore` |

### Discrepancies Identified vs. Prior Reports / Target Spec
1. **Signing alias configuration:** `app/build.gradle.kts` `signingConfigs.release` reads `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD`, while fixing `keyAlias = "upload"` (it does **not** read a `KEY_ALIAS` environment variable). Kept untouched per platform signing-config preservation rules.
2. **Missing `PRIVACY_POLICY.md`:** The target `release/` layout includes `PRIVACY_POLICY.md`, which does not exist in the repository. Intentionally **not** invented — flagged as a release blocker.
3. **Debug APK size updated:** Earlier pre-Credits report listed `32M`; current `app/build/outputs/apk/debug/app-debug.apk` is **`33M`**.
4. **Shared Firebase config entry:** `app/google-services.json` (`project_id = gen-lang-client-0086316612`) lists `com.aistudio.pokerealm.vnxkpq` alongside a sibling client `com.aistudio.parallax4d.kxqvzm` from the shared project (harmless; documented without altering Firebase config).

---

## 3. Automated Android Test Results (**156 Total — 119 Baseline + 37 Targeted**)

- **Baseline Full Run (`gradle :app:testDebugUnitTest --console=plain`):** **BUILD SUCCESSFUL** in `43s` — **119 passed, 0 failed, 0 skipped** across the original 15 suites.
- **Post-Baseline Additions (`37` new `@Test` methods across 4 suites):** Verified via targeted Gradle test runs (`PokemonTransferRobolectricTest`, `TurnBasedBattleSystemTest`, `FloatingGameControlsHudTest`, `PixelArtOverworldCameraTest`, plus regression re-runs of `BattleEngineUnitTest`, `BattleEngineRobolectricTest`, and `Phase6ComposeUiRobolectricTest`) — **0 failed, 0 skipped**. *(Re-run full combined `gradle :app:testDebugUnitTest --console=plain` after local signing before publication.)*

| Test Suite | Tests | Failed | Skipped | Time (s) |
|---|---:|---:|---:|---:|
| `AdventureRobolectricTest` | 6 | 0 | 0 | 9.789 |
| `BattleEngineRobolectricTest` | 4 | 0 | 0 | 6.037 |
| `BattleEngineUnitTest` | 9 | 0 | 0 | 0.055 |
| `CatalogCacheRobolectricTest` | 10 | 0 | 0 | 4.197 |
| `ClassicStoryProgressionRobolectricTest` | 7 | 0 | 0 | 1.149 |
| `CloudSaveSyncRobolectricTest` | 9 | 0 | 0 | 0.980 |
| `CreditsScreenRobolectricTest` | 4 | 0 | 0 | 4.384 |
| `ExampleRobolectricTest` | 12 | 0 | 0 | 1.990 |
| `ExampleUnitTest` | 9 | 0 | 0 | 0.035 |
| `FloatingGameControlsHudTest` *(new, targeted run)* | 3 | 0 | 0 | — |
| `Phase4ProgressionRobolectricTest` | 7 | 0 | 0 | 0.888 |
| `Phase4ProgressionUnitTest` | 5 | 0 | 0 | 0.009 |
| `Phase5AdventureWorldRobolectricTest` | 8 | 0 | 0 | 2.763 |
| `Phase5AdventureWorldUnitTest` | 10 | 0 | 0 | 0.136 |
| `Phase6ComposeUiRobolectricTest` | 12 | 0 | 0 | 5.677 |
| `Phase6SecurityAndHardeningTest` | 7 | 0 | 0 | 0.578 |
| `PixelArtOverworldCameraTest` *(new, targeted run)* | 2 | 0 | 0 | — |
| `PokemonTransferRobolectricTest` *(new, targeted run)* | 12 | 0 | 0 | — |
| `TurnBasedBattleSystemTest` *(new, targeted run)* | 20 | 0 | 0 | — |
| **Total** | **156** | **0** | **0** | — |

---

## 4. Firestore Emulator Test Results (**5 / 5 Passed**)

- **Command:** `firebase emulators:exec --only firestore "node --test firestore.test.js"`
- **Outcome:** **PASSED** in `5.54s` — **5 passed, 0 failed, 0 skipped** (unauthenticated deny, owner CRUD & monotonic updates, chunk subcollections, cross-user deny, schema bounds & unknown-path deny).

---

## 5. Debug and Release Build Results

- **Debug APK:** `app/build/outputs/apk/debug/app-debug.apk` — **`33M`** (dev/debug-signed only; **not** for distribution).
- **Release APK (`gradle :app:assembleRelease --console=plain`):**
  - **Pre-signing tasks:** **PASSED** (`1m 36s`) — `:app:kspReleaseKotlin`, `:app:processReleaseResources`, `:app:optimizeReleaseResources`, `:app:compileReleaseKotlin`, `:app:dexBuilderRelease`, `:app:mergeDexRelease`, `:app:compileReleaseArtProfile`, `:app:lintVitalAnalyzeRelease`, `:app:lintVitalReportRelease`, `:app:lintVitalRelease`.
  - **`:app:packageRelease`:** **FAILED (BLOCKED)** strictly because `/app/applet/my-upload-key.jks` does not exist.
  - **Signed Release APK (`release/PokéRealm-1.0.0.apk`):** **NOT GENERATED**.
  - **SHA-256 Checksum (`release/SHA256SUMS.txt`):** **NOT GENERATED**.
  - **Merged Release Manifest Verified:** `package="com.aistudio.pokerealm.vnxkpq"`, `android:versionCode="4"`, `android:versionName="1.0.0"`, `android:allowBackup="false"`, `android:debuggable` absent.
  - *(Note: KSP logged a non-fatal headless AWT stack trace before `:app:kspReleaseKotlin` completed successfully with exit code 0.)*

---

## 6. Signing Status

- **Status:** **NOT CONFIGURED**
- `KEYSTORE_PATH`: `UNSET` · `STORE_PASSWORD`: `UNSET` · `KEY_ALIAS`: `UNSET` · `KEY_PASSWORD`: `UNSET` · `my-upload-key.jks`: `MISSING`.
- Only `debug.keystore` exists (for debug builds). No throwaway/dummy keystore was generated.
- See **`SIGNING_SETUP_GUIDE.md`** for exact local generation (`$HOME/.pokerealm/pokerealm-upload.jks`, alias `upload`), encrypted backup instructions, recovery warnings, and signing commands.

---

## 7. APK Signature Verification Status

- **Status:** **NOT RUN** (no signed release APK exists yet).
- Tools available in SDK: `keytool`, `apksigner` (`build-tools/36.0.0`), `apkanalyzer`. Run verification steps in `SIGNING_SETUP_GUIDE.md` immediately after local signing.

---

## 8. Firebase Fingerprint Status

- **Configuration Check:** **PASS** — `app/google-services.json` exists and matches project `gen-lang-client-0086316612` / package `com.aistudio.pokerealm.vnxkpq`. `FirebaseAuthDataSource.kt` uses Jetpack Credential Manager (`GetGoogleIdOption` / `GetSignInWithGoogleOption`) + Firebase Auth (`GoogleAuthProvider`).
- **Release SHA-1 / SHA-256 Registration:** **PENDING** (requires permanent release keystore and manual Firebase Console entry — not altered automatically).
- **Live Authentication Verification:** **NOT RUN** (requires physical device + signed release APK + registered SHA fingerprints).

---

## 9. Physical-Device Test Status

- **Status:** **0 PASS / 0 FAIL / 30 NOT RUN** (no physical device, emulator, or ADB available in container).
- Full 30-scenario test matrix with Test IDs (`PD-01`–`PD-30`), preconditions, steps, expected results, and evidence columns is saved in **`PHYSICAL_DEVICE_TEST_REPORT.md`**.

---

## 10. Security Findings

- **Critical / High / Medium Code Defects:** **None found.**
- Verified protections: non-debuggable release, `allowBackup="false"` with explicit backup exclusions, HTTPS-only API normalization, safe `Intent.ACTION_VIEW` external HTTPS link handling rejecting `http://` & `javascript:`, owner-only Firestore rules with field allowlists and coin caps (`<= 100_000_000`), mutex-serialized atomic Room transactions, PII-redacted release error logging, and `.gitignore` coverage for signing materials.
- **Note:** `isMinifyEnabled = false` remains enabled for `1.0.0` until minified runtime validation can be run on real hardware.

---

## 11. Pokémon IP Review Findings

- Accurate attributions and non-affiliation disclaimers are present across **`CREDITS.md`**, **`README.md`**, **`RELEASE_NOTES_1.0.0.md`**, **`INSTALLATION_GUIDE.md`**, **`ITCH_IO_DISTRIBUTION.md`**, and the in-game **Settings → Credits & Acknowledgements** screen.
- Credits clearly distinguish: **Free API Server** (intermediary service, `https://free-api-server.vercel.app/`), **PokéAPI** (community upstream data source, `https://pokeapi.co/`, BSD 3-Clause *code* license only), third-party open-source library licenses, and **Pokémon-owned intellectual property** (The Pokémon Company, Nintendo, Game Freak, Creatures Inc.).
- **Unresolved IP Concerns (Developer Legal Review Required):** The app uses Pokémon names, terminology (`PokéRealm`, `Pokémon`, `Pokédex`, `Poké Ball`, `PokéCoins`, `Poké Mart`), species/move/ability data, and direct remote artwork/sprite URLs (`raw.githubusercontent.com/PokeAPI/sprites/...`). Neither Free API access, PokéAPI's BSD-3 code license, attribution, nor free non-commercial distribution grants permission to redistribute copyrighted Pokémon assets. This report does **not** make a legal clearance decision on the developer's behalf.

---

## 12. GitHub and itch.io Readiness

- **Staged inside `release/` (no unsigned APKs or AABs):**
  - `RELEASE_NOTES_1.0.0.md`
  - `INSTALLATION_GUIDE.md`
  - `CREDITS.md`
  - `RELEASE_CHECKLIST.md`
  - `README.txt` *(local helper — exclude from public release)*
- **Missing from `release/`:** `PokéRealm-1.0.0.apk` (signed), `SHA256SUMS.txt`, and `PRIVACY_POLICY.md`.
- **itch.io draft:** Ready in `ITCH_IO_DISTRIBUTION.md` (requires `630 × 500 px` cover image, 4–6 real device screenshots, live URLs replacing `<owner>/<repo>` & `<creator>`, signed APK, and checksum).
- **Nothing has been pushed, uploaded, or published.**

---

## 13. Remaining Blockers

1. **Permanent Release Signing & Checksum:** No release keystore is configured (`SIGNING_SETUP_GUIDE.md`).
2. **Firebase Release SHA Fingerprints:** SHA-1 & SHA-256 of the permanent keystore must be registered in Firebase Console for live Google Sign-In.
3. **Missing `PRIVACY_POLICY.md`:** Required for the `release/` package (intentionally not invented; must reflect the developer's real privacy commitments for Google Sign-In / Firestore data).
4. **Physical-Device Regression Testing:** All 30 scenarios (`PD-01`–`PD-30` in `PHYSICAL_DEVICE_TEST_REPORT.md`) are `NOT RUN`.
5. **Unresolved Pokémon IP & Trademark Review:** Developer must evaluate and resolve distribution rights for third-party Pokémon names, terms, artwork, and remote sprite URLs before public distribution (`CREDITS.md`).
6. **Store Visual Assets & Placeholder URLs:** Screenshots, `630 × 500 px` itch.io cover image, and live repository/page URLs remain to be supplied.

---

## 14. Final Release Recommendation

### **`NOT READY`**

Automated code quality is green (**156** Android tests — 119 full baseline + 37 targeted post-baseline additions — plus **5/5** Firestore emulator tests = **161** total automated tests, release compilation & `lintVitalRelease` passing, zero P0/P1 security or functional defects), and credits/attribution documentation is complete. However, material release blockers remain: **release signing**, **Firebase release SHA registration**, **missing `PRIVACY_POLICY.md`**, **30 unexecuted physical-device tests**, and **unresolved third-party Pokémon IP/licensing review**. See **`RELEASE_CHECKLIST.md`** and **`SIGNING_SETUP_GUIDE.md`** for exact step-by-step completion instructions.
