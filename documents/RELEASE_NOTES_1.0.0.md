# PokéRealm — Version 1.0.0 Release Notes

## Release Metadata
- **Product:** PokéRealm
- **Version:** `1.0.0`
- **Version Code:** `4`
- **Release Date:** 2026-12-07 *(prepared; pending production signing & release publication)*
- **Application ID:** `com.aistudio.pokerealm.vnxkpq`
- **Supported Android Versions:** Android 7.0 (API 24) through Android 16 (API 36)
- **Room Database Version:** `7` (non-destructive migrations `1 -> 7`)
- **Signing Status:** Pending production upload keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, alias `upload`)

---

## Summary of Completed Functionality

- **Offline-First Save Integrity & Cloud Sync:** Local Room database (`v7`) with atomic upgrades, optional Google Sign-In via Android Credential Manager, chunked Cloud Firestore backups for large Pokédex and team saves, version-based conflict detection (`Use Cloud Save` / `Keep Local`), offline pending-sync tracking, safe sign-out protection when backup fails, and in-app permanent account deletion.
- **Classic Story Mode:** Region-gated progression requiring ordered boss defeats, one-time badge awards, persistent unlock tracking, and replay-safe reward guards.
- **Enhanced 1v1 Turn-Based Battle System:** Classic RPG battle interface with angled status plates, entrance/idle/attack/hit/faint animations, floating damage popups, and sprite-based party switching. Supports full 18×18 type effectiveness (with `"It had no effect!"` immunity feedback), physical/special attack split, accuracy and PP management with **Struggle** fallback at 0 PP, speed and move-priority turn order, configurable critical hit rules (`BattleRulesConfig`), status conditions, healing/drain/recoil/stat-stage secondary effects (`MoveSecondaryEffectsResolver`), functional abilities, weather interactions, **Full Heal** and **Revive** battle items, forced manual replacement selection on faint, disabled `RUN` in trainer battles, and difficulty-based AI (`WILD_SIMPLE`, `TRAINER_STRATEGIC`, `BOSS_TACTICAL`).
- **Starter Selection, Progression, Evolution & Pokémon Transfer:** Starter selection with reset confirmation when an existing save is detected, 6-stat level recalculation, level-based move learning and 4-move replacement prompts, level/item/friendship/branching evolutions, Poké Mart inventory management, and a **Pokémon Transfer & Duplicate XP Reward System** (`TransferPokemonUseCases`) with mandatory confirmation dialogs, same-species detection across Active Party and PC Storage (ignoring nicknames), recipient selection when multiple duplicates exist, `level × 25` XP rewards with multi-level progression/move/evolution checks, and last-usable-Pokémon safeguards.
- **2.5D Pixel-Art Adventure World, Floating HUD & Real-World Clock:** 11 interconnected locations rendered with cached 16-bit pixel-art terrain and nature-prop atlases (`PixelArtTerrainAtlas`, `PixelArtNaturePropsAtlas`, `PixelArtOverworldRenderer`), organic forest biomes, dimensional pixel shadows, 3 friendly NPC palette variants, and a default **`1.0×` camera zoom**. Features PUBG-style floating overlay controls (`FloatingGameControlsHud`) with a translucent virtual joystick, dynamic contextual primary/secondary action buttons, Bag shortcut, and zoom/expand/minimap toggles; dungeons, puzzles, quests, treasure chests, and legendary shrines; weather state machine independent of device time; dynamic NPC schedules with quest-ready soft-lock protection; and a real-world synchronized clock following the device's local date, time, and timezone (`Morning`, `Day`, `Evening`, `Night`) via lifecycle refresh and Android time/timezone/date broadcasts.
- **Pokédex & Catalog Sync:** Paging 3 Pokédex grid with search and type filtering backed by Room cache and HTTPS-only PokeAPI metadata enrichment with offline fallback.

---

## Stability & Reliability Highlights

- Atomic, mutex-serialized Room transactions for store purchases (`buyItem`), item consumption (`consumeItem` with positive-amount validation), potion healing (`healPokemonWithPotion` eliminating stale HP overwrites), Pokémon transfer with duplicate XP payout (`TransferPokemonUseCases` via `db.withTransaction` + `progressionMutex` with offline-safe cloud sync marking), and adventure rewards (`grantAdventureReward` capped to Firestore limits).
- Serialized quest completion (`completionMutex`) and treasure collection (`collectionMutex`) that persist completion/collection state *before* granting coins or items, plus battle duplicate-reward prevention (`rewardsClaimed` + `claimedBattleRewardIds`) and lifecycle pause animation safety (`onAppPause`).
- Production log redaction in `FirestoreErrorHelper` (personal account fields never written to release logs).
- Owner-only, deny-by-default Cloud Firestore security rules validated via emulator test suite.
- `android:allowBackup="false"` with explicit XML exclusions preventing stale save resurrection across reinstalls.

---

## Known Limitations

- **R8 Minification (`isMinifyEnabled = false`):** Production-safe keep rules are prepared in `app/proguard-rules.pro`, but minification remains disabled for 1.0.0 until a minified release APK can be verified on a physical device against live Firebase Authentication, Credential Manager, and PokeAPI deserialization.
- **Signing Pending in Build Container:** No signed `app-release.apk` or `app-release.aab` was produced in this headless environment because the production upload keystore is absent.
- **Physical-Device Verification:** RC2/1.0.0 hardware verification (30-scenario checklist in `FINAL_RELEASE_REPORT.md`) must be executed on a physical Android device after signing.
- **Single-Player Battles Only:** Battles are currently single-player against wild Pokémon, Zone Bosses (Classic Story), and Dungeon Bosses (Open Adventure). Online or local PvP battles between two human players are not included in 1.0.0.
- **Real-World Clock Gameplay:** Manual time-skipping is intentionally absent; time-exclusive spawns and NPCs follow local device time (quest-ready NPCs remain reachable via soft-lock protection).

---

## Installation Instructions (After Signing)

1. Export signing environment variables (never commit or print credentials):
   ```bash
   export KEYSTORE_PATH="/absolute/path/to/my-upload-key.jks"
   export STORE_PASSWORD="<your-store-password>"
   export KEY_PASSWORD="<your-key-password>"
   ```
   *(Key alias must be `upload`.)*
2. Build signed release artifacts:
   ```bash
   gradle :app:assembleRelease --console=plain
   gradle :app:bundleRelease --console=plain
   ```
3. Verify signatures:
   ```bash
   apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
   jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab
   ```
4. Install `app-release.apk` on a test device (Android 7.0 / API 24+) for final smoke testing, or copy the verified APK to `release/PokéRealm-1.0.0.apk` with `release/SHA256SUMS.txt` for free distribution. Do **not** distribute unsigned intermediate files.

---

## Acknowledgements & Credits

- **Free API Server:** Special thanks to the developer of Free API Server ([https://free-api-server.vercel.app/](https://free-api-server.vercel.app/)) for providing the intermediary HTTPS API service used by PokéRealm (`GET /pokemon` endpoints for species lists, species details, moves, abilities, and types). Free API Server does not own PokéAPI or Pokémon intellectual property.
- **PokéAPI:** PokéRealm uses Pokémon data made available through PokéAPI ([https://pokeapi.co/](https://pokeapi.co/), upstream of Free API Server) and loads cached sprite/artwork URLs from the community `PokeAPI/sprites` repository. PokéAPI's server code is licensed under BSD 3-Clause; PokéAPI does not own Pokémon characters, artwork, or trademarks.
- **Pokémon Universe & Characters:** We acknowledge The Pokémon Company and the creators and rights holders of the Pokémon franchise. PokéRealm is an independent, unofficial fan-made project and is **not** affiliated with, endorsed by, sponsored by, or officially connected to The Pokémon Company, Nintendo, Game Freak, or Creatures Inc.
- **Full Credits & Asset Inventory:** See `CREDITS.md` (also accessible in-game via **Settings → Credits & Acknowledgements**).
