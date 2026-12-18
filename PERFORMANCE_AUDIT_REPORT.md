# PokéRealm Runtime Performance Audit & Optimization Report (#19)

**Date:** 2026-12-16  
**Scope:** Runtime performance, memory efficiency, rendering optimization, database/IO throughput, coroutine/Flow efficiency, lifecycle stability, startup behavior, and algorithmic complexity (`#19.1`–`#19.9`).  
**Baseline Compatibility:** Preserves all 18 previously resolved UI/UX audit remediations, Room schema `version = 7` migrations (`MIGRATION_1_2`–`MIGRATION_6_7`), public APIs, Compose `testTag`s, and the `<= 500`-line UI file modularity constraint.

---

## 1. Executive Summary

An evidence-based inspection of the PokéRealm codebase identified measurable runtime bottlenecks across Compose rendering, audio synthesis threading, lifecycle context retention, database query scope, Flow emission deduplication, and 2D spatial lookups. All confirmed `CRITICAL`, `HIGH`, and `MEDIUM` bottlenecks were remediated without adding third-party dependencies or altering gameplay behavior.

- **Main-thread & audio blocking eliminated:** `SoundEngine` no longer blocks coroutine worker threads with `Thread.sleep(...)` or runs synthesizer PCM generation on `Dispatchers.Default`; it now uses `Dispatchers.IO`, cancellable `delay(...)`, `try/finally` `AudioTrack` release, explicit `CancellationException` rethrow, and mute guards.
- **Activity leak & navigation reset bug fixed:** `SystemClockBroadcastObserver` retains `applicationContext` instead of an `Activity` reference, and `MainActivity` + `GameViewModel` key authentication resets on session change/sign-out rather than blindly resetting active battle/gameplay state on Activity recreation.
- **Database & Flow churn sharply reduced:** `GameViewModel.speciesCatalog` queries only baseline starter/seed species plus currently owned species (`observeSpeciesByIds`) instead of deserializing all 1,000+ catalog rows on every sync batch; snapshot restores, quest/boss/puzzle writes, and new-game resets run inside atomic `RoomDatabase.withTransaction` + batch `upsertEntries`; `AdventureViewModel` excludes coordinate/step churn from NPC schedule evaluation and consumes distinct `currentWeatherFlow` updates cleanly.
- **60fps overworld & battle animations isolated from Compose composition:** Frame-driven animations in `AdventureTileGridCanvas`, `WorldExploreComponents`, `BattleScreen`, `BattleArenaStage`, `ClassicRpgStatusPlate`, `PvpArenaView`, and `PvpArenaStageView` now defer `State<Float>` reads into `Canvas`, `Modifier.offset { ... }`, and `Modifier.graphicsLayer { ... }` blocks, avoiding 60Hz tree recompositions.
- **O(1) spatial indices:** `AdventureLocation` maintains packed-`Long` coordinate hash maps (`LazyThreadSafetyMode.PUBLICATION`) for NPCs, treasures, portals, signs, puzzle triggers, targets, and `extraTargetCoords`, replacing repeated per-tile linear scans during rendering and interaction checks.

All headless verification gates pass after final edits: `compile_applet`, `lint_applet`, and **23 test suites / 192 unit & Robolectric tests** (0 failures, 0 skipped). Physical-device FPS/memory/startup benchmarks remain pending execution on hardware with ADB/Profiler attached.

---

## 2. Findings Table

| ID | Area | Severity | File(s) & Component | Bottleneck / Root Cause | Impact | Status |
|---|---|---|---|---|---|---|
| **P-01** | `#19.4` Memory | **CRITICAL** | `nativefeatures/SystemClockBroadcastObserver.kt`, `MainActivity.kt` | Constructor retained `private val context: Context` alongside `appContext`, pinning an `Activity` instance when constructed with Activity context. | Potential `Activity` + view-tree memory leak across configuration changes. | **Fixed** |
| **P-02** | `#19.2` / `#19.6` Main Thread & Coroutines | **CRITICAL** | `nativefeatures/AndroidServices.kt` (`SoundEngine`) | Chiptune synthesis ran on `Dispatchers.Default` and used blocking `Thread.sleep(...)` without `try/finally` `AudioTrack` cleanup or `CancellationException` rethrow. | CPU thread starvation, delayed cancellation on pause/mute, potential native `AudioTrack` leak. | **Fixed** |
| **P-03** | `#19.7` Lifecycle & Navigation | **HIGH** | `MainActivity.kt`, `ui/viewmodel/GameViewModel.kt` | `LaunchedEffect(sessionKey)` unconditionally called `resetNavigationToSplash()`, wiping active tab/battle state on Activity recreation or rotation. | Loss of in-progress battle/screen state on config change. | **Fixed** |
| **P-04** | `#19.5` Database & Flow | **HIGH** | `data/local/Daos.kt`, `data/repository/GameRepository.kt`, `ui/viewmodel/GameViewModel.kt` | `GameViewModel.speciesCatalog` observed `SELECT * FROM pokemon_species` (all synced species) on every catalog update; N+1 `upsertEntry` loop on snapshot restore and un-transacted multi-table mutations. | Unnecessary full-table JSON deserialization, SQLite I/O churn, and partial-write risk. | **Fixed** |
| **P-05** | `#19.1` / `#19.3` Recomposition & Canvas | **HIGH** | `ui/screens/AdventureTileGridCanvas.kt`, `ui/screens/WorldExploreComponents.kt` | Continuous 60fps `Animatable` / `infiniteTransition` floats (`animPlayerX`, `animPlayerY`, `pulseAlpha`, `idleBobPx`, `windSway`, `animCycle`) were read during composition. | Full overworld canvas container recomposition at 60Hz. | **Fixed** |
| **P-06** | `#19.1` / `#19.3` Recomposition & Rendering | **HIGH** | `ui/screens/BattleScreen.kt`, `ui/screens/BattleArenaStage.kt`, `ui/screens/ClassicRpgStatusPlate.kt` | Continuous `enemyIdleBob`, `playerIdleBob`, `cursorBlink`, lunge/shake/faint/EXP `State<Float>` values were unpacked by value in `BattleScreen` composition. | Entire battle screen, status plates, and `PokemonArtwork` recomposed at 60Hz while idle. | **Fixed** |
| **P-07** | `#19.6` / `#19.2` Coroutines & Lifecycle | **HIGH** | `ui/viewmodel/AdventureViewModel.kt` | `npcAvailabilityById` re-evaluated schedules on every `playerX`/`playerY`/`stepsInAdventure` emission; `environmentalModifiers`/`encounterPreviewNames` re-queried DB on every step; `weatherTimerJob` kept ticking during pause. | Wasted per-step CPU/SQLite work and background timer wakeups while paused. | **Fixed** |
| **P-08** | `#19.9` / `#19.3` Collections & Canvas | **HIGH** | `domain/model/AdventureModels.kt`, `world/AdventureWorldEngine.kt`, `ui/components/PixelArtOverworldRenderer.kt`, `PixelArtOverworldPrimitives.kt` | Per-tile linear scans (`firstOrNull`) and `(x to y)` `Pair` allocations for NPCs, treasures, portals, and puzzles inside the 2D tile render loop; repeated `Color` allocations in weather particles. | Frame-time jitter and GC pressure during tile rendering and movement. | **Fixed** |
| **P-09** | `#19.4` Image Memory | **MEDIUM** | `ui/components/PokemonComponents.kt` (`PokemonArtwork`) | Coil `ImageRequest` lacked explicit `.size(targetSizePx)` decode bounds and `remember(...)` request memoization. | Oversized bitmap decoding in sprite grids/lists and redundant `ImageRequest` builds. | **Fixed** |
| **P-10** | `#19.5` Transactions | **MEDIUM** | `data/repository/AdventureRepositoriesImpl.kt` | Multi-step quest, puzzle, boss, and progress restore mutations ran sequentially without a wrapping Room transaction. | Extra disk fsyncs and non-atomic intermediate emissions. | **Fixed** |
| **P-11** | `#19.1` / `#19.9` Lists & Recomposition | **MEDIUM** | `ui/screens/PartyScreen.kt`, `ui/screens/PokedexScreen.kt`, `ui/screens/PvpArenaView.kt`, `PvpArenaStageView.kt` | Linear `speciesCatalog.firstOrNull` inside `LazyColumn` items, un-memoized `PartyScreen`/`PokedexScreen` summaries, and shake `Animatable` value reads in `PvpArenaView`. | O(N×M) item lookups and unnecessary recompositions during filtering/hit-shake. | **Fixed** |
| **P-12** | `#19.8` Startup | **LOW** | `PokeRealmApp.kt`, `GameViewModel.kt`, `AdventureViewModel.kt` | Core dependencies run via `by lazy` on `PokeRealmApp`; catalog sync defers to WorkManager. Cold-start profiling telemetry requires physical device tracing. | Healthy lazy init observed statically; hardware timing unverified in headless container. | **Verified / Pending HW** |

---

## 3. Detailed Optimization Breakdown

### #19.1 Jetpack Compose Recomposition
- **`AdventureTileGridCanvas.kt` & `WorldExploreComponents.kt`:** Removed value reads (`by ...` / `.value`) of `animPlayerX`, `animPlayerY`, `animZoom`, `pulseAlpha`, `idleBobPx`, `windSway`, and `animCycle` from composable scope; passed `State<Float>` directly so reads happen strictly inside `Canvas { ... }` and `pointerInput` tap calculation.
- **`BattleScreen.kt`, `BattleArenaStage.kt`, `ClassicRpgStatusPlate.kt`:** Replaced `enemyIdleBob`, `playerIdleBob`, `cursorBlink`, `enemyFaintDrop/Alpha`, `playerFaintDrop/Alpha`, `animatedExp`, and hit/lunge/shake `Animatable` value unpacks with `State<Float>` parameters consumed inside `Modifier.offset { ... }`, `Modifier.graphicsLayer { ... }`, and `Canvas { ... }` EXP progress bar drawing. Replaced conditional `if (hitFlash > 0.05f)` mount/unmount with a permanent flash overlay modulated by `graphicsLayer { alpha = ... }`.
- **`PvpArenaView.kt` & `PvpArenaStageView.kt`:** Passed `myShakeX.asState()` / `oppShakeX.asState()` into `PvpBattleStage` and `PvpCombatantSprite`, reading `.value` inside `Modifier.offset { ... }`.
- **`PartyScreen.kt` & `PokedexScreen.kt`:** Added `remember(speciesCatalog)`, `remember(allOwned)`, `remember(inventory)`, and `remember(entries)` memoization for derived party/PC lists, best potion selection, item counts, and Pokédex seen/caught totals.

### #19.2 Game Loop & Main Thread
- **`SoundEngine` (`AndroidServices.kt`):** Moved audio generation scope to `Dispatchers.IO`, converted `playTone` to `suspend` using cancellable `delay(...)` instead of `Thread.sleep(...)`, guarded `AudioTrack` lifecycle in `try/finally` with `CancellationException` propagation, and skipped synthesis/BGM loops when `volume <= 0.005f`.
- **`AdventureViewModel.kt`:** Cancelled `weatherTimerJob` in `onAppPause()` and restarted it in `onAppResume()` alongside `clockManager.pause()/resume()`.

### #19.3 Rendering & Canvas Performance
- **`PixelArtOverworldRenderer.kt`:** Filtered `findPuzzleAffectingTile` calls to puzzle-relevant tile types (`SWITCH`, `LOCKED_DOOR`, `SECRET_WALL`, `MOVABLE_BOULDER`) instead of invoking puzzle lookup on grass/path/water tiles; hoisted `DawnTint`, `DuskTint`, `NightTint`, `InactiveNpcHaloFill`, and `InactiveNpcHaloStroke` `Color` constants.
- **`PixelArtOverworldPrimitives.kt`:** Hoisted static particle/bracket `Color` constants (`StormDropColor`, `RainDropColor`, `AshParticleColor`, `SnowParticleColor`, etc.) out of draw loops.

### #19.4 Memory Management
- **`SystemClockBroadcastObserver.kt` & `MainActivity.kt`:** Removed `private val` on the constructor `Context` parameter and passed `applicationContext` from `MainActivity`, ensuring no `Activity` reference is retained by the broadcast observer.
- **`PokemonComponents.kt` (`PokemonArtwork`):** Computed `targetSizePx` from `LocalDensity` and memoized `ImageRequest.Builder(context).data(imageUrl).size(targetSizePx).crossfade(false)` via `remember(context, imageUrl, targetSizePx)` to cap decoded bitmap dimensions.

### #19.5 Database & Data Layer
- See Section 4 below for exact DAO, query, and transaction changes.

### #19.6 Coroutines & Flow
- **`AdventureViewModel.kt`:**
  - Added `.distinctUntilChanged()` to `currentLocation`, `timeOfDay`, `environmentalModifiers`, `npcAvailabilityById`, and `currentWeatherFlow`.
  - Introduced `npcRelevantProgress` comparator ignoring `playerX`, `playerY`, `stepsInAdventure`, and `lastUpdatedAt` so player footsteps do not recompute all NPC schedules.
  - Switched `environmentalModifiers` and `encounterPreviewNames` to react to distinct `(currentLocation, currentWeatherFlow, timeOfDay)` emissions via `collectLatest` rather than raw `progress` emissions.
- **`GameViewModel.kt`:** Added `.distinctUntilChanged()` on `speciesCatalog`, `starterOptions`, `hasSavedGame`, and `regionProgressStates`.

### #19.7 Navigation & Lifecycle
- **`MainActivity.kt` & `GameViewModel.kt`:** Replaced unconditional `LaunchedEffect(sessionKey) { gameViewModel.resetNavigationToSplash() }` with `gameViewModel.onAuthSessionKeyChanged(sessionKey)` and `clearAuthSessionKey()` on `AuthSessionState.Unauthenticated`. Activity recreation with the same authenticated/guest session key preserves the player's tab/battle state, while account switches or sign-out/sign-in cleanly return to `AppStage.SPLASH`.

### #19.8 Application Startup
- Verified `PokeRealmApp` defers heavy Firebase, Sync, and Adventure use-case instantiation via `by lazy`, Room seeding runs asynchronously on `Dispatchers.IO`, and remote catalog hydration uses `WorkManager` (`CatalogSyncScheduler`).

### #19.9 Collections & Algorithmic Efficiency
- **`AdventureModels.kt` & `AdventureWorldEngine.kt`:** Added packed-`Long` coordinate maps (`LazyThreadSafetyMode.PUBLICATION`) and O(1) lookup helpers (`findNpcAt`, `findTreasureAt`, `findPortalAt`, `findSignAt`, `findPuzzleByTrigger`, `findPuzzleByTarget`, `findPuzzleAffectingTile`) inside `AdventureLocation` body (preserving `data class` equality/hashCode).
- **`AdventureViewModel.kt` & `PartyScreen.kt`:** Indexed `questsById = allQuests.associateBy { it.id }` and `speciesById = remember(speciesCatalog) { speciesCatalog.associateBy { it.id } }`.

---

## 4. Database / Index / Cache / Query Improvements

1. **Scoped Species Observation (`Daos.kt`, `GameRepository.kt`, `GameViewModel.kt`):**
   - Added `SpeciesDao.observeSpeciesByIds(ids: List<Int>): Flow<List<PokemonSpeciesEntity>>`.
   - Added `GameRepository.observeRelevantSpecies(ownedSpeciesIds: Flow<Set<Int>>)`, combining static baseline starter/seed IDs with distinct owned species IDs (`<= 900` SQLite bind limit guard, falling back safely to full catalog above 900 owned species). Prevents deserializing 1,000+ `PokemonSpeciesEntity` rows on every background catalog batch write when only starter/owned species are needed by `GameViewModel`.
2. **Batch Pokédex Upserts (`Daos.kt`, `GameRepository.kt`):**
   - Added `@Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertEntries(entries: List<PokedexEntryEntity>)` to `PokedexDao` and replaced N+1 `snapshot.pokedexEntries.forEach { ... }` inside `GameRepository.restoreFromSnapshot`.
3. **Atomic Multi-Table Room Transactions (`GameRepository.kt`, `AdventureRepositoriesImpl.kt`):**
   - Wrapped `GameRepository.restoreFromSnapshot`, `GameRepository.clearUserProgress`, `GameRepository.executeNewGameSeedLocked`, and `AdventureProgressRepositoryImpl`'s `markPuzzleSolved`, `completeQuest`, `markBossDefeated`, and `restoreProgress` in `db.withTransaction { ... }`.
4. **Schema Compatibility:** Kept `PokeRealmDatabase` at `version = 7` with zero breaking schema edits; all existing migration tests (`MIGRATION_1_2` through `MIGRATION_6_7`) continue to pass untouched.

---

## 5. Tests Added & Execution Results

Added **`app/src/test/java/com/example/PerformanceAndLifecycleAuditTest.kt`** (7 automated unit & Robolectric tests):
1. `SystemClockBroadcastObserver holds applicationContext instead of Activity reference` — verifies `appContext` does not retain `Activity` and `register()`/`unregister()` deduplication holds.
2. `GameClockManager deduplicates start calls and transitions cleanly on pause resume stop` — verifies single coroutine guard and lifecycle transitions.
3. `AdventureLocation spatial indices match linear scan across all locations and preserve equality` — exhaustively compares O(1) NPC, treasure, portal, sign, and puzzle coordinate lookups (including `extraTargetCoords`) against reference linear scans across every tile of every location in `AdventureCatalog.locations`, plus `equals`/`hashCode` invariance.
4. `GameViewModel onAuthSessionKeyChanged preserves gameplay on recreation and resets on switch or signout` — verifies session-key retention vs. account switch/sign-out reset and pause/resume safety.
5. `GameRepository observeRelevantSpecies scopes rows and restoreFromSnapshot writes batch atomically` — verifies scoped species observation and atomic snapshot restore/clear including batch `pokedexEntries`.
6. `AdventureViewModel steps do not reset NPC schedule or weather and pause-resume controls clock` — verifies step movements leave `npcAvailabilityById` referentially unchanged and `onAppPause()`/`onAppResume()` toggles clock pause state.
7. `SoundEngine handles mute pause resume and battle mode safely without throwing` — verifies non-blocking muted/lifecycle behavior.

**Full Test Execution (`./gradlew :app:testDebugUnitTest --rerun-tasks --console=plain`):**
- **23 suites, 192 tests total: 192 passed, 0 failures, 0 errors, 0 skipped.**

---

## 6. Remaining Hardware Benchmarks Pending Physical Device Testing

Because this audit ran inside a headless Linux container without ADB, emulator rendering, or Android Studio Profiler access, the following runtime measurements remain **pending physical hardware verification** and are **not claimed**:
- Actual frame-time distribution (p50/p95/p99 FPS and JankStats jank percentage) during overworld panning/walking and Pokémon battle animations on low- and mid-tier Android GPUs.
- Android Studio Memory Profiler heap snapshots, native Bitmap pool footprint (`PokemonArtwork` Coil cache hit rate), and GC pause frequency over extended sessions.
- Macrobenchmark cold/warm/hot startup latency (`TimeToInitialDisplay` / `TimeToFullDisplay`) on release-minified APK builds.
- Battery Historian / Perfetto thermal and audio-thread wakeup profiling during prolonged BGM playback and background/foreground transitions.

---

## 7. Verification Summary

| Check | Command / Tool | Outcome |
|---|---|---|
| Applet Compilation | `compile_applet` | **PASSED** (`Build succeeded - the applet is compiled`) |
| Android Lint | `lint_applet` | **PASSED** (`BUILD SUCCESSFUL` — `:app:lint`) |
| Unit & Robolectric Tests | `./gradlew :app:testDebugUnitTest --rerun-tasks --console=plain` | **PASSED** (23 suites, 192 tests, 0 failures, 0 errors, 0 skipped) |
| UI File Size Modularity (`<= 500` lines) | `wc -l` across `app/src/main/java/com/example/ui/screens/` & `ui/components/` | **PASSED** (largest UI file: 499 lines) |
