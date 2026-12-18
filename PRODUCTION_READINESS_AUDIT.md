# PokéRealm Production Readiness & Reliability Audit (#20)

**Application:** PokéRealm (`com.aistudio.pokerealm.vnxkpq`)  
**Version:** `1.0.0` (`versionCode = 4`)  
**SDK Targets:** `minSdk = 24` · `targetSdk = 36` · `compileSdk = 36.1`  
**Audit Date:** 2026-12-18  
**Final Readiness Classification:** **CONDITIONALLY READY** *(Codebase, security controls, R8 shrinking, lint, and all 202 automated tests pass; final Play Store release remains gated on external production signing credentials, hosted Privacy Policy URL / Data Safety form, and physical-device runtime validation.)*

---

## Executive Summary & Findings Ledger

Audit **#20** evaluated PokéRealm across all 10 production-readiness pillars while preserving all **#1–#18** UI/UX remediations, **#19** runtime performance optimizations, Room **v7** sequential migrations (`1→7`), Compose `testTag`s, and the strict `<= 500` line limit on UI screen/component Kotlin files.

| Severity | Area | Confirmed Finding | Remediation Applied & Status |
| :--- | :--- | :--- | :--- |
| **HIGH** | `#20.8` | Release build had `isMinifyEnabled = false`, `isCrunchPngs = false`, and no resource shrinking; Firestore/Worker/Credential R8 keep rules were incomplete. | **FIXED** — Enabled `isMinifyEnabled = true`, `isShrinkResources = true`, and `isCrunchPngs = true` in `app/build.gradle.kts`; hardened `app/proguard-rules.pro` (`7.3 MB` unused bytecode stripped verified via `minifyReleaseWithR8`). |
| **HIGH** | `#20.5` | `minSdk = 24` (Android 7.0–8.1) allowed cleartext HTTP by default without an explicit `networkSecurityConfig`. | **FIXED** — Added `app/src/main/res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"`) and wired `android:networkSecurityConfig` in `AndroidManifest.xml`. |
| **HIGH** | `#20.2` | `OkHttpClient` lacked an overall `callTimeout`; `fetchWithRetry` lacked jitter & `Retry-After` handling on HTTP `429`/`503`; move/ability fetches skipped retry; `PokemonApiParser` threw raw `JSONException` on truncated/corrupt payloads. | **FIXED** — Added `.callTimeout(30s)`, `.followSslRedirects(true)`, URI host validation in `PokemonApiService.kt`; caught `JSONException` cleanly in `PokemonApiParser.kt`; upgraded `PokemonCatalogRepository.fetchWithRetry` (`Retry-After`, jitter, non-retry on `401`/`403`/`404`) + safe `.body()?.use { ... }`. |
| **HIGH** | `#20.3` | `AuthRepositoryImpl.init` could leave `sessionState` stuck in `AuthSessionState.Restoring` on unexpected startup error and did not observe out-of-band Firebase user revocation; `FirebaseAuthDataSource` used `runCatching` around suspending `clearCredentialState`. | **FIXED** — Guarded `restoreSessionOnLaunch()` with structured `try/catch` (`CancellationException` rethrown, errors fall back to `Unauthenticated`), observed `authStateFlow()` for `Authenticated -> null` revocation, and replaced `runCatching` in `FirebaseAuthDataSource.kt`. |
| **MEDIUM** | `#20.4` | `GamePreferencesRepository` DataStore lacked a corruption handler; `GameRepository.restoreFromSnapshot` did not sanitize negative stats, duplicate UIDs/items, empty moves, or out-of-range fields before atomic Room restore. | **FIXED** — Added `ReplaceFileCorruptionHandler { emptyPreferences() }` in `GamePreferencesRepository.kt` and `validateAndSanitizeSnapshot()` pre-transaction enforcement in `GameRepository.kt`. |
| **MEDIUM** | `#20.1` / `#20.5` | `Logger` logged unredacted `Log.d`/`Log.i`/`Log.w`/`throwable` details in release builds; `ConnectivityMonitor.checkCurrentConnectivity()` lacked OEM `SecurityException` protection; `HapticEngine`/`AchievementNotifier` held constructor `Context` instead of `applicationContext`. | **FIXED** — Gated debug logs on `BuildConfig.DEBUG` and redacted email patterns in `customLogs.kt`; wrapped `ConnectivityMonitor` check cleanly; retained `applicationContext` and tightened `catch (_: Exception)` in `AndroidServices.kt`. |
| **MEDIUM** | `#20.10` | No automated CI/CD workflow existed in `.github/workflows/`. | **FIXED** — Added `.github/workflows/android-ci.yml` enforcing UI file `<= 500` line limit, secret pattern scan, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and release verification. |
| **INFO** | `#20.8` / `#20.9` | Signed release APK/AAB packaging, external Privacy Policy hosting, Play Console Data Safety questionnaire, and physical device benchmarks require human/external credentials. | **EXTERNAL PREREQUISITE** — Documented in Sections 8, 9, and Final Sign-Off Checklist. |

---

## #20.1 Crash Prevention & ANR Protection

- **Main-Thread & Blocking Guardrails:** All Room queries, DataStore edits, Retrofit/OkHttp calls, and snapshot restores execute on `Dispatchers.IO` or WorkManager background workers (`GameRepository`, `PokemonCatalogRepository`, `GamePreferencesRepository`, `CatalogSyncWorker`).
- **Coroutine Cancellation Propagation:** Verified `CancellationException` is explicitly caught and rethrown across `PokemonCatalogRepository`, `FirestoreDataSource`, `FirebaseAuthDataSource`, `PvpBattleRepository`, `AuthRepositoryImpl`, `GameSyncRepositoryImpl`, `CatalogSyncWorker`, and `SoundEngine`. Replaced remaining suspending `runCatching` calls in `FirebaseAuthDataSource.kt` (`deleteCurrentFirebaseUser`, `signOut`) and `catch (_: Throwable)` in `SoundEngine` (`AndroidServices.kt`).
- **Startup Safety:**
  - `PokeRealmApp.initializeFirebase()` guards `FirebaseApp.initializeApp(this)` and logs safely without crashing startup on misconfigured environments.
  - `AuthRepositoryImpl.restoreSessionOnLaunch()` catches non-cancellation exceptions so the UI never hangs indefinitely on `AuthSessionState.Restoring`.
  - `ConnectivityMonitor.checkCurrentConnectivity()` guards `getNetworkCapabilities()` inside `runCatching { ... }.getOrDefault(false)` to prevent OEM Android `SecurityException` crashes at launch.
  - `GamePreferencesRepository` includes `ReplaceFileCorruptionHandler { emptyPreferences() }` to recover cleanly from damaged preference files.
- **Process Recreation & Lifecycle:** ViewModels rely on persistent Room/DataStore backing sources (`StateFlow` via `SharingStarted.Eagerly`), `PvpBattleViewModel` leaves active rooms cleanly on unauthenticated state transitions, and `GameViewModel.onAuthSessionKeyChanged` resets ephemeral UI stage cleanly across account switches.

---

## #20.2 Network Reliability & Offline Support

- **Transport & Timeouts (`PokemonApiService.kt`):**
  - Enforced `https://` + non-blank URI host validation in `PokemonApiService.normalizeBaseUrl()` with fallback to `https://free-api-server.vercel.app/`.
  - Configured bounded `OkHttpClient` timeouts: `connectTimeout(12s)`, `readTimeout(15s)`, `writeTimeout(12s)`, overall `callTimeout(30s)`, `followSslRedirects(true)`, and `retryOnConnectionFailure(true)`.
  - `HttpLoggingInterceptor` is restricted to `Level.BASIC` in `BuildConfig.DEBUG` and `Level.NONE` in release builds.
- **Retry, Backoff & Payload Safety (`PokemonCatalogRepository.kt`, `PokemonApiParser.kt`):**
  - Upgraded `fetchWithRetry` to respect numeric HTTP `Retry-After` headers on `429`/`503` (bounded by `maxRetryAfterMs`), apply randomized jitter to exponential backoff, fail fast on non-retryable `401`/`403`/`404` (`400..499` excluding `408`/`429`), and propagate `CancellationException` immediately.
  - Routed `getOrFetchMove` and `getOrFetchAbilityDescription` through `fetchWithRetry(maxAttempts = 2)` and ensured every `ResponseBody` is closed with `.use { it.string() }`.
  - Guarded `PokemonApiParser.unwrapObject` and `parsePokemonPage` against `JSONException` so malformed/truncated JSON or HTML gateway error pages fail safely without crashing callers.
- **Offline Continuity:** Bundled `SeedCatalog`, local Room **v7** species/move/ability caches (`30`-day TTL in `CatalogCachePolicy`), guest offline play mode, and DataStore `pendingCloudSync` queueing with automatic retry in `AuthViewModel` when `ConnectivityMonitor.isOnline` returns `true`.

---

## #20.3 Authentication & Session Security

- **Authentication Mechanism:** Real Firebase Auth + Google Identity Services via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` / `GetGoogleIdOption` silent restore). Zero hardcoded credentials and zero unprovisioned `signInAnonymously()` calls.
- **Session Expiration & Revocation:** `AuthRepositoryImpl` now observes `FirebaseAuthDataSource.authStateFlow()` so if an active `Authenticated` Firebase session is revoked or invalidated out-of-band, local session sync metadata is cleared and `sessionState` transitions cleanly to `AuthSessionState.Unauthenticated` (without disrupting `Guest` mode).
- **Sign-Out & Multi-Account Isolation:** `SignOutUseCase` attempts non-destructive cloud backup before signing out (`SignOutOutcome.BackupFailed` warns users when offline/conflicted instead of silently discarding unsynced progress), clears `CredentialManager` state, clears local Room progress via `clearLocalUserProgress()`, and resets active PvP room observers in `PokeRealmRoot` (`pvpBattleViewModel.leaveRoomLocally()`).
- **Account Deletion:** `DeleteAccountUseCase` / `AuthRepositoryImpl.deleteAccount` forces fresh Google Sign-In re-authentication (`reauthenticateWithGoogle`), deletes Firestore cloud documents (`deleteAllUserData`), deletes the Firebase Auth user, clears Credential Manager state, and wipes local Room/DataStore user state.

---

## #20.4 Data Integrity, Room Persistence, Backup & Restore

- **Room Schema & Migrations:** `PokeRealmDatabase` runs at `version = 7` with complete sequential migrations `MIGRATION_1_2` through `MIGRATION_6_7` and **zero** `fallbackToDestructiveMigration()`.
- **Pre-Transaction Snapshot Validation (`GameRepository.validateAndSanitizeSnapshot`):**
  - Rejects empty or zero-species snapshots (`CloudDataCorruptedException`) *before* `db.withTransaction` touches existing Room tables, preserving current user data intact on corrupted restores.
  - Deduplicates positive `OwnedPokemon.uid` collisions, clamps levels (`1..100`), stats (`>= 1`), HP (`0..maxHp` with `maxHp >= 1`), empty moves (guarantees safe fallback move), normalizes party slots (`0..5`, max `6`, guarantees at least `1` active party member), reconciles zone/story flags via `StoryProgressionEngine`, and deduplicates `InventoryItem` and `PokedexEntry` collections.
- **Cloud Conflict & Concurrency Protection:** `FirestoreDataSource` enforces optimistic concurrency versioning (`expectedBaseVersion` inside `firestore.runTransaction`), payload size bounds, and strict chunk validation (`CloudJsonCodec` / `CloudDataCorruptedException`).
- **Auto-Backup Exclusion:** `AndroidManifest.xml` enforces `android:allowBackup="false"`, reinforced by `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` excluding `database`, `sharedpref`, and `datastore/` from cloud backup and device-to-device transfer so signed-out/deleted accounts never resurrect stale data.

---

## #20.5 Data Privacy & Application Security

- **Cleartext & Transport Security:** `res/xml/network_security_config.xml` explicitly sets `<base-config cleartextTrafficPermitted="false" />` across API 24–36, closing the API 24–27 cleartext loophole.
- **Firebase Security Rules (`firestore.rules`):** Zero-trust ownership enforcement (`isOwner(userId)`), strict field allowlists (`hasOnly`), bounded field types/lengths/numeric ranges, `request.time` timestamp validation, and PvP state-machine/turn-transition guards.
- **Release Logging & Secret Hygiene:**
  - `Logger` (`customLogs.kt`) suppresses `success`/`info`/`warning` logs when `!BuildConfig.DEBUG` and redacts email patterns / raw exception stacks in release `error`/`throwableError` logs.
  - `FirestoreErrorHelper.kt` emits minimal metadata only when `!BuildConfig.DEBUG`.
  - Secret scan across `app/src` and `.github` confirmed `0` hardcoded API keys, private keys, or keystore passwords. `build.gradle.kts` reads signing credentials strictly from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and uses the Secrets Gradle Plugin (`.env` / `.env.example`).
- **Component Exposure:** Only launcher `com.example.MainActivity` is `exported="true"` in `app/src/main/AndroidManifest.xml`; `0` app services, receivers, or content providers are exported, and no custom deep-link `intent-filter` URI schemes exist to hijack.

---

## #20.6 Permissions & Android 15/16 Compatibility

- **Minimal Manifest Permissions:** `AndroidManifest.xml` declares only:
  - `android.permission.INTERNET` (install-time)
  - `android.permission.ACCESS_NETWORK_STATE` (install-time)
  - `android.permission.VIBRATE` (install-time)
  - `android.permission.POST_NOTIFICATIONS` (runtime-requested in `SettingsScreen.kt` on API 33+ via `ActivityResultContracts.RequestPermission`)
  - Zero broad storage (`READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`), location, camera, or microphone permissions.
- **PendingIntent & Export Safety:** `AchievementNotifier` creates notification tap `PendingIntent`s using `PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE` and gracefully checks `POST_NOTIFICATIONS` before notifying on Android 13+.
- **Android 15/16 (`targetSdk = 36`):** Edge-to-edge (`enableEdgeToEdge()`) + `WindowInsets.safeDrawing` are active across UI screens; Compose `BackHandler` integrates cleanly with `activity-compose:1.10.1`; `dependenciesInfo { includeInApk = false; includeInBundle = true }` follows modern Play guidance.

---

## #20.7 Battery, Background Work & Resource Management

- **WorkManager Discipline (`CatalogSyncWorker.kt`):** One-time and periodic (`7`-day `ExistingPeriodicWorkPolicy.KEEP`) catalog sync jobs require `NetworkType.CONNECTED`, use exponential backoff (`30s` / `1m`), and skip network I/O entirely when `isCatalogCacheValid()` holds.
- **Audio & System Callbacks:** `SoundEngine` (`AndroidServices.kt`) pauses and cancels `bgmJob` in `MainActivity.onPause()`, synthesizes short static `AudioTrack` buffers with `try/finally` `stop()` + `release()`, and checks `isActive` cleanly. `SystemClockBroadcastObserver` unregisters its receiver in `onPause()`.
- **Image Caching (`PokeRealmApp.kt`):** Shared singleton Coil `ImageLoader` caps memory cache at `25%` of available memory and disk cache at `100 MB`.
- **Context Retention:** `HapticEngine` and `AchievementNotifier` now unwrap `context.applicationContext` instead of retaining potentially short-lived Activity contexts.

---

## #20.8 Release Build, R8 Shrinking & Resource Optimization

- **Build Configuration (`app/build.gradle.kts`):**
  - `release` build type now enables `isMinifyEnabled = true`, `isShrinkResources = true`, and `isCrunchPngs = true`.
  - Preserved `signingConfigs` (`release` and `debugConfig`), `signingConfig` assignments, `compileSdk = 36`, `targetSdk = 36`, and `minSdk = 24`.
- **ProGuard / R8 Rules (`app/proguard-rules.pro`):**
  - Keep rules verified for `@Keep`, Firestore `@IgnoreExtraProperties` / `UserAccount`, `@com.squareup.moshi.*`, Retrofit `PokemonApiService` + `Continuation`, Room `@Entity` / `RoomDatabase`, `CatalogSyncWorker`, `androidx.credentials.*`, `com.google.android.libraries.identity.googleid.*`, domain `enum` `values()`/`valueOf()`, and R8 log stripping for `Log.v/d/i`.
- **Verified Build Metrics:**
  - Debug APK (`app-debug.apk`): `33 MB`
  - R8 Shrinking Output (`minifyReleaseWithR8`): **PASSED** — minified `classes.dex` is `7.7 MB` with `7.3 MB` unused code removed (`usage.txt`), `86 MB` mapping file generated (`mapping.txt`), `59 KB` merged `configuration.txt`, and `1.3 MB` `seeds.txt`.
  - Shrunk Release Resources (`convertShrunkResourcesToBinaryRelease`): `3.7 MB` (`shrunk-resources-binary-format-release.ap_`).
  - Release Lint (`:app:lintVitalRelease`): **PASSED** (0 fatal issues).
  - Signed Release APK/AAB (`:app:packageRelease` / `:app:bundleRelease`): Blocked **only** by absent production upload keystore `/app/applet/my-upload-key.jks` and signing env vars (`STORE_PASSWORD`, `KEY_PASSWORD`) in this build container.

---

## #20.9 Google Play Production Readiness

- **Policy Compliance Checked:**
  - App title `"PokéRealm"` is 9 characters (`<= 30`), free of emojis, ALL CAPS, or promotional spam (`strings.xml`).
  - `CreditsScreen.kt` / `CREDITS.md` clearly disclaim non-affiliation with Nintendo / The Pokémon Company / Game Freak / Creatures Inc. and document Free API Server, PokéAPI, open-source libraries, and bundled SIL OFL fonts.
  - Zero dynamic code loading (DCL) and zero prohibited storage/media/location permissions.
- **Play Console Data Disclosure Mapping (Required External Entry):**
  - **Account Info (Google Sign-In / Firebase Auth):** Name, email address, user ID (`uid`), and profile photo URL are collected **optionally** (Guest Mode requires no account) for authentication and cloud save sync; account & cloud data can be permanently deleted in-app (`DeleteAccountUseCase`).
  - **App Activity / Game Progress (Cloud Firestore):** Trainer profile, party, Pokédex, inventory, adventure progress, and PvP room turns are transmitted over TLS when signed in.
  - **Crash / Diagnostics:** Firebase SDKs / OkHttp run over HTTPS; no third-party ad SDKs are included.
- **External Prerequisites Before Store Submission:**
  1. Host a public **Privacy Policy URL** and link it in Google Play Console + optionally in `CreditsScreen` once URL is live.
  2. Complete the Play Console **Data Safety** declaration matching the Google Sign-In + Firestore flows above and attach the IP/fan-project authorization or Store listing compliance review as applicable.

---

## #20.10 CI/CD & Automated Release Verification

- **Added `.github/workflows/android-ci.yml`:**
  - Runs on `push` / `pull_request` to `main`/`master` and `workflow_dispatch`.
  - Enforces UI `.kt` file `<= 500` lines gate (`ui/screens` & `ui/components`), secret-pattern scan, `./gradlew :app:assembleDebug`, `./gradlew :app:testDebugUnitTest`, `./gradlew :app:lintDebug`, and release build verification (signed `assembleRelease` + `bundleRelease` when CI keystore secrets are present, otherwise `:app:compileReleaseKotlin`).

---

## Verification Ledger (Exact Command Results)

| Verification Command / Check | Outcome | Exact Observed Evidence |
| :--- | :--- | :--- |
| `./gradlew clean :app:assembleDebug :app:testDebugUnitTest --rerun-tasks --console=plain` | **PASSED** | `BUILD SUCCESSFUL` (50 tasks executed); `24` test suites, **`202` tests passed**, `0` failures, `0` errors, `0` skipped (includes all `10` new tests in `ProductionReadinessAuditTest`). |
| `./gradlew :app:lint --console=plain` | **PASSED** | `BUILD SUCCESSFUL` (`lintDebug` completed with `0` errors; report at `app/build/reports/lint-results-debug.html`). |
| `./gradlew :app:minifyReleaseWithR8 --no-parallel --max-workers=2 --console=plain` | **PASSED** | `BUILD SUCCESSFUL`; R8 code shrinking, Compose mapping, and `optimizeReleaseResources` succeeded (`usage.txt` `7.3 MB`, `shrunk-resources-binary-format-release.ap_` `3.7 MB`). |
| `./gradlew :app:assembleRelease :app:bundleRelease --no-parallel --max-workers=2 --console=plain` | **PARTIAL / KEYSTORE GATED** | `:app:lintVitalRelease` and `:app:buildReleasePreBundle` **PASSED**; `:app:packageRelease` failed as expected because `/app/applet/my-upload-key.jks` is not committed in the repository. |
| UI `.kt` `<= 500` line check (`ui/screens` & `ui/components`) | **PASSED** | `0` files exceed 500 lines (`PokemonInfoDialogSections.kt` max 499 lines). |
| Secret pattern scan (`app/src`, `.github`) | **PASSED** | `NO_SECRETS_FOUND` (`0` API keys, private keys, or keystore passwords). |
| Physical Device UI / Audio / Haptics / Live Auth E2E | **PENDING DEVICE** | Container has no Android emulator/ADB; requires verification on physical hardware or Firebase Test Lab before Play rollout. |

---

## Final Release Sign-Off Verdict: **CONDITIONALLY READY**

PokéRealm's engineering, security, reliability, R8 optimization, lint, and automated regression suite are **ready for staging/internal testing** immediately. To transition to **READY FOR GOOGLE PLAY PRODUCTION**, complete these 3 external release actions:
1. Supply your upload keystore (`KEYSTORE_PATH` / `my-upload-key.jks`, `STORE_PASSWORD`, `KEY_PASSWORD`) in GitHub Secrets / local release environment and run `./gradlew :app:assembleRelease :app:bundleRelease` to produce the signed Play App Bundle (`.aab`).
2. Publish your Privacy Policy URL and complete the Google Play Console **Data Safety** and **App Content** declarations.
3. Run a physical-device smoke pass covering R8 release build launch, Google Sign-In (`CredentialManager`), PvP Firestore room sync, haptics/audio, and `POST_NOTIFICATIONS` permission prompt on Android 13–16.
