# PokéRealm — Technical Architecture

This document describes the software architecture, data flows, persistence schemas, synchronization pipelines, 2.5D world rendering, and subsystem boundaries of the **PokéRealm** Android application (`applicationId = com.aistudio.pokerealm.vnxkpq`, `namespace = com.example`).

---

## 1. Architectural Overview

PokéRealm follows **Clean Architecture + MVVM** with unidirectional data flow (UDF) built on Kotlin Coroutines, `StateFlow`, `PagingData`, and Jetpack Compose:

```text
┌──────────────────────────────────────────────────────────────────────────────┐
│                               UI Layer (Compose)                             │
│  MainActivity -> Auth Screens / PokeRealmRoot (Splash, Starter, Playing)     │
│  Sub-Pages (StoreScreen, SettingsScreen, HouseInteriorScreen) & Themed Popups│
│  AdventureExploreView / WorldExploreScreen, Battle, Party/Bag, Pokédex       │
└───────────┬──────────────────────────┬───────────────────────────┬───────────┘
            │ StateFlow / PagingData   │ StateFlow / SharedFlow    │ StateFlow
            ▼                          ▼                           ▼
┌────────────────────────┐ ┌───────────────────────┐ ┌─────────────────────────┐
│     GameViewModel      │ │  AdventureViewModel   │ │      AuthViewModel      │
│ World/Classic, Battle, │ │ Open Adventure maps,  │ │ Session gate, Google    │
│ Party, Bag, Store,     │ │ Quests, Puzzles,      │ │ Sign-In, Guest mode,    │
│ Settings, Pokédex Sync │ │ 3D Chest anim, Events │ │ Cloud Sync / Conflicts  │
└───────┬────────┬───────┘ └───────┬───────┬───────┘ └────────────┬────────────┘
        │        │                 │       │                      │
        │        └────────┬────────┘       ▼                      ▼
        │                 │      ┌───────────────────┐  ┌──────────────────────┐
        │                 │      │ AdventureUseCases │  │   AccountUseCases    │
        │                 │      │ Discover, Explore,│  │ SignIn, Guest, Sync, │
        │                 │      │ Mutex Chest, Quest│  │ Conflict Resolution  │
        │                 │      └─────────┬─────────┘  └──────────┬───────────┘
        ▼                 ▼                ▼                       ▼
┌───────────────┐ ┌──────────────────┐ ┌──────────────────┐ ┌──────────────────┐
│GameRepository │ │PokemonCatalogRepo│ │AdventureReposImpl│ │AuthAndSyncRepo   │
│Saves, Party,  │ │Cache-first Room  │ │Adventure progress│ │Firebase Auth &   │
│Bag, Encounters│ │sync, TTL, Paging │ │& weather/species │ │Firestore sync    │
└───────┬───────┘ └────────┬─────────┘ └────────┬─────────┘ └───────┬──────────┘
        │                  │                    │                   │
        ▼                  ▼                    ▼                   ▼
┌───────────────────────────────────────────────┐  ┌──────────────┐ ┌──────────┐
│         Room (PokeRealmDatabase v7)           │  │Retrofit + API│ │ Firebase │
│ Core: pokemon_species, catalog_sync_meta,     │  │free-api-     │ │ Auth +   │
│  moves_cache, abilities_cache, owned_pokemon, │  │server.vercel │ │ Firestore│
│  inventory_items, trainer_profile, pokedex    │  └──────────────┘ └──────────┘
│ Adventure: adventure_progress, discovered_locs│
│  adventure_puzzles, adventure_treasures,      │
│  adventure_quests, adventure_legendaries      │
│ Migrations: non-destructive MIGRATION_1_2…6_7 │
└───────────────────────────────────────────────┘
```

### Dependency Wiring (`PokeRealmApp`)
Instead of a heavy compile-time DI framework, `PokeRealmApp` (registered as `android:name=".PokeRealmApp"`) serves as the single application-scoped composition root using constructor injection and `lazy` singletons:
- **Core Storage & Network**: `PokeRealmDatabase` (v7, migrations `1 → 7`), `PokemonApiService`, `GamePreferencesRepository`
- **Repositories**: `PokemonCatalogRepository`, `GameRepository` (also implements `PokemonTransferGateway`), `AdventureRepositoryImpl`, `AdventureProgressRepositoryImpl`, `AuthRepositoryImpl`, `GameSyncRepositoryImpl`
- **Firebase DataSources**: `FirebaseAuthDataSource`, `FirestoreDataSource`
- **Domain UseCases**:
  - Account & Sync: `RestoreAuthSessionUseCase`, `SignInWithGoogleUseCase`, `PlayAsGuestUseCase`, `SignOutUseCase`, `DeleteAccountUseCase`, `SyncGameProgressUseCase`, `ResolveSyncConflictUseCase`
  - Adventure: `DiscoverLocationUseCase`, `ExploreLocationUseCase`, `CollectTreasureUseCase`, `ResolvePuzzleUseCase`, `CompleteAdventureQuestUseCase`, `TriggerAdventureEventUseCase`
  - Battle (`BattleUseCases.kt`): `StartBattleUseCase`, `ExecuteBattleTurnUseCase`, `CalculateDamageUseCase`, `SelectBattleMoveUseCase`, `SwitchBattlePokemonUseCase`, `UseBattleItemUseCase`, `CalculateBattleRewardsUseCase`, `EndBattleUseCase`
  - Transfer (`TransferPokemonUseCases.kt`): `CalculateTransferRewardUseCase`, `FindDuplicateSpeciesUseCase`, `AwardPokemonXpUseCase`, `TransferPokemonUseCase`, `validatePokemonTransfer`
- **Platform Services**: `ConnectivityMonitor`, `HapticEngine`, `SoundEngine`, `AchievementNotifier`
- **Image Pipeline**: Implements `Coil` `ImageLoaderFactory` with a 25% heap memory cache and a 100 MB disk cache (`pokemon_artwork_cache`).

---

## 2. Layer Breakdown

### 2.1 Domain Layer (`com.example.domain`)
Pure Kotlin models, repository contracts, and single-responsibility use cases:
- **`model/GameModels.kt`**:
  - Core entities: `PokemonSpecies`, `PokemonAbilityInfo`, `PokemonMove`, `OwnedPokemon`, `InventoryItem`, `TrainerProfile`, `Achievement`, `WorldZone`, `TileType` (including `HOUSE`), `BattleState`.
  - Catalog cache & Pokédex models: `CatalogCachePolicy` (configurable `DEFAULT_CACHE_TTL_MS = 30 days`, `DEFAULT_PERIODIC_SYNC_DAYS = 7`, batch sizes), `CatalogSyncState` (with `isCacheValid`), `PokedexCatalogRow`, `PokedexFilterState`, `PokedexDiscoveryFilter` (`ALL`, `DISCOVERED`, `CAPTURED`, `CATALOG_ONLY`), `PokedexSortOrder` (`ID_ASC`, `ID_DESC`, `NAME_ASC`, `NAME_DESC`).
  - Starter curation: `StarterCatalogConfig` restricts starter selection to curated starter species (`1` Bulbasaur, `4` Charmander, `7` Squirtle, `25` Pikachu, `133` Eevee) even when the full catalog holds 1,000+ Pokémon.
  - Elemental combat rules: `TypeChart` (18×18 type multiplier lookup) and `MoveJsonCodec`.
- **`model/AdventureModels.kt`**:
  - World graph & tile definitions: `AdventureLocation`, `AdventureMap`, `AdventureEnvironmentType` (10 environments), `AdventureTileType` (`HOUSE`, `CHEST`, `SWITCH`, `LOCKED_DOOR`, `SECRET_WALL`, `MOVABLE_BOULDER`, `DUNGEON_ENTRANCE`, `CHECKPOINT`, `EXIT_PORTAL`, `LEGENDARY_ALTAR`, etc.), `WeatherState`, `TimeOfDay`.
  - Progression & reward models: `ExplorationProgress`, `AdventureProgressJsonCodec`, `AdventureNpc`, `AdventureQuest`, `AdventurePuzzle` (`PuzzleType`), `Treasure`, `ChestRarity` (`COMMON`, `RARE`, `EPIC`, `LEGENDARY`), `TreasureRewardType` (`ITEM`, `COINS`, `KEY`), `LocationPortal`, `LocationSign`, `DungeonCheckpoint`, `AdventureEvent`, `UnlockRequirement`.
- **`model/PlayablePokemonMapper.kt`**:
  - Bridges partial catalog entries (which may only have `id`, `name`, and `primaryType` before detail enrichment) to balanced battle and party stats with type-appropriate fallback moves.
- **`model/AuthSyncModels.kt`**:
  - `AuthSessionState` (`Restoring`, `Unauthenticated`, `Guest`, `Authenticated`), `UserAccount`, `CloudSaveBundle`, `CloudSyncStatus`, `SyncConflictInfo`.
- **`usecase/AdventureUseCases.kt` & `usecase/AccountUseCases.kt`**:
  - `CollectTreasureUseCase`: Serialized with a coroutine `Mutex`, verifies chest hasn't been collected and puzzle seals are satisfied, grants coins/items/keys via `GameRepository.grantAdventureReward`, unlocks achievements, and returns `TreasureCollectionResult` with resolved item metadata (`itemName`, `itemCategory`, `itemQuantity`, `coinsGranted`, `keyName`).
  - `ExploreLocationUseCase`, `DiscoverLocationUseCase`, `ResolvePuzzleUseCase`, `CompleteAdventureQuestUseCase`, `TriggerAdventureEventUseCase`, plus account/cloud-sync use cases.

- **`domain/battle/` (1v1 Turn-Based Battle Engine)**:
  - `BattleEngine`: Immutable turn-resolution engine supporting wild & multi-Pokémon trainer rosters (`TrainerBattleManager`), speed/priority ordering (`TurnOrderResolver`), accuracy/PP & Struggle fallback (`AccuracyCalculator`), status conditions (`StatusEffectEngine`), functional abilities (`AbilityEffectEngine`), forced manual faint replacement (`completeForcedSwitch`), and battle item turns (`executePotionTurn`, `executeStatusCureTurn`, `executeReviveTurn`).
  - `DamageCalculator`: Level, power, physical/special split, 18×18 `TypeEffectivenessCalculator`, STAB, burn drop, abilities, and configurable `BattleRulesConfig` (crit rate, crit multiplier, variance).
  - `BattleAiSelector` & `MoveSecondaryEffectsResolver`: Difficulty-based AI (`WILD_SIMPLE`, `TRAINER_STRATEGIC`, `BOSS_TACTICAL`) plus secondary move effects (healing, drain, recoil, attack-stage modifiers).
- **`usecase/TransferPokemonUseCases.kt`**:
  - Duplicate-species detection across Active Party and PC Storage (`speciesId` matching, ignoring nicknames), configurable `TransferRewardConfig` (`level * 25` XP default), safety validation (blocks active battle, last Pokémon, last usable party member, self/mismatched recipient), and atomic `GameRepository.transferPokemonAtomically` execution via `db.withTransaction` + `progressionMutex` + `OwnedPokemonDao.deleteByUid(uid): Int`.

### 2.2 Data Layer (`com.example.data`)

#### Local Persistence (`data/local`)
`PokeRealmDatabase` (Room `2.7.0`, **schema version `7`**, non-destructive migrations `MIGRATION_1_2` … `MIGRATION_6_7`) defines **14 `@Entity` tables**:
- **Core Tables (v1–v2)**:
  1. `pokemon_species`: Full Pokédex catalog + nullable detail fields (`primaryType`, `secondaryType`, `baseHp`..`baseSpeed`, `height`, `weight`, `spriteUrl`, `artworkUrl`, `baseExp`, `catchRate`, `evolvesToId`, `evolvesToName`, `evolveLevel`, `abilitiesJson`, `movesJson`, `isCatalogSynced`, `isDetailSynced`, `catalogOrder`). Indexed on `name`, `primaryType`, `secondaryType`.
  2. `catalog_sync_meta`: Singleton row (`id = 1`) tracking `totalApiCount`, `syncedListCount`, `typesSynced`, `typesSyncedCount`, `detailedCount`, `lastFullSyncAt`, and `lastError`.
  3. `moves_cache` & `abilities_cache`: Normalized local caches for API move stats and ability descriptions.
  4. `owned_pokemon`: Player's captured Pokémon (`isInParty`, `partySlot`, `exp`, `level`, `currentHp`, `movesJson`, `caughtBiome`).
  5. `inventory_items`: Bag consumables, Poké Balls, and evolution items.
  6. `trainer_profile`: Singleton row (`id = 1`) storing trainer name, coins, badges, steps, wins, zone ID, `(playerX, playerY)`, and achievements.
  7. `pokedex_entries`: Tracks player discovery (`seen`, `caught`, `firstSeenAt`, `caughtAt`) independently from catalog synchronization.
- **Adventure Tables (v3)**:
  8. `adventure_progress`: Singleton current location, coordinates, weather, active dungeon checkpoint, steps, and event counters.
  9. `discovered_locations`: Per-location `discovered`, `unlocked`, `bossDefeated`, and timestamp flags.
  10. `adventure_puzzles`: Solved puzzle IDs.
  11. `adventure_treasures`: Opened treasure chest IDs (`treasureId`, `locationId`, `grantedKeyId`, `collectedAt`).
  12. `adventure_quests`: Active/completed quest state.
  13. `adventure_legendaries`: Caught legendary species tracking.

**Database Migrations**:
- `MIGRATION_1_2`: Non-destructively upgrades v1 `pokemon_species` to the nullable v2 schema, adds stat/sync columns & indexes, and creates `catalog_sync_meta`.
- `MIGRATION_2_3`: Creates the 6 Adventure Mode tables without disturbing existing trainer saves or cached species.
- `MIGRATION_3_4` … `MIGRATION_6_7`: Non-destructively add battle status/ability/evolution metadata, classic boss clear tracking, real-world clock fields, and pending move-learn queues while preserving all existing player saves.

**Paging 3 & RawQuery Filtering (`SpeciesDao`)**:
`observePagedCatalog(filter: PokedexFilterState)` builds a parameterized `SimpleSQLiteQuery` joining `pokemon_species` with `pokedex_entries` (`PokedexCatalogEntity`) so Room executes search (`name LIKE` or `#id`), type filtering (`primaryType = ? OR secondaryType = ?`), discovery filtering (`ALL`/`DISCOVERED`/`CAPTURED`/`CATALOG_ONLY`), and sorting off the main thread via `PagingSource<Int, PokedexCatalogEntity>`.

#### Remote API & Parsing (`data/remote`)
- **`PokemonApiService`**: Retrofit interface targeting `BuildConfig.POKEMON_API_BASE_URL` (`https://free-api-server.vercel.app/`):
  - `GET pokemon?type=pokemon&limit={limit}&offset={offset}` — paginated catalog listing
  - `GET pokemon?type=pokemon&value={idOrName}` — full species detail
  - `GET pokemon?type=move&value={slug}` — move power/accuracy/PP/description
  - `GET pokemon?type=ability&value={slug}` — ability description
  - `GET pokemon?type=type&value={typeName}` — type membership list (with pagination/all members)
- **`PokemonApiParser`**:
  - Parses both wrapped (`{"data": {...}}`) and direct JSON payloads (`parsePokemonPage`, `parseTypeMembers`, `parsePokemonDetail`), preserving missing fields as `null`/empty rather than fabricating stats.

#### Persistent Cache-First Catalog Synchronization (`data/repository/PokemonCatalogRepository.kt` & `data/worker/CatalogSyncWorker.kt`)
- **Cache-First Reads**: Room is always the primary UI source of truth. Opening the app or Pokédex renders cached SQLite rows immediately without waiting on network requests.
- **Validity & Freshness (`isCatalogCacheValid`)**: Evaluates `catalog_sync_meta` (`syncedListCount > 0`, `typesSynced == true`, valid `lastFullSyncAt`, no incomplete partial error, age within configurable `CatalogCachePolicy.cacheValidityMs = 30 days`). Skips redundant catalog downloads on subsequent launches and allows manual refresh (`forceRefresh = true`) at any time.
- **Synchronization Pipeline (`Mutex`-protected)**:
  1. **Paginated Collection**: Loops `offset = 0, 200, 400, ...` (`PAGE_LIMIT = 200`), deduplicates by ID, and merges via `mergeCatalogEntriesPreserveDetails()` so existing enriched details are never overwritten with nulls. Marks metadata complete only when pagination and all 18 elemental type classifications succeed.
  2. **Single-Flight Detail, Move & Ability Caching**: Concurrent requests for the same species ID, move slug, or ability slug share a `CompletableDeferred` per key inside dedicated mutexes (`detailInFlightMap`, `moveInFlightMap`, `abilityInFlightMap`), avoiding duplicate API calls while reusing `pokemon_species`, `moves_cache`, and `abilities_cache` across battles and detail views.
  3. **Background Work (`CatalogSyncWorker`, `CatalogSyncScheduler`)**: Schedules network-constrained WorkManager one-time and periodic tasks (default 7-day cadence, exponential backoff) that exit early if `isCatalogCacheValid()` is true.

#### Authentication & Cloud Sync (`data/firebase` & `data/repository/AuthAndSyncRepositoryImpl.kt`)
- **Authentication**: Uses `CredentialManager` (`GetSignInWithGoogleOption`) -> Firebase Auth, plus offline Guest mode persisted via `GamePreferencesRepository`.
- **Firestore Schema (`firebase-blueprint.json` & `firestore.rules`)**:
  - `/users/{userId}`, `/users/{userId}/gameData/progress`, `/users/{userId}/gameData/inventory`, `/users/{userId}/gameData/team`.
- **Zero-Trust Rules (`firestore.rules`)**: Owner-scoped (`request.auth.uid == userId`), denies `list`, validates exact keys & types, bounds integers/strings, and enforces monotonic `syncVersion >= existing().syncVersion`.

### 2.3 World & Gameplay Engine (`com.example.world`)
- **`WorldCollisionEngine` & `AdventureWorldEngine`**: Validate passability across 10×10 Classic and Adventure grids, blocking obstacles, buildings (`HOUSE`, `MART`, `SHRINE`), NPCs, bosses, `CHEST` tiles, and unsolved puzzle barriers (`LOCKED_DOOR`, `SECRET_WALL`, `MOVABLE_BOULDER`) while updating passability live upon puzzle completion.
- **`WorldInteractionManager` & `AdventureWorldEngine.findNearbyInteraction`**: Detect interactive targets facing or adjacent to the player (`HOUSE`, `CHEST` with `"Open Chest"` / `"Sealed Chest"` states and auto-suppression once opened, `NPC`, `SHRINE`, `MART`, `SIGN`, switches/doors/boulders, `LEGENDARY_ALTAR`, portals).
- **`PlayerCharacterState` & `TrainerSpriteSheet`**: Procedurally generates `4 × 3` ARGB trainer sprite sheets for smooth directional walk animations.

### 2.4 Custom 2.5D Canvas Renderers & UI Layer (`com.example.ui`, `com.example.feature`)
- **Canvas World Renderers & Floating HUD (`ui/components`)**:
  - `PixelArtTerrainAtlas.kt`, `PixelArtNaturePropsAtlas.kt`, `PixelArtOverworldRenderer.kt`: Cached crisp 16-bit pixel-art terrain tiles, organic forest biomes, dimensional nature props with pixel shadows, and square-tile-preserving camera (`default zoom = 1.0×`).
  - `FloatingGameControlsHud.kt`: PUBG-style overlay HUD (`VirtualJoystickPad`, `ContextualActionCluster`, `FloatingMiniMapCard`, `FloatingCompassToggleButton`, `FloatingQuestCircleButton`) maximizing the visible overworld viewport in Open Adventure mode.
  - `NatureTileRenderer.kt`, `BuildingTileRenderer.kt`, `ChestTileRenderer.kt`: 2.5D buildings (with enterable `HouseInteriorScreen`), layered foliage, and 3D oblique treasure chests with rear-hinge lid rotation (`openProgress: 0f..1f`), light beams, sparkles, and rarity styling.
- **Unified RPG Dialog System (`ui/components`)**:
  - `PokeRealmPopupDialog.kt`: Shared gradient-header, emblem-badge Material 3 dialog shell with light/dark surface contrast adaptation, decorative canvas rings, and `48.dp+` single-line footer actions.
  - `PokemonInfoDialog.kt`, `PokemonTransferDialogs.kt`, & `HealingSanctuaryDialog.kt`: Pokémon detail quick-view (with Transfer trigger), transfer confirmation / duplicate recipient picker / animated XP reward summary dialogs, and sanctuary party healing.
- **ViewModels & Screens (`ui/viewmodel`, `ui/screens`)**:
  - `GameViewModel`: Manages `AppStage`, `GameTab`, `ActiveSubPage` (`SETTINGS`, `STORE`, `HOUSE_INTERIOR`), `ActiveModal`, `PokemonTransferUiState`, mutex-guarded 1v1 battles (with `claimedBattleRewardIds` duplicate-reward protection and `onAppPause` animation safety), Pokédex Paging 3 stream, party/PC box, and inventory rewards.
  - `AdventureViewModel`: Manages Open Adventure state, quests, puzzles, `OpeningChestState` animation sequencing (780ms hinge opening + light beam/particles locking out movement/re-interaction until complete), and battle completion hooks.
  - **UI Screens**: `SplashAndStarterScreens`, `WorldExploreScreen`, `AdventureExploreView`, `AdventureMapAndQuests`, `AdventureModals`, `HouseInteriorScreen`, `BattleScreen` (classic RPG angled status plates, animated sprites, floating damage popups, Struggle fallback, forced replacement switcher, disabled RUN in trainer battles), `PartyAndBagScreens`, `PokedexAndTrainerScreens`, `StoreScreen`, `SettingsScreen`, `GameModals`.
  - **MainActivity Host**: Uses `enableEdgeToEdge()`, `BoxWithConstraints` (`NavigationBar` `< 600.dp` / `NavigationRail` `>= 600.dp`), sub-page routing, and hierarchical `BackHandler`.

### 2.5 Native Platform Services (`com.example.nativefeatures`)
- `ConnectivityMonitor`: Reactive `NetworkCallback` `StateFlow<Boolean>`.
- `SoundEngine`: Background coroutine synthesizer writing PCM samples to `AudioTrack` for chiptune BGM and SFX.
- `HapticEngine`: `Vibrator` / `VibratorManager` feedback for movement, hits, captures, and chest interactions.
- `AchievementNotifier`: Notification channel and achievement toast/banner alerts.
- `ShareHelper`: `Intent.ACTION_SEND` sharing for Trainer Cards and Pokédex entries.

---

## 3. Key Data Flows

1. **App Launch & Cache-First Catalog Sync**:
   `PokeRealmApp.onCreate` initializes `PokeRealmDatabase` (v7) & `PokemonCatalogRepository` -> `GameViewModel` triggers `CatalogSyncScheduler.scheduleInitialAndPeriodicSync` -> If catalog is missing, incomplete, or expired (`> 30 days`), `syncFullCatalog()` paginates `/pokemon` (`limit=200`) and all 18 `/pokemon?type=type` endpoints -> Room `SpeciesDao` merges via `mergeCatalogEntriesPreserveDetails()` -> `PokedexScreen` reads directly from Room via `Paging 3`.
2. **2.5D Overworld Exploration, House Interiors & Chest Interaction**:
   `AdventureExploreView` / `WorldExploreScreen` renders Pass-1 terrain, shadows, and chest/tree bases, then Pass-2 Y-sorted buildings, foliage, 3D chests, NPCs, and the sprite-sheet player. Approaching a `HOUSE` routes to `HouseInteriorScreen`; approaching a `CHEST` highlights the interaction chevron, plays `OpeningChestState` hinge rotation + beam/sparkles, executes `Mutex`-guarded `CollectTreasureUseCase` once, updates Room inventory/wallet/treasures, and presents the rarity-themed `TreasureOpened` reward dialog.
3. **Sign-In & Cloud Save Reconciliation**:
   `WelcomeAuthScreen` invokes `CredentialManager` -> `FirebaseAuthDataSource` signs in -> `GameSyncRepositoryImpl.reconcileAfterSignIn` compares local Room snapshot vs. Firestore `/users/{uid}/gameData/*` -> Either restores cloud save, uploads local save, or raises `SyncConflictInfo` to `SyncConflictDialog`.
