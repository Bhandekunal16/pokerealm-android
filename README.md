# PokéRealm — Native Android Pokémon Adventure RPG

**Version:** `1.0.0` (`versionCode = 4`) · **Package:** `com.aistudio.pokerealm.vnxkpq` · **Platform:** Android 7.0+ (API 24–36)

**PokéRealm** is a native Kotlin + Jetpack Compose Android Pokémon adventure RPG built with Clean Architecture / MVVM, offline-first Room persistence (`v7` with non-destructive migrations `1 → 7` and Paging 3), HTTPS-only PokeAPI catalog enrichment, optional Firebase Authentication (Google Sign-In via Jetpack Credential Manager + offline Guest Mode), Cloud Firestore save synchronization, a real-world synchronized clock, and a 2.5D animated overworld supporting both **Open Adventure** and **Classic Story** exploration modes.

---

## Download (Free Distribution)

> **Status:** Prepared for `1.0.0` (`versionCode = 4`). Release APK signing and publication are pending maintainer configuration (see `FREE_DISTRIBUTION_RELEASE_REPORT.md`).

- **GitHub Releases:** `https://github.com/<owner>/<repo>/releases/tag/v1.0.0` *(placeholder — replace once published)*
- **itch.io:** `https://<creator>.itch.io/pokerealm` *(placeholder — replace once published)*
- **Release Notes:** [`RELEASE_NOTES_1.0.0.md`](RELEASE_NOTES_1.0.0.md)
- **Installation Guide:** [`INSTALLATION_GUIDE.md`](INSTALLATION_GUIDE.md)

---

## Screenshots

*(Add 4–6 screenshots captured from a physical Android device running the signed `1.0.0` build before public release:)*

| Overworld (Open Adventure) | Turn-Based Battle | Party & Evolution | Pokédex Catalog |
| :---: | :---: | :---: | :---: |
| *Screenshot placeholder* | *Screenshot placeholder* | *Screenshot placeholder* | *Screenshot placeholder* |

---

## Key Features

### 1. Offline-First Saves & Cloud Sync
- **Guest Mode:** Start playing immediately with local SQLite (Room `v7`) persistence—no account required.
- **Google Sign-In (Credential Manager):** Optional sign-in via `GetSignInWithGoogleOption` and Firebase Authentication, with Guest-to-Google account linking from the Trainer tab.
- **Chunked Cloud Firestore Sync:** Syncs trainer profile, badges, coins, coordinates, achievements, Pokédex entries, bag inventory, party/PC Pokémon roster, and Open Adventure world state across devices.
- **Conflict Resolution & Safety:** Monotonic `syncVersion` conflict detection (`Use Cloud Save` vs. `Keep Local`), offline pending-sync tracking with automatic connectivity retry, safe sign-out warnings if backup fails, and permanent in-app account deletion.
- **Atomic Economy & Reward Guards:** Mutex-serialized Room transactions protect store purchases, item consumption, potion healing, quest completion, and treasure collection against duplicate rewards or stale state overwrites.

### 2. Dual-Mode 2.5D Overworld Exploration
- **Open Adventure Mode:**
  - **11 Interconnected Locations** across **10 biomes** (Forest, Cave, Underground Tunnel, Beach, Island, Mountain, Ancient Ruins, Abandoned Lab, Hidden Village, and 2 Legendary Shrines), including multi-stage dungeons.
  - **Real-World Synchronized Clock:** Follows the device's local date, time, and timezone (`Morning`, `Day`, `Evening`, `Night`) via lifecycle refresh and Android time/timezone/date broadcasts.
  - **Dynamic Weather & NPC Schedules:** Independent weather state machine affecting atmosphere, wild encounters, and battles; time-aware NPC availability with quest-ready soft-lock protection.
  - **4 Environmental Puzzle Types:** Rune switch sequences, keycard/vault doors, movable boulders, and secret passages.
  - **3D Treasure Chests:** 4 rarity tiers (*Common*, *Rare*, *Epic*, *Legendary*) with animated lid-opening effects and duplicate-proof reward grants.
- **Classic Story Mode:**
  - **4 Region-Gated Biomes:** *Verdant Meadow*, *Sapphire Coast*, *Mystic Ruins*, and *Ember Ridge* (10×10 grids) with ordered boss defeats, one-time badge awards, and persistent unlock tracking.
- **2.5D Pixel-Art Overworld & Floating HUD Controls:**
  - Cached crisp 16-bit pixel-art terrain and nature prop atlases (`PixelArtTerrainAtlas`, `PixelArtNaturePropsAtlas`, `PixelArtOverworldRenderer`) with organic forest biomes, layered vegetation, dimensional shadows, default **`1.0×` camera zoom**, enterable `HouseInteriorScreen`, and `4 × 3` animated trainer/NPC sprite sheets (with 3 friendly NPC palette variants).
  - **PUBG-Style Floating Game Controls (`FloatingGameControlsHud`):** Translucent bottom-left virtual joystick (4-direction continuous input), bottom-right dynamic contextual action cluster (Heal, Shop, Talk, Open Chest, Enter Portal, Search) + Bag shortcut, and top-right zoom, expand/collapse, and minimap toggle maximizing visible map area.

### 3. 1v1 Turn-Based Battle, Transfer, Progression & Evolution
- **Enhanced 1v1 Battle Engine & Classic RPG UI:**
  - Wild and multi-Pokémon AI trainer battles (Zone Bosses in Classic Story & Dungeon Bosses in Open Adventure).
  - 18×18 elemental type effectiveness matrix (`"It's super effective!"`, `"It's not very effective..."`, `"It had no effect!"`), physical/special split, STAB, configurable critical-hit and variance rules (`BattleRulesConfig`), accuracy and PP tracking with **Struggle** fallback, speed and move-priority turn order, status conditions, healing/drain/recoil/stat-stage move effects, functional abilities, and weather effects.
  - **Strategic Difficulty-Based AI (`BattleAiSelector`):** Configurable `WILD_SIMPLE`, `TRAINER_STRATEGIC`, and `BOSS_TACTICAL` profiles evaluating PP, type effectiveness, STAB, healing, status, and stat moves.
  - **Battle Items & Forced Switching:** In-battle Poké Balls, HP Potions, **Full Heal** (status cure), and **Revive** (fainted ally recovery); sprite-based party switcher with mandatory manual replacement selection when the active Pokémon faints; **RUN** disabled in trainer battles; and classic RPG animations (entrance slide-in, idle bob, attack lunge, hit shake/flash, floating damage popup, fainting drop/fade, animated HP/EXP bars).
- **Pokémon Transfer & Duplicate XP Reward System:**
  - Transfer unwanted Pokémon to the Professor from Party cards, PC Storage rows, or the Pokémon detail dialog with mandatory confirmation.
  - Automatic same-species duplicate detection across **both** Active Party and PC Storage (matching `speciesId`, ignoring nicknames), with recipient selection when multiple duplicates exist.
  - Atomic Room transaction awarding configurable bonus XP (`level × 25`, e.g., Lv.5 → 125 XP, Lv.20 → 500 XP) with full multi-level progression, stat recalculation, move learning, evolution checks, duplicate-claim guards, last-usable-Pokémon safeguards, and offline-safe cloud sync marking.
- **Starter Selection & Progression:** Starter selection with reset confirmation when an existing save is detected, 6-stat level recalculation, level-based move learning, and interactive 4-move replacement prompts.
- **Evolution & Items:** Level, item, friendship, and branching evolutions; Poké Ball / Great Ball / Ultra Ball capture mechanics; 6-slot active party + PC storage box; and a full-screen Poké Mart store.

### 4. Cache-First Pokédex Catalog (`1,000+` Species)
- Room acts as the single source of truth with Paging 3 queries for instant scrolling, search, and type filtering.
- HTTPS-only PokeAPI enrichment with configurable cache TTL (`30` days), single-flight deduplicated move/ability caching, and resilient WorkManager background sync.

### 5. Native Android Polish
- **Synthesized Audio (`SoundEngine`):** Procedural chiptune `AudioTrack` BGM and battle/capture/heal SFX with lifecycle pause/resume.
- **Haptics & Notifications:** Tactile feedback (`HapticEngine`) and optional achievement notifications (`POST_NOTIFICATIONS` requested at runtime on Android 13+).
- **Adaptive Edge-to-Edge UI:** `enableEdgeToEdge()`, `WindowInsets.safeDrawing`, light/dark theme toggle, `NavigationBar` on phones and `NavigationRail` on screens `>= 600.dp`, native share sheet (`Intent.ACTION_SEND`), and `BackHandler` support.

---

## Android Requirements

- **Minimum OS:** Android 7.0 Nougat (API 24)
- **Target OS:** Android 16 (API 36) · **Compile SDK:** `36.1`
- **Free Storage:** ~150 MB recommended
- **Permissions Used:**
  - `INTERNET` & `ACCESS_NETWORK_STATE` (optional catalog sync & Google Cloud Sync)
  - `VIBRATE` (tactile feedback)
  - `POST_NOTIFICATIONS` (optional achievement alerts on Android 13+)

---

## Installation Instructions

See [`INSTALLATION_GUIDE.md`](INSTALLATION_GUIDE.md) for full step-by-step sideloading instructions, SHA-256 checksum verification, Google Play Protect guidance, and troubleshooting.

Quick summary:
1. Download the signed `PokeRealm-1.0.0.apk` and `SHA256SUMS.txt` from GitHub Releases or itch.io.
2. Verify the SHA-256 checksum.
3. Open the APK on your Android 7.0+ device, allow installs from your browser/file manager when prompted, and tap **Install**.
4. Disable **Allow from this source** afterward.

---

## Known Limitations (`1.0.0`)

- **Single-Player Battles Only (`1.0.0`):** Battles are currently single-player against wild Pokémon and AI boss trainers (Zone Bosses in Classic Story and Dungeon Bosses in Open Adventure). Real-time player-vs-player (PvP) multiplayer is not included in `1.0.0`.
- **Real-World Clock:** Manual time-skipping is intentionally omitted; time-specific encounters and NPC schedules follow local device time (quest-ready NPCs remain accessible via soft-lock protection).
- **R8 Minification:** Production keep rules are configured in `app/proguard-rules.pro`, with `isMinifyEnabled = false` retained for `1.0.0` until minified runtime verification is completed on physical hardware.
- **Offline Guest Saves:** `android:allowBackup="false"` is enforced to prevent stale save resurrection across reinstalls. Uninstalling removes local Guest data unless backed up via Google Sign-In.
- **First-Time Catalog Sync:** Full Pokédex metadata and sprites require an internet connection on initial load (cached locally afterward).

---

## Tech Stack

| Layer / Area | Technologies |
| :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose, Material 3, Material Icons Extended |
| **Architecture** | Clean Architecture + MVVM (`StateFlow`, `collectAsStateWithLifecycle`, UseCases, Repositories) |
| **Local Persistence** | Room (schema **v7**, non-destructive migrations `1 → 7`, `room-paging`), Paging 3, DataStore Preferences |
| **Networking & Images** | Retrofit, OkHttp, Moshi, `org.json`, Coil Compose |
| **Background Work** | WorkManager (`CoroutineWorker`) |
| **Cloud & Auth** | Firebase Auth, Cloud Firestore, Jetpack Credential Manager (`GetSignInWithGoogleOption`) |
| **Testing** | JUnit 4, Robolectric, Compose UI Testing, `kotlinx-coroutines-test`, Firebase Emulator Firestore rules tests (`156` Android + `5` Firestore = `161` automated tests) |

See [`ARCHITECTURE.md`](ARCHITECTURE.md) for detailed module diagrams and design notes.

---

## Building from Source

> **Note:** In this environment, run `gradle` directly instead of `./gradlew`.

### Debug APK
```bash
gradle :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Signed Release APK (Requires Release Keystore)
Export credentials locally (never commit keystores or print passwords):
```bash
export KEYSTORE_PATH="/absolute/path/outside/repo/pokerealm-release.jks"
export STORE_PASSWORD="<store-password>"
export KEY_PASSWORD="<key-password>"
gradle :app:assembleRelease --console=plain
```
Key alias must be `upload`. Output: `app/build/outputs/apk/release/app-release.apk`.

### Automated Tests
```bash
# 156 Android unit, Robolectric & Compose UI tests
gradle :app:testDebugUnitTest --console=plain

# 5 Firestore security rules emulator tests
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

---

## Credits & Acknowledgements

Full library licenses, the API data chain, and the asset attribution inventory are available in [`CREDITS.md`](CREDITS.md) and in-game under **Settings → Credits & Acknowledgements**.

- **Free API Server** — [https://free-api-server.vercel.app/](https://free-api-server.vercel.app/): Special thanks to the developer of Free API Server for providing the intermediary HTTPS API service (`GET /pokemon` endpoints for species lists, species details, moves, abilities, and types) that supports PokéRealm. Free API Server does **not** own PokéAPI or Pokémon intellectual property.
- **PokéAPI** — [https://pokeapi.co/](https://pokeapi.co/): PokéRealm uses Pokémon data made available through PokéAPI (upstream of Free API Server) and loads cached sprite/artwork URLs from the community `PokeAPI/sprites` repository. We sincerely appreciate the PokéAPI contributors and maintainers. PokéAPI's server code is licensed under BSD 3-Clause; PokéAPI does **not** own Pokémon characters, artwork, or trademarks.
- **Pokémon Universe & Intellectual Property:** We acknowledge The Pokémon Company and the respective creators and rights holders of the Pokémon franchise. Pokémon names, characters, designs, trademarks, and related intellectual property belong to their respective owners.

> **Independent Fan-Project Disclaimer:** PokéRealm is an independent, unofficial fan-made project and is **not** affiliated with, endorsed by, sponsored by, or officially connected to The Pokémon Company, Nintendo, Game Freak, or Creatures Inc. Acknowledging an API provider or rights holder does not imply endorsement or licensing.

---

## License & Intellectual Property

- Original source code is provided under the terms in [`LICENSE`](LICENSE) (MIT License for original code only).
- Attribution does **not** grant permission to distribute third-party copyrighted assets. See [`CREDITS.md`](CREDITS.md) and [`FREE_DISTRIBUTION_RELEASE_REPORT.md`](FREE_DISTRIBUTION_RELEASE_REPORT.md) before distributing binaries publicly.

---

## Support & Issue Reporting

To report a bug, crash, or installation issue, open an issue at:
`https://github.com/<owner>/<repo>/issues` *(placeholder — replace once published)*

Please include your **Android version**, **device model**, **app version (`1.0.0` / `versionCode 4`)**, and reproduction steps.
