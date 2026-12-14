# PokéRealm — AI Development Rules & Engineering Standards

> **Scope:** Persistent, project-wide mandatory instructions governing all future code generation, feature development, bug fixes, UI/UX modifications, and refactoring in **PokéRealm**.
>
> **Core Philosophy:** Build interfaces that are intuitive for players and systems that are efficient for Android devices, while keeping the codebase clean, reusable, maintainable, scalable, and secure.

---

## 0. Project Identity & Verified Technology Stack

All rules in this document are tailored to PokéRealm's actual production stack. **Do not introduce incompatible patterns** (e.g., XML layouts, React/Web idioms, Ktor alongside Retrofit without cause, Hilt when constructor injection suffices, anonymous Firebase auth, or parameterless Firestore instances).

| Category | Verified Configuration |
| :--- | :--- |
| **App Name / ID** | `PokéRealm` · `applicationId = "com.aistudio.pokerealm.vnxkpq"` · `namespace = "com.example"` |
| **Release Version** | `versionName = "1.0.0"` · `versionCode = 4` (do not alter unless explicitly requested) |
| **Platform / SDK** | Android · `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`, Java 11 |
| **Build System** | Gradle Kotlin DSL (`.gradle.kts`) · AGP `9.1.1` · Kotlin `2.4.21` · KSP `2.3.5` · Version Catalog (`gradle/libs.versions.toml`) |
| **UI Framework** | Jetpack Compose (BoM `2024.09.00`) · Material Design 3 · `enableEdgeToEdge()` |
| **State & Concurrency** | MVVM (`ViewModel` + `StateFlow` / `collectAsStateWithLifecycle`) · Kotlin Coroutines & Flow `1.10.2` |
| **Local Persistence** | Room `2.7.0` (`v7` schema) + Paging 3 (`3.3.6`) · Jetpack DataStore Preferences `1.1.7` |
| **Cloud Backend** | Firebase BoM `35.1.0` (**no `.ktx` subpackages**) · Named Cloud Firestore database (`R.string.firestore_database_id`) |
| **Authentication** | Firebase Auth + Jetpack Credential Manager `1.5.0` (`GetSignInWithGoogleOption`, `googleid 1.1.1`) |
| **Networking & Media** | Retrofit `2.12.0` + OkHttp `4.10.0` + Moshi `1.15.2` (KSP codegen) · Coil Compose `2.7.0` |
| **Background Work** | WorkManager `2.10.0` |
| **Secrets Management** | Secrets Gradle Plugin `2.0.1` via `.env` / `.env.example` → `BuildConfig` (**never** `local.properties`) |
| **Testing** | JUnit 4 (`4.13.2`) · Robolectric `4.16.1` (`isIncludeAndroidResources = true`) · `kotlinx-coroutines-test` · Firestore Rules tests (`node --test firestore.test.js` on emulator port `8085`) |

### Immutable Project Guardrails
- **Never** modify `namespace`, `applicationId`, `debug.keystore`, `debug.keystore.base64`, or `signingConfigs` (`release` / `debugConfig`) in `app/build.gradle.kts`.
- **Never** create, edit, or rely on `local.properties`.
- **Never** delete or rename `build.gradle.kts`, `settings.gradle.kts`, or `AndroidManifest.xml`.
- **Never** remove `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` from `metadata.json`.
- Keep `metadata.json` (`name`) synced with `app/src/main/res/values/strings.xml` (`app_name`).
- Keep unused dependencies in `app/build.gradle.kts` commented out to minimize APK size and build times.

---

## 1. UI/UX Design Principles

Every screen, modal, HUD overlay, and interactive control in PokéRealm must satisfy these established UX laws and Android Material 3 requirements.

### Mandatory UX Laws

1. **Hick's Law (Minimize Choice Overload)**
   - Minimize unnecessary choices per screen and action panel.
   - Organize primary actions logically (e.g., 4-action battle command pad: `FIGHT`, `POKÉMON`, `BAG`, `RUN`; contextual overworld action cluster instead of permanent button walls).
   - Prioritize the single most important action visually using M3 color emphasis (`Button` for primary, `OutlinedButton` / `TextButton` for secondary).

2. **Fitts's Law (Effortless Reach & Targeting)**
   - Enforce a **minimum touch target of `48.dp × 48.dp`** on every interactive element (`Modifier.defaultMinSize(48.dp, 48.dp)` or `Modifier.minimumInteractiveComponentSize()`).
   - Place high-frequency gameplay controls in thumb-friendly lower zones (e.g., bottom-left `VirtualJoystickPad`, bottom-right `ContextualActionCluster`, bottom battle command deck).
   - Provide adequate spacing (`8.dp` grid) between destructive (`Forfeit`, `Transfer`, `Delete Account`) and positive actions to prevent accidental taps.

3. **Jakob's Law (Familiar, Predictable Conventions)**
   - Follow established Android Material 3 and classic Pokémon RPG interaction conventions.
   - Keep HUD controls consistent across **Open Adventure** and **Classic Story** modes (shared floating joystick, contextual action cluster, and compact top-right utility buttons).
   - Always support the Android system Back gesture/button via `BackHandler` on sub-screens, modals, interiors, and overlays (including `PvpBattleScreen`).

4. **Miller's Law (Chunked Information)**
   - Group related stats, moves, inventory items, and metadata into concise, scannable cards or sections.
   - Avoid walls of text in dialogue boxes, HUD pills, and cards.
   - Use progressive disclosure (e.g., compact list rows → detail modal via `PokemonInfoDialog`, collapsible top HUD in immersive mode).

5. **Gestalt Law of Proximity (Visual Grouping)**
   - Keep related elements visually close (e.g., Pokémon name + level + status badge + HP bar inside a single status plate; move name + `TypeBadge` + power + PP inside one move tile).
   - Use deliberate, consistent spacing (`4.dp` tight, `8.dp` related, `12.dp–16.dp` card internal padding, `16.dp–24.dp` section separation) to communicate hierarchy without noisy divider lines.

6. **Aesthetic-Usability Effect (Polished Yet Functional)**
   - Deliver a rich, cohesive, game-worthy aesthetic (dark atmospheric backdrops, angled RPG battle plates, crisp 2.5D pixel-art tile rendering, canonical type colors).
   - Never sacrifice legibility, contrast, frame rate, or hit-target size for decorative flair.

### Additional Mandatory UI/UX Requirements

- **Centralized Design System:** Always pull colors, typography, and shapes from `ui/theme/` (`Color.kt`, `Theme.kt`, `Type.kt`, `MaterialTheme.colorScheme`, `pokemonTypeColor`). Avoid ad-hoc hardcoded hex values when a theme token exists.
- **Reuse Existing UI Components:** Before creating a new widget, check `app/src/main/java/com/example/ui/components/`:
  - `PokemonComponents.kt` (`PokemonArtwork`, `HpProgressBar`, `TypeBadge`)
  - `FloatingGameControlsHud.kt` (`VirtualJoystickPad`, `ContextualActionCluster`, `FloatingSecondaryCircleButton`, `FloatingHudColors`)
  - `PokeRealmPopupDialog.kt`, `PokemonInfoDialog.kt`, `PokemonTransferDialogs.kt`, `HealingSanctuaryDialog.kt`
  - `PixelArtOverworldRenderer.kt`, `PixelArtTerrainAtlas.kt`, `PixelArtNaturePropsAtlas.kt`, `BuildingTileRenderer.kt`, `NatureTileRenderer.kt`, `ChestTileRenderer.kt`
- **Edge-to-Edge & Adaptive Layouts:**
  - Respect `WindowInsets.safeDrawing` (or `Scaffold` content insets) on all screens and full-screen overlays.
  - Design mobile-first, adaptive-always: constrain wide content with `Modifier.widthIn(max = 600.dp)`–`640.dp`, use `NavigationBar` on compact screens and `NavigationRail` on expanded screens.
  - Never hardcode pixel dimensions or query raw screen width/height from `LocalConfiguration.current`; use `BoxWithConstraints` and `DrawScope.size` inside `Canvas`.
- **Complete UI States:** Every async or data-driven view must cleanly handle **Loading**, **Empty**, **Error** (with dismiss/retry), and **Success** states.
- **Accessibility & Testability:**
  - Every meaningful `Image` / `IconButton` must have a non-null `contentDescription` (use `null` only for purely decorative icons).
  - Every primary interactive element must have a unique `snake_case` `Modifier.testTag("...")`.
  - User-facing static strings intended for localization belong in `res/values/strings.xml` with descriptive IDs; drawable assets use `ic_` / descriptive `snake_case` names.
  - Respect system font scaling (`sp` for text, `dp` for layout) and never lock text into clipping heights.
- **Icons:** Prefer Material Icons (`Icons.Filled` for primary actions, `Icons.Outlined` for secondary/unselected states, `Icons.AutoMirrored` for directional arrows/login/back).
- **Performance-Safe Motion:** Use meaningful, lightweight Compose animations (`Animatable`, `animateFloatAsState`, `AnimatedVisibility`, short `tween` hit shakes) that reinforce game feedback without causing frame drops.
- **No Dead-End Affordances:** Never add buttons, tabs, or menu items that have no working implementation behind them.

---

## 2. Functional Development Principles

Always balance **performance**, **maintainability**, **scalability**, and **reusability**. Never optimize exclusively for micro-speed at the cost of unreadable code, or exclusively for brevity at the cost of jank, leaks, or fragile logic.

### Mandatory Principles

1. **Performance First (Compose & Android Runtime)**
   - Minimize recompositions: wrap expensive derived values in `remember(...)` and `derivedStateOf { ... }`; pass stable parameters and method references where practical.
   - Never run blocking I/O, JSON parsing of large payloads, Room queries, or network calls on `Dispatchers.Main`.
   - Use **Paging 3** (`LazyPagingItems`) for large datasets like the full Pokédex catalog (`pagedPokedex`).
   - Avoid redundant Firestore reads, duplicate snapshot listeners, or repeated API calls when cached Room data is still valid (`CatalogCachePolicy`).
   - Inside `Canvas` (`onDraw`), avoid allocating `Paint`, `Path`, `Brush`, or `Bitmap` objects per frame.

2. **Reusability (DRY & Composition)**
   - Extract shared gameplay rules into `domain/` engines instead of duplicating formulas across screens or modes.
   - Example: **1v1 PvP (`PvpBattleResolver`)** and **single-player (`BattleEngine`)** must both reuse `DamageCalculator`, `TypeEffectivenessCalculator`, `AccuracyCalculator`, `StatusEffectEngine`, `AbilityEffectEngine`, and `TurnOrderResolver`.
   - Prefer composable slot/parameter composition over deep inheritance hierarchies.

3. **Maintainability**
   - Keep functions focused on a single responsibility and source files modular (**target < 500 lines**; split large screens/engines cleanly, e.g., `PvpBattleScreen.kt` + `PvpArenaView.kt`).
   - Use clear, domain-authentic naming (`OwnedPokemon`, `PvpPokemonSlot`, `TrainerBattleMember`, `ExplorationProgress`).
   - Keep `domain/` pure and UI-free (no Compose imports inside `domain/`).

4. **Scalability**
   - Decouple presentation (`ui/`), domain rules (`domain/`), and storage/network (`data/`).
   - Keep reward formulas, rules, and sync policies configurable (e.g., `BattleRulesConfig`, `CatalogCachePolicy`, duplicate transfer XP multiplier `level × 25`).
   - Design Firestore documents to stay well below the 1 MiB document limit (chunk large Pokédex/team payloads into subcollections as established in `firestore.rules`).

5. **Resource Optimization**
   - Cancel active coroutine `Job`s and Firestore snapshot collectors on `ViewModel.onCleared()`, screen dismissal, or user sign-out.
   - Unregister broadcast receivers/observers in `onPause()` / `onDispose {}`.
   - Reuse Coil's built-in memory/disk image caching for Pokémon sprites and artwork.
   - Avoid unnecessary background polling; prefer reactive Room `Flow`s and Firestore `snapshots()`.

6. **Reliability & Data Integrity**
   - Always validate inputs at system boundaries (UI forms, room codes `^[A-Z2-9]{6}$`, JSON codecs, Firestore security rules, Room migrations).
   - **Never swallow `CancellationException`** inside `try { ... } catch (e: Exception)` or Flow `.catch { ... }` — always rethrow it first.
   - Never use empty `catch` blocks; surface actionable, plain-language errors to the UI and log diagnostics via `handleFirestoreError(...)` (redacting PII in release builds).
   - Never perform destructive player actions (Pokémon transfer/release, PvP forfeit, logout, account deletion, adventure reset) without explicit confirmation dialogs.
   - Preserve single-player save integrity during online PvP by battling with **healed snapshot copies** (`PvpPokemonSlot.fromOwnedPokemonHealed`).

---

## 3. Balanced Engineering Approach

Before choosing an implementation, explicitly weigh:

- **Execution speed** & UI frame smoothness (60 fps target on mid-range Android devices)
- **Memory consumption** (bitmap/atlas caching, bounded JSON payloads, listener cleanup)
- **CPU utilization** (minimal recompositions, pure math on hot paths)
- **Network efficiency** (Firestore read/write count, atomic transactions, local Room cache-first reads)
- **Code readability** & onboarding clarity
- **Reusability** & **Maintainability**
- **Scalability** & **Testability** (injectable `BattleRandom`, deterministic resolvers)
- **Development complexity**

> **Avoid premature optimization and over-engineering.** Do not add new abstraction layers, DI frameworks, or third-party libraries unless a concrete requirement or measured bottleneck justifies them.

---

## 4. Architecture & Code Organization

Follow PokéRealm's established **Clean MVVM** package structure under `app/src/main/java/com/example/`:

```text
com.example/
├── MainActivity.kt               # Single-activity Compose host, adaptive nav, overlays
├── PokeRealmApp.kt               # Application initialization
├── data/
│   ├── firebase/                 # FirestoreDataSource, PvpBattleRepository, FirestoreErrorHelper, Auth
│   ├── local/                    # Room database (v7), DAOs, Entities, migrations
│   ├── prefs/                    # Jetpack DataStore user preferences & settings
│   ├── remote/                   # Retrofit / Moshi PokéAPI DTOs & service interfaces
│   ├── repository/               # Offline-first repositories coordinating Room, Retrofit, Firestore
│   └── worker/                   # WorkManager background sync tasks
├── domain/
│   ├── battle/                   # BattleEngine, DamageCalculator, TypeEffectivenessCalculator,
│   │                             # AccuracyCalculator, StatusEffectEngine, AbilityEffectEngine,
│   │                             # TurnOrderResolver, TrainerBattleManager, PvpBattleModels, PvpBattleResolver
│   ├── model/                    # GameModels, AdventureModels, ClassicStoryProgression, UserAccountModels
│   ├── progression/              # XP, leveling, stat growth, evolution, transfer duplicate rewards
│   ├── repository/               # Repository contracts (interfaces where decoupled)
│   ├── usecase/                  # Focused cross-cutting business use cases
│   └── world/                    # Encounter tables, biome rules, NPC schedules, time/weather
├── feature/
│   ├── auth/                     # Google Sign-In UI & AuthViewModel (Credential Manager)
│   └── profile/                  # Account management cards & confirmation dialogs
├── nativefeatures/               # System observers (e.g., clock broadcast observer)
├── ui/
│   ├── components/               # Reusable Compose widgets, dialogs, floating HUD, pixel-art renderers
│   ├── screens/                  # Top-level screens (BattleScreen, PvpBattleScreen, PvpArenaView,
│   │                             # WorldExploreScreen, AdventureExploreView, PartyScreen, BagScreen,
│   │                             # PokedexAndTrainerScreens, HouseInteriorScreen, StoreScreen, etc.)
│   ├── theme/                    # Color.kt, Theme.kt, Type.kt
│   └── viewmodel/                # GameViewModel, AdventureViewModel, PvpBattleViewModel
└── world/                        # Map data & seed catalogs
```

### Architectural Rules
- **Unidirectional Data Flow (UDF):** UI collects immutable `StateFlow` snapshots via `collectAsStateWithLifecycle()` and emits user intents as callbacks/ViewModel methods.
- **No Circular Dependencies:** `ui` → `domain` ← `data` (with `ViewModel` coordinating `domain` + `data`). `domain` must never import `ui` or `data`.
- **Constructor Injection:** Use simple constructor injection with sensible defaults so classes remain trivially unit-testable without adding Hilt.
- **Sealed UI / Domain States:** Prefer `sealed interface` / `sealed class` (`AuthSessionState`, `SyncUiState`, `BattleAction`, `PvpAction`, `MoveValidationResult`) over loosely typed maps or `Any`.

---

## 5. Code Quality, Firebase & Security Standards

### Kotlin & Type Safety
- Use Kotlin exclusively with strong typing; **avoid `Any`, `!!` (non-null assertions), unchecked casts, and magic numbers**.
- Always convert kebab-case Version Catalog keys (`androidx-core-ktx`) to dot-notation (`libs.androidx.core.ktx`) in `app/build.gradle.kts`.
- Use real Android SDKs and real API integrations; **never** substitute static mock data or fake simulated auth/sensors unless explicitly requested by the user.

### Cloud Firestore & Auth Rules (CRITICAL)
1. **Named Database Only:** Always initialize Firestore via:
   ```kotlin
   FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
   ```
   **Never** call parameterless `FirebaseFirestore.getInstance()` or `Firebase.firestore`.
2. **No Anonymous or Email/Password Auth:** Gate all cloud Firestore reads and writes behind **Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`)**. `signInAnonymously()` is unprovisioned and strictly prohibited.
3. **Zero-Trust Security Rules Parity:** Every Firestore document change must stay in **1:1 parity** across:
   - `/firebase-blueprint.json` (entity schema & paths)
   - `/firestore.rules` (strict `hasAll`/`hasOnly` allowlists, type & range bounds, immutable ownership fields, server timestamp checks `<= request.time`, `allow list: if false` on private/room collections, deny-all fallback)
   - `/firestore.test.js` (positive + negative rules unit tests)
   - Kotlin repositories (`FieldValue.serverTimestamp()` on writes; `ServerTimestampBehavior.ESTIMATE` on live snapshot reads)
4. **Non-Existent Document Guard:** When `allow get` inspects `resource.data` (e.g., `/pvpBattles/{roomId}`), guard with `resource == null || ...` if signed-in clients legitimately check whether a document exists before creating or joining.
5. **Atomic Multi-User Mutations:** Use `firestore.runTransaction { ... }` for room joins (`WAITING → ACTIVE`) and authoritative host turn commits to prevent race conditions and double-resolution.
6. **Secrets & Privacy:**
   - Never hardcode API keys, tokens, or credentials in Kotlin, XML, Gradle, or `metadata.json`.
   - Manage keys via AI Studio Secrets / `.env` (`.env.example` placeholder) accessed through `BuildConfig`.
   - Never log raw tokens, email addresses, or private user payloads in release builds (`!BuildConfig.DEBUG`).

### Google Play Policy Compliance
- Never request broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`); use the zero-permission Android Photo Picker (`PickVisualMedia`) if media selection is ever added.
- Declare only least-privilege permissions in `AndroidManifest.xml`; request dangerous permissions at runtime via Compose `ActivityResultContracts.RequestPermission`.
- Dynamic Code Loading (`.dex`, `.jar`, `.so`) is strictly prohibited.
- Keep app title ≤ 30 characters without emojis, ALL CAPS, or promotional buzzwords.

---

## 6. Implementation Workflow

### Before Coding
1. Inspect existing project files (`view_file`, `list_dir`, targeted `grep`) to avoid guessing signatures or duplicating helpers.
2. Identify reusable domain engines (`domain/battle/`, `domain/progression/`) and UI components (`ui/components/`).
3. Verify schema impact on Room (`v7` migrations) or Firestore (`firebase-blueprint.json`, `firestore.rules`).
4. Choose the simplest architecture that balances performance, clarity, and maintainability.

### During Coding
1. Make focused, surgical edits to existing working files; do not refactor unrelated code.
2. Keep changes modular, typed, and consistent with surrounding naming and formatting.
3. Implement all UI states (loading, empty, error, success), `testTag`s, `contentDescription`s, `48.dp` touch targets, and `BackHandler`s.
4. For any Firestore rules edit, update `firebase-blueprint.json` and add matching allow/deny tests in `firestore.test.js`.

### After Coding (Verification Commands)
1. **Compile Android app:** run `compile_applet` (or `./gradlew :app:assembleDebug`).
2. **Run relevant local JVM / Robolectric tests** (never write or run `androidTest/` Espresso tests — no emulator/ADB exists in the cloud build container):
   ```bash
   ./gradlew :app:testDebugUnitTest --tests "com.example.<TestClassName>" --console=plain
   ```
   *(Use `@RunWith(RobolectricTestRunner::class)` + `@Config(sdk = [34])` when tests execute `org.json` or Android framework classes.)*
3. **Run Firestore Security Rules tests** (whenever `firestore.rules` changes, against local emulator port `8085`):
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
   Then deploy verified rules to the Firebase project (`DeployRules`).
4. **Sanity audit** before finishing:
   - Confirm zero matches for `signInAnonymously|signInWithEmailAndPassword|FirebaseFirestore\.getInstance\(\)` in `app/src/main/`.
   - Confirm zero new regressions in existing tests or builds.
   - Avoid running `./gradlew clean` unless explicitly required as a last resort.

---

## 7. Mandatory AI Coding Behavior

- Treat this file as **persistent, non-negotiable project law** for every new feature, bug fix, refactor, and UI update.
- Respect established project conventions and file structure; never invent parallel architectures.
- Never rewrite working, unrelated code unnecessarily.
- Never add new dependencies when existing libraries in `gradle/libs.versions.toml` already solve the problem.
- Never compromise correctness for premature optimization, usability for visual complexity, or maintainability for micro-optimizations.
- Never leave placeholder stubs, mock fallbacks, or dead-end UI controls.
- Keep user-facing responses concise and plain-language while transparently noting important architectural, security, or performance trade-offs when relevant.

---

## 8. Quality Gate Checklist (Definition of Done)

A task is complete only when all applicable criteria pass:

- [ ] **UI/UX:** Follows Hick's, Fitts's (`≥ 48.dp`), Jakob's, Miller's, Gestalt Proximity, and Aesthetic-Usability laws.
- [ ] **Design System:** Reuses `ui/theme/` tokens and `ui/components/` widgets; handles edge-to-edge `WindowInsets` and adaptive widths.
- [ ] **Accessibility & Testing Hooks:** Meaningful `contentDescription`s, `snake_case` `testTag`s, and `BackHandler` on secondary views.
- [ ] **States & Feedback:** Loading, empty, error, and success states are cleanly handled; destructive actions require confirmation.
- [ ] **Performance:** No main-thread I/O, minimal recompositions (`remember` / `derivedStateOf`), no per-frame `Canvas` allocations, proper coroutine/listener cleanup.
- [ ] **Architecture:** Pure `domain/`, clean `data/`, UDF `ViewModel`, no circular dependencies, files modular (`< 500` lines target).
- [ ] **Security & Firebase:** Named Firestore DB (`R.string.firestore_database_id`), Google Sign-In only, `firestore.rules` + `firebase-blueprint.json` + `firestore.test.js` in sync, `CancellationException` rethrown, zero hardcoded secrets.
- [ ] **Verified:** App compiles cleanly, targeted unit/Robolectric tests pass, and Firestore rules tests pass & deploy when modified.
