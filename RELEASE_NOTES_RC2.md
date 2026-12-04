# PokéRealm — Release Candidate 2 (1.0.0-rc.2)

## Release Metadata
- **Product:** PokéRealm
- **Application ID:** `com.aistudio.pokerealm.vnxkpq`
- **Version Name:** `1.0.0-rc.2`
- **Version Code:** `3`
- **Min / Target / Compile SDK:** `24` / `36` / `36.1`
- **Release Channel:** Private testing (Final stabilization candidate for v1.0)
- **Build Type:** Release
- **Room Database Version:** `7` (unchanged; non-destructive migrations `1 -> 7`)
- **Signing Status:** **BLOCKED** pending production upload keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, alias `upload`)

---

## Changes Since RC1 (`1.0.0-rc.1` -> `1.0.0-rc.2`)

Strict feature freeze maintained — zero new gameplay features added. Changes address verified P1/P2 stabilization and concurrency defects only:

### Defects Corrected
1. **Negative-amount & concurrency gap in `GameRepository.consumeItem` (P1):**
   - *Before:* `consumeItem(itemId, amount)` lacked `itemEconomyMutex`, Room transaction wrapping, and `amount > 0` validation (allowing `amount <= 0` to increase item quantity and concurrent calls to race).
   - *Fix:* Rejected `amount <= 0` immediately and wrapped read-check-decrement inside `itemEconomyMutex` + `db.withTransaction`.
2. **Stale `StateFlow` HP snapshot on rapid potion taps in `GameViewModel.useItemOnPokemon` (P1):**
   - *Before:* Rapid potion taps could enter the lock before Room's `Flow` re-emitted updated HP, reading a stale `allOwned.value` snapshot and consuming an extra potion or overwriting healed HP.
   - *Fix:* Added atomic `GameRepository.healPokemonWithPotion(itemId, pokemonUid)` reading live Room HP and inventory inside `itemEconomyMutex` + `db.withTransaction`, returning typed `PotionHealResult` (`Healed` / `AlreadyFull` / `Unavailable`).
3. **Missing mutex & reward-before-persist ordering in `CompleteAdventureQuestUseCase` / `CollectTreasureUseCase` (P1):**
   - *Before:* `CompleteAdventureQuestUseCase` had no `Mutex`, and both quest and treasure use cases granted coins/items *before* persisting completion/collection state (creating a duplicate-reward window under concurrency or process interruption).
   - *Fix:* Added `completionMutex` to `CompleteAdventureQuestUseCase` and reordered both use cases to persist completion/collection state *before* granting rewards.
4. **Uncapped coin/item addition & missing transaction in `GameRepository.grantAdventureReward` (P2):**
   - *Before:* Raw `Int` addition without transaction or Firestore schema cap (`100_000_000`).
   - *Fix:* Wrapped inside `itemEconomyMutex` + `db.withTransaction`, ignored negative values, and capped coins at `100_000_000` (matching `firestore.rules`) and item quantity at `Int.MAX_VALUE`.
5. **Version bump:** Updated `versionCode` `2 -> 3` and `versionName` `"1.0.0-rc.1" -> "1.0.0-rc.2"`.

---

## Automated Tests Executed (RC2)
- `gradle :app:testDebugUnitTest --console=plain`: **115 passed, 0 failed, 0 skipped** (includes 4 new RC2 regression tests in `Phase6SecurityAndHardeningTest` covering negative/concurrent `consumeItem`, concurrent `healPokemonWithPotion`, `grantAdventureReward` coin cap, and concurrent `CompleteAdventureQuestUseCase`).
- `firebase emulators:exec --only firestore "node --test firestore.test.js"`: **5 passed, 0 failed, 0 skipped**.

---

## Physical-Device Regression Checklist (Developer Execution)

RC1 physical-device testing was completed by the developer. Because this container has no connected device, emulator, or ADB, all 20 RC2 scenarios below are recorded as **NOT RUN** until executed on hardware with a signed RC2 build:

| # | Scenario | Focus Since RC1 | Status |
|---|----------|-----------------|--------|
| 1 | Fresh installation (`1.0.0-rc.2`, code `3`) | Clean v7 DB creation | NOT RUN |
| 2 | Existing save restoration (upgrade from RC1) | Backward compatibility | NOT RUN |
| 3 | Guest login | Offline entry | NOT RUN |
| 4 | Google Sign-In | Credential Manager + release SHA | NOT RUN |
| 5 | Starter selection | New adventure & reset confirm | NOT RUN |
| 6 | Battle execution | Turn order, accuracy, type chart, status | NOT RUN |
| 7 | Pokémon leveling | EXP gain & 6-stat recalculation | NOT RUN |
| 8 | Move learning | 4-move limit & replacement dialog | NOT RUN |
| 9 | Evolution | Level, item, friendship, branching | NOT RUN |
| 10 | Inventory operations (**RC2 focus**) | Rapid-tap Potion healing, store buy, item consumption | NOT RUN |
| 11 | Classic story progression | Region locks, boss victory, badges | NOT RUN |
| 12 | Adventure exploration | Map transitions, puzzles, dungeons | NOT RUN |
| 13 | NPC interactions | Schedule availability & quest safety | NOT RUN |
| 14 | Quest rewards (**RC2 focus**) | Rapid double-tap claim, single reward payout | NOT RUN |
| 15 | Clock synchronization | Device time, timezone change, DST, resume | NOT RUN |
| 16 | Weather transitions | Independent countdown & battle weather | NOT RUN |
| 17 | Offline gameplay | Treasure/quest rewards while offline | NOT RUN |
| 18 | Firebase synchronization | Upload pending edits & chunked payloads | NOT RUN |
| 19 | Account switching | Save isolation & conflict resolution dialog | NOT RUN |
| 20 | App restart & save restoration | Full persistence verification | NOT RUN |

---

## Known Issues & Post-1.0 Backlog (Deferred to v1.1)
- **R8 Minification Disabled (`isMinifyEnabled = false`):** Safe keep rules exist in `app/proguard-rules.pro`; enabling minification is deferred until a minified release APK can be smoke-tested on a physical device against live Firebase Auth and PokeAPI.
- **Large Source Files (Maintainability):** Modularizing `GameViewModel`, `AdventureExploreView`, `BattleEngine`, `WorldExploreScreen`, `AdventureViewModel`, `GameRepository`, and `PokedexAndTrainerScreens` is deferred to v1.1.
- **Performance Telemetry:** Cold-start latency, GPU frame timings, and long-session memory profiling require physical-device measurement (NOT MEASURED in container).

---

## Signing & Private Tester Installation Instructions

1. Export signing variables (never commit or print credentials):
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
   - APK: `app/build/outputs/apk/release/app-release.apk`
   - AAB: `app/build/outputs/bundle/release/app-release.aab`
3. Verify signature:
   ```bash
   apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
   ```
4. Distribute **only** the signed RC2 APK or upload the signed AAB to Google Play Internal Testing. Do **not** distribute unsigned intermediate bundles.
