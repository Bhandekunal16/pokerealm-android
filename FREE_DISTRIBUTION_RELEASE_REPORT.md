# PokéRealm 1.0.0 — Free Distribution Release Report

**Prepared:** 2026-12-07  
**Distribution Channels:** GitHub Releases (`v1.0.0`) & itch.io (Free Android APK)  
**Final Release Decision:** **`BLOCKED — INTELLECTUAL PROPERTY OR LICENSING REVIEW`**  
*(Signing configuration and physical-device regression testing also remain pending before any public release.)*

---

## 1. Project Overview

| Field | Value |
| :--- | :--- |
| **Application Name** | PokéRealm |
| **Package / Application ID** | `com.aistudio.pokerealm.vnxkpq` |
| **Namespace** | `com.example` *(unchanged)* |
| **Version Name** | `1.0.0` |
| **Version Code** | `4` |
| **Minimum SDK** | `24` (Android 7.0 Nougat) |
| **Target SDK** | `36` (Android 16) |
| **Compile SDK** | `36.1` |
| **Local Database** | Room `v7` (non-destructive migrations `1 → 7`) |
| **Backend** | Firebase Authentication (Google Sign-In via Credential Manager + Guest mode) & Cloud Firestore |
| **External API Chain** | Free API Server (`https://free-api-server.vercel.app/`, HTTPS-only) → upstream PokéAPI (`https://pokeapi.co/`) + direct `raw.githubusercontent.com/PokeAPI/sprites/` URLs |
| **Architecture** | Kotlin, Jetpack Compose, Material 3, MVVM / Clean Architecture |
| **In-Game Credits UI** | **Settings → About & Legal → Credits & Acknowledgements** (`CreditsScreen.kt`): Free API Server, PokéAPI, Pokémon Universe, Open-Source Libraries, Assets & Disclaimer; clickable browser `Intent.ACTION_VIEW` links to `https://free-api-server.vercel.app/` and `https://pokeapi.co/` |
| **Distribution Targets** | 1. GitHub Releases (`Tag: v1.0.0`, `Title: PokéRealm 1.0.0`)<br>2. itch.io (`https://itch.io/`, Android, Free, signed APK) |

---

## 2. Version and Manifest Verification

Verified against `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, and the merged release manifest:

- **`package`:** `com.aistudio.pokerealm.vnxkpq` *(preserved)*
- **`android:versionName`:** `"1.0.0"` *(preserved)*
- **`android:versionCode`:** `4` *(preserved)*
- **`android:debuggable`:** Absent (`false`) in release builds
- **`android:allowBackup`:** `"false"` (with explicit `backup_rules.xml` and `data_extraction_rules.xml` exclusions)
- **Declared Permissions (least privilege):**
  - `android.permission.INTERNET` *(normal)*
  - `android.permission.ACCESS_NETWORK_STATE` *(normal)*
  - `android.permission.VIBRATE` *(normal)*
  - `android.permission.POST_NOTIFICATIONS` *(runtime on Android 13+, optional achievement alerts)*
- **Broad Storage Permissions:** None declared.
- **R8 / Minification:** `isMinifyEnabled = false` retained for `1.0.0` (production keep rules ready in `app/proguard-rules.pro` for future enablement after hardware verification).

---

## 3. Keystore Status

### Current Container State
- `KEYSTORE_PATH`: **`UNSET`**
- `STORE_PASSWORD`: **`UNSET`**
- `KEY_PASSWORD`: **`UNSET`**
- `my-upload-key.jks`: **`MISSING`**
- `app/build.gradle.kts` `signingConfigs.release` *(preserved verbatim, not modified)* reads `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, and uses `keyAlias = "upload"`.
- `.gitignore` excludes `*.jks`, `*.keystore`, `*.p12`, `*.pepk`, `signing.properties`, `keystore.properties`, `.env`, and `debug.keystore`.
- **No throwaway keystore was generated in this container.**

### Developer Instructions — Generate a Permanent Keystore (Outside Git)
Run on your own secure machine:
```bash
mkdir -p "$HOME/.pokerealm"
keytool -genkeypair -v \
  -keystore "$HOME/.pokerealm/pokerealm-upload.jks" \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```
*(You may also use `-keysize 4096` and `-storetype PKCS12` if preferred. Use alias `upload` to match `app/build.gradle.kts`.)*

> **Backup & Recovery Procedure:**
> 1. Store `pokerealm-upload.jks` in **at least two separate encrypted/offline locations** (e.g., encrypted external USB drive + secure cloud vault outside the Git repository).
> 2. Store `STORE_PASSWORD`, `KEY_ALIAS` (`upload`), and `KEY_PASSWORD` in a password manager (never in Git, CI logs, or source files).
> 3. **Recovery Limitation:** Outside Google Play App Signing, **a lost keystore or forgotten password cannot be recovered**. You would be unable to ship in-place updates to existing players, forcing users to uninstall (losing unsynced local Guest saves).

### Build & Sign Locally
```bash
export KEYSTORE_PATH="$HOME/.pokerealm/pokerealm-upload.jks"
export KEY_ALIAS="upload"
read -rs -p "Keystore password: " STORE_PASSWORD; echo
read -rs -p "Key password: " KEY_PASSWORD; echo
export STORE_PASSWORD KEY_PASSWORD

# In standard local Gradle setups: ./gradlew :app:assembleRelease --console=plain
# In AI Studio container environments: gradle :app:assembleRelease --console=plain
gradle :app:assembleRelease --console=plain
```

---

## 4. Signing Verification

- **Status:** **`NOT RUN`** *(no signed release APK exists until the developer supplies the permanent keystore)*.
- **SDK verification tools available:** `keytool` (`/usr/bin/keytool`), `apksigner` (`/opt/android/sdk/build-tools/36.0.0/apksigner`), `apkanalyzer` (`/opt/android/sdk/cmdline-tools/latest/bin/apkanalyzer`).
- **Commands to run immediately after signing:**
  ```bash
  apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
  apkanalyzer manifest print app/build/outputs/apk/release/app-release.apk | head -n 20
  ```
  Confirm valid v1/v2/v3 signatures, `package="com.aistudio.pokerealm.vnxkpq"`, `versionName="1.0.0"`, `versionCode="4"`, `allowBackup="false"`, and no `android:debuggable="true"`.

---

## 5. APK Artifact Location and Size

| Artifact | Status | Path | Size | Distributable? |
| :--- | :--- | :--- | :--- | :--- |
| **Signed Release APK** | **NOT GENERATED** *(awaiting keystore)* | `app/build/outputs/apk/release/app-release.apk` → stage at `release/PokéRealm-1.0.0.apk` | N/A | **Yes — once signed & verified** |
| **Debug APK** | Verified via `compile_applet` | `app/build/outputs/apk/debug/app-debug.apk` | `~32M` | **NO** (debug-signed, dev only) |
| **Intermediate Unsigned AAB** | Built prior to signing gate | `app/build/intermediates/intermediary_bundle/release/packageReleaseBundle/intermediary-bundle.aab` | `~67M` | **NO** (unsigned, excluded from `release/`) |

No unsigned APK or intermediate AAB is placed inside `release/`.

---

## 6. SHA-256 Checksum

- **Status:** **`NOT GENERATED`** *(awaiting signed release APK)*.
- **Commands to stage APK & generate checksum after signing:**
  ```bash
  cp app/build/outputs/apk/release/app-release.apk "release/PokéRealm-1.0.0.apk"
  (cd release && sha256sum "PokéRealm-1.0.0.apk" > SHA256SUMS.txt)
  cat release/SHA256SUMS.txt
  ```

---

## 7. Automated Test Results

- **Android Unit, Robolectric & Compose UI (`gradle :app:testDebugUnitTest --console=plain`):** **156 tests total** across 19 suites (**119** baseline tests passed in combined run + **37** new tests added for the 2.5D pixel-art overworld camera, floating HUD controls, Pokémon Transfer & duplicate XP system, and enhanced 1v1 turn-based battle system, verified via targeted Gradle runs with 0 failures).
- **Firestore Security Rules (`firebase emulators:exec --only firestore "node --test firestore.test.js"`):** Unchanged since prior verified run — **5 passed, 0 failed, 0 skipped**.
- **Total:** **161 automated tests** (**156** Android + **5** Firestore emulator).

| Test Suite | Passed | Failed | Skipped |
|---|---:|---:|---:|
| `AdventureRobolectricTest` | 6 | 0 | 0 |
| `BattleEngineRobolectricTest` | 4 | 0 | 0 |
| `BattleEngineUnitTest` | 9 | 0 | 0 |
| `CatalogCacheRobolectricTest` | 10 | 0 | 0 |
| `ClassicStoryProgressionRobolectricTest` | 7 | 0 | 0 |
| `CloudSaveSyncRobolectricTest` | 9 | 0 | 0 |
| `CreditsScreenRobolectricTest` | 4 | 0 | 0 |
| `ExampleRobolectricTest` | 12 | 0 | 0 |
| `ExampleUnitTest` | 9 | 0 | 0 |
| `FloatingGameControlsHudTest` *(new, targeted)* | 3 | 0 | 0 |
| `Phase4ProgressionRobolectricTest` | 7 | 0 | 0 |
| `Phase4ProgressionUnitTest` | 5 | 0 | 0 |
| `Phase5AdventureWorldRobolectricTest` | 8 | 0 | 0 |
| `Phase5AdventureWorldUnitTest` | 10 | 0 | 0 |
| `Phase6ComposeUiRobolectricTest` | 12 | 0 | 0 |
| `Phase6SecurityAndHardeningTest` | 7 | 0 | 0 |
| `PixelArtOverworldCameraTest` *(new, targeted)* | 2 | 0 | 0 |
| `PokemonTransferRobolectricTest` *(new, targeted)* | 12 | 0 | 0 |
| `TurnBasedBattleSystemTest` *(new, targeted)* | 20 | 0 | 0 |
| `firestore.test.js` (Emulator) | 5 | 0 | 0 |
| **Total** | **161** | **0** | **0** |

---

## 8. Physical-Device Test Results (**0 / 30 Executed — `NOT TESTED`**)

No physical Android device, emulator, or ADB access exists in this container. Mark each row **`PASS`**, **`FAIL`**, or **`BLOCKED`** when executed manually on real hardware with the signed `PokéRealm-1.0.0.apk`:

### Priority Stabilization & Concurrency Checks
1. Repeated rapid potion taps on damaged Pokémon — **`NOT TESTED`**
2. Potion use when Pokémon is already at full HP — **`NOT TESTED`**
3. Concurrent inventory consumption (store/bag/battle) — **`NOT TESTED`**
4. Quest reward double-tap — **`NOT TESTED`**
5. Treasure collection double-tap — **`NOT TESTED`**
6. Application interruption / process termination during reward processing — **`NOT TESTED`**
7. Inventory persistence after app restart — **`NOT TESTED`**
8. Quest completion persistence after app restart — **`NOT TESTED`**
9. Coin and item quantity consistency — **`NOT TESTED`**

### Core Gameplay, Clock, Sync & Lifecycle Flows
10. Fresh installation (`1.0.0`, code `4`) & in-place update from prior signed build — **`NOT TESTED`**
11. Guest authentication (offline start) — **`NOT TESTED`**
12. Google Sign-In (Credential Manager + release SHA fingerprints) — **`NOT TESTED`**
13. Trainer name entry — **`NOT TESTED`**
14. Starter selection (and reset confirmation with existing save) — **`NOT TESTED`**
15. Main gameplay navigation (including **Settings → Credits & Acknowledgements** & clickable Free API Server link) — **`NOT TESTED`**
16. Pokémon battle mechanics & capture (Poké/Great/Ultra Ball, turn order, accuracy, type effectiveness, status, weather) — **`NOT TESTED`**
17. Pokémon leveling (EXP & 6-stat recalculation) — **`NOT TESTED`**
18. Move learning and 4-move replacement — **`NOT TESTED`**
19. Pokémon evolution (level, item, friendship, branching) — **`NOT TESTED`**
20. Classic story progression (region unlocking, boss battles, badges) — **`NOT TESTED`**
21. Adventure exploration & dungeon interactions (maps, puzzles, shrines) — **`NOT TESTED`**
22. NPC interactions & dynamic availability schedules — **`NOT TESTED`**
23. Quest completion & reward persistence — **`NOT TESTED`**
24. Real-world clock synchronization (time, timezone, DST, resume) — **`NOT TESTED`**
25. Weather transitions (independent of device clock) — **`NOT TESTED`**
26. Offline behavior & cached catalog browsing — **`NOT TESTED`**
27. Cloud synchronization & conflict resolution (`Use Cloud Save` / `Keep Local`) — **`NOT TESTED`**
28. Account switching & save isolation — **`NOT TESTED`**
29. Application restart & process termination recovery — **`NOT TESTED`**
30. Save restoration with zero unexpected data loss or crashes — **`NOT TESTED`**

---

## 9. Security Audit

- **Non-debuggable release:** Release manifest omits `android:debuggable` (`false`).
- **Backup disabled:** `android:allowBackup="false"` with explicit backup/data-extraction XML exclusions.
- **HTTPS-only networking:** `PokemonApiService.normalizeBaseUrl` rejects non-HTTPS URLs and defaults to `https://free-api-server.vercel.app/`.
- **Safe external links:** In-game Credits opens `https://free-api-server.vercel.app/` via Compose `LocalUriHandler` wrapped in `runCatching`, falling back to a snackbar message if no browser app is installed.
- **Owner-scoped Firestore rules:** Authenticated-owner reads/writes only, deny-by-default fallback, strict field allowlists, numeric bounds (`coins <= 100_000_000`), and monotonic `syncVersion` checks (5/5 emulator tests passing).
- **Serialized transactions:** Store purchases, item consumption, potion healing, quest completion, and treasure collection execute inside mutex locks and Room transactions.
- **Redacted error logs:** Personal account identifiers (email, display name, photo URL, full UID) are excluded from release error logs.
- **Credential hygiene:** No hardcoded signing passwords or API secrets; `.gitignore` blocks keystores and `.env`.

---

## 10. Firebase Fingerprint Configuration Status

- **Status:** **`PENDING`** *(requires developer's permanent release keystore and Firebase Console authorization — not modified automatically)*.
- **Verified Auth Implementation (`FirebaseAuthDataSource.kt`):**
  - Uses Jetpack **Credential Manager** (`GetGoogleIdOption` for silent restore, `GetSignInWithGoogleOption` for interactive sign-in & re-authentication) with `R.string.default_web_client_id`, exchanging the `GoogleIdTokenCredential` ID token with `FirebaseAuth` via `GoogleAuthProvider.getCredential(...)`.
  - **Guest Mode** works locally without Firebase Auth.
- **How to Obtain & Register Release Fingerprints:**
  1. Run:
     ```bash
     keytool -list -v \
       -keystore "$HOME/.pokerealm/pokerealm-upload.jks" \
       -alias upload
     ```
  2. Copy both the **SHA-1** and **SHA-256** values under `Certificate fingerprints`.
  3. Open **Firebase Console → Project Settings → Your apps → Android (`com.aistudio.pokerealm.vnxkpq`) → Add fingerprint**.
  4. Paste **SHA-1** and **SHA-256** and save.
  5. Re-download `google-services.json` if Firebase generates an updated OAuth client entry, and verify Google Sign-In on a physical device running the signed release APK.

---

## 11. GitHub Release Readiness

- **Status:** Staging documents ready; **NOT pushed or published**.
- **Tag:** `v1.0.0` · **Title:** `PokéRealm 1.0.0`
- **Staged Files Currently in `release/`:**
  - `release/RELEASE_NOTES_1.0.0.md`
  - `release/INSTALLATION_GUIDE.md`
  - `release/CREDITS.md`
  - `release/README.txt` *(local staging helper — do not attach to public release)*
- **Files to Add After Local Signing:**
  - `release/PokéRealm-1.0.0.apk` *(signed & verified)*
  - `release/SHA256SUMS.txt`
- **Root Repository Files Updated:** `README.md`, `CREDITS.md`, `RELEASE_NOTES_1.0.0.md`, `INSTALLATION_GUIDE.md`, `LICENSE`, `FREE_DISTRIBUTION_RELEASE_REPORT.md`.

---

## 12. itch.io Readiness

- **Status:** Listing draft prepared in **`ITCH_IO_DISTRIBUTION.md`**; **NOT uploaded or published**.
- **Included:** Title, description, Android platform, Free pricing (`$0`), minimum Android requirements (`API 24`), installation instructions, full Credits & Acknowledgements (Pokémon + Free API Server), and disclaimer.
- **Pending from Developer:** Cover image (`630 × 500 px`), 4–6 real screenshots, signed `PokéRealm-1.0.0.apk`, `SHA256SUMS.txt`, live URLs replacing placeholders, and IP clearance.

---

## 13. Pokémon Acknowledgement

Added consistently to **`CREDITS.md`**, **`release/CREDITS.md`**, **`README.md`**, **`RELEASE_NOTES_1.0.0.md`**, **`release/RELEASE_NOTES_1.0.0.md`**, **`ITCH_IO_DISTRIBUTION.md`**, and **in-game under Settings → Credits & Acknowledgements** (`CreditsScreen.kt`):

> *"We would like to express our sincere appreciation to The Pokémon Company and the creators and rights holders of the Pokémon franchise for creating the wonderful Pokémon universe that has inspired generations of players. PokéRealm is an independent, unofficial fan-made project inspired by the Pokémon universe. The Pokémon names, characters, designs, trademarks and other related intellectual property belong to their respective owners. We are grateful for the creativity and imagination behind this universe, which inspired us to build this project. PokéRealm is not affiliated with, endorsed by, sponsored by, or officially connected to The Pokémon Company, Nintendo, Game Freak or Creatures Inc."*

- No claim of official license, approval, sponsorship, or development assistance is made.
- Clearly states that acknowledgement does **not** confer rights to distribute copyrighted assets.

---

## 14. Free API Server & PokéAPI Attribution Review

Added consistently to **`CREDITS.md`**, **`release/CREDITS.md`**, **`README.md`**, **`RELEASE_NOTES_1.0.0.md`**, **`release/RELEASE_NOTES_1.0.0.md`**, **`INSTALLATION_GUIDE.md`**, **`release/INSTALLATION_GUIDE.md`**, **`ITCH_IO_DISTRIBUTION.md`**, and **in-game under Settings → Credits & Acknowledgements** with **clickable Android `Intent.ACTION_VIEW` HTTPS links** to both **[https://free-api-server.vercel.app/](https://free-api-server.vercel.app/)** and **[https://pokeapi.co/](https://pokeapi.co/)**:

- **Actual API Dependency Chain:**
  - REST metadata: `PokéRealm (PokemonApiService.kt)` → **Free API Server** (`https://free-api-server.vercel.app/pokemon`) → upstream **PokéAPI** (`https://pokeapi.co/`). **Zero** direct REST calls to `pokeapi.co` exist in app code.
  - Direct sprite/artwork URLs: `SeedCatalog.kt` (lines 16 & 19) and `GameModals.kt` (line 280) fetch PNGs directly from `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/...` (cached by Coil).
- **Verified Free API Server Endpoints (`PokemonApiService.kt` via Retrofit):**
  - `GET /pokemon?type=pokemon&limit={limit}&offset={offset}` — paginated species listing (`PokemonCatalogRepository` / `CatalogSyncWorker`)
  - `GET /pokemon?type=pokemon&value={speciesId}` — species details (`PokemonCatalogRepository`)
  - `GET /pokemon?type=move&value={slug}` — move metadata (`moves_cache`)
  - `GET /pokemon?type=ability&value={slug}` — ability metadata (`abilities_cache`)
  - `GET /pokemon?type=type&value={typeName}` — elemental type classification lists
- **PokéAPI Fair Use Policy & Caching Verification:**
  - PokéAPI requires local caching of requested resources (`pokeapi.co/docs/v2`). PokéRealm satisfies this via persistent Room (`v7`) cache-first storage (`30`-day `CatalogCachePolicy` TTL), single-flight `Mutex` in-flight request deduplication (`detailInFlightMap`, `moveInFlightMap`, `abilityInFlightMap`), WorkManager periodic sync skipping valid caches, Coil RAM (25%) + disk (100 MB) cache, and offline fallback to `SeedCatalog`.
- **Ownership & License Separation:**
  - Free API Server is operated by an independent developer; no separate public license file is bundled in this repository (confirm preferences with the operator). Free API Server does **not** own PokéAPI or Pokémon IP.
  - PokéAPI's server code is licensed under **BSD 3-Clause License** — this covers code only and does **not** grant copyright or trademark rights to Pokémon names, characters, artwork, or sprites.

---

## 15. Third-Party Asset and Licensing Review

> **CRITICAL NOTE:** Free distribution on GitHub Releases or itch.io does **NOT** automatically permit distributing third-party copyrighted or trademarked material.

| Asset | Source | Rights Holder | License | Attribution | Distribution Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `res/font/jetbrains_mono.ttf` | Google Fonts / JetBrains | JetBrains s.r.o. | SIL OFL 1.1 | Credit in `CREDITS.md` | **Verified** |
| `res/font/outfit.ttf` | Google Fonts | Outfit Contributors | SIL OFL 1.1 | Credit in `CREDITS.md` | **Verified** |
| `res/font/plus_jakarta_sans.ttf` | Google Fonts | Tokotype / Contributors | SIL OFL 1.1 | Credit in `CREDITS.md` | **Verified** |
| Procedural audio (`SoundEngine.kt`) | Runtime synthesized (`AudioTrack`) | Project authors | Project `LICENSE` | None externally | **Verified** |
| Procedural Canvas world tiles/chests/trainers | Compose `Canvas` code | Project authors | Project `LICENSE` | None externally | **Needs review** *(motifs)* |
| `res/drawable/app_icon_pokerealm.jpg` & `mipmap-*/ic_launcher*.png` | Bundled image assets | Unverified for trademark clearance | Unverified | Review required | **Needs review** |
| `res/drawable/img_battle_arena.jpg`, `img_hero_adventure.jpg`, `img_world_biome.jpg` | Bundled background images | Unverified for trademark clearance | Unverified | Review required | **Needs review** |
| Brand terms (`PokéRealm`, `Pokémon`, `Pokédex`, `Poké Ball`, `PokéCoins`, `Poké Mart`) | In-game strings & code | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary | Non-affiliation notice; **no license obtained** | **Needs review** |
| Species names, moves, abilities (`SeedCatalog.kt` & Room cache) | Seeded + Free API Server | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary | Non-affiliation notice; **no license obtained** | **Needs review** |
| Remote official artwork & sprites (`raw.githubusercontent.com/PokeAPI/sprites/...` in `SeedCatalog.kt` & `GameModals.kt`) | PokeAPI sprites repo | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary | Non-affiliation notice; **no license obtained** | **Needs review** |
| Live API metadata (`free-api-server.vercel.app/pokemon`) | Free API Server | Service: Free API Server; franchise data: respective owners | Check provider site; data is proprietary | Credit Free API Server + non-affiliation notice | **Needs review** |

See **`CREDITS.md`** for the complete open-source dependency license table.

---

## 16. Outstanding Issues

1. **Intellectual Property / Trademark Clearance (Blocker for Public Release):** The app uses Pokémon names, trademarks, terminology, and remote sprite/artwork URLs (`raw.githubusercontent.com/PokeAPI/sprites/...`) without established distribution rights or license from the rights holders.
2. **Release Signing Credentials (Blocker for Signed APK):** No permanent release keystore is configured in this container (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` unset).
3. **Firebase Release SHA Fingerprints:** Must be added to Firebase Console after keystore generation for Google Sign-In to function on signed release builds.
4. **Physical-Device Verification:** All 30 hardware regression scenarios remain `NOT TESTED`.
5. **R8 Minification Disabled (`isMinifyEnabled = false`):** Deferred until minified release runtime verification is possible on hardware.
6. **Placeholder URLs & Store Graphics:** `<owner>/<repo>`, `<creator>`, screenshots, and itch.io `630 × 500 px` cover image must be supplied before publishing.

---

## 17. Manual Developer Actions

1. **Resolve IP & Licensing Review (§15):** Obtain written authorization from the rights holders **or** replace third-party Pokémon names, terms, artwork, and sprite URLs with original assets before any public distribution (or restrict builds to private testing only).
2. **Generate & Back Up Permanent Keystore** at `$HOME/.pokerealm/pokerealm-upload.jks` (`alias = upload`) outside Git.
3. **Register Release SHA-1 & SHA-256** in Firebase Console for `com.aistudio.pokerealm.vnxkpq`.
4. **Build Signed Release APK** (`gradle :app:assembleRelease --console=plain` or `./gradlew :app:assembleRelease --console=plain` locally).
5. **Verify APK Signature & Manifest** using `apksigner verify --verbose --print-certs` and `apkanalyzer`.
6. **Copy to `release/PokéRealm-1.0.0.apk` and Generate `release/SHA256SUMS.txt`**.
7. **Execute the 30-Scenario Physical-Device Checklist (§8)** including **Settings → Credits & Acknowledgements** and the clickable Free API Server link.
8. **Capture Screenshots & Cover Image** and replace placeholder URLs in `README.md`, `INSTALLATION_GUIDE.md`, and `ITCH_IO_DISTRIBUTION.md`.
9. **Publish Manually (After Explicit Owner Approval)** to GitHub Releases (`v1.0.0`) and itch.io.

---

## 18. Final Release Decision

### **`BLOCKED — INTELLECTUAL PROPERTY OR LICENSING REVIEW`**

All 161 automated tests (156 Android unit/Robolectric/Compose UI — 119 baseline + 37 targeted — plus 5 Firestore emulator tests) pass, security protections are verified, the in-game **Credits & Acknowledgements** screen and `CREDITS.md` are complete, and `release/` is cleanly staged with zero unsigned binaries. However, **public** distribution is blocked until:
1. Third-party Pokémon copyright/trademark distribution rights are reviewed and resolved (§15),
2. The permanent release keystore signs and verifies `PokéRealm-1.0.0.apk` with Firebase SHA fingerprints registered (§3–§6, §10), and
3. The 30-scenario physical-device regression checklist is completed (§8).
