# PokéRealm — Release Candidate 1 (1.0.0-rc.1)

## Release Metadata
- **Product:** PokéRealm
- **Application ID:** `com.aistudio.pokerealm.vnxkpq`
- **Version Name:** `1.0.0-rc.1`
- **Version Code:** `2`
- **Min / Target / Compile SDK:** `24` / `36` / `36.1`
- **Release Channel:** Private testing
- **Build Type:** Release
- **Room Database Version:** `7` (non-destructive migrations `1 -> 7`)
- **Status:** Pending production upload keystore signing (`READY AFTER SIGNING CONFIGURATION`)

---

## Release Notes (`1.0.0-rc.1`)

PokéRealm RC1 brings together all completed core gameplay and reliability systems from Phases 1–6:

- **Save Integrity & Cloud Sync:** Local-first Room persistence (`v7`) with atomic migrations, chunked Firestore cloud backups for large Pokédex/team datasets, version-based conflict detection and manual resolution (`Use Cloud Save` / `Keep Local`), offline pending-sync tracking, and safe sign-out protection that preserves local progress if backup fails.
- **Classic Story Mode:** Properly gated region progression requiring boss defeats in order, one-time badge awards, persistent unlock state, and replay-safe reward guards.
- **Pokémon Battle Engine:** Deterministic turn-based engine with full 18×18 type effectiveness, physical/special split, accuracy and PP tracking, speed/priority turn ordering, critical hits, status conditions, functional abilities, multi-Pokémon trainer rosters, and weather interactions.
- **Progression, Moves & Evolution:** Complete starter selection (with reset confirmation when a save already exists), level-up move learning and slot replacement prompts, branching evolution selection, friendship and item-based evolutions, and transactional store purchases with overflow protection.
- **Adventure World & Real-World Clock:** 11 interconnected locations with dungeons, puzzles, quests, treasure chests, and legendary shrines; weather state machine independent of device time; dynamic NPC schedules with quest-ready soft-lock protection; and a real-world synchronized clock matching the player's local date, time, and timezone (`Morning`, `Day`, `Evening`, `Night`) via lifecycle refresh and system broadcasts.
- **Security & Privacy Hardening:** Redacted release Firestore error logs (no email, display name, photo URL, or full UID), HTTPS-only catalog API enforcement, `allowBackup="false"` with explicit XML backup exclusions, and owner-only deny-by-default Firestore security rules.

---

## Release Signing Instructions

Production signing credentials are **not** stored in Git. To build a signed RC1 APK and Android App Bundle (`.aab`):

1. Place your existing upload keystore outside the repository (or at `my-upload-key.jks`, which is excluded by `.gitignore`).
2. Ensure the keystore contains the key alias **`upload`** (configured in `app/build.gradle.kts` `signingConfigs.release`).
3. Export the required environment variables (do **not** commit or print these values):
   ```bash
   export KEYSTORE_PATH="/absolute/path/to/my-upload-key.jks"
   export STORE_PASSWORD="<your-store-password>"
   export KEY_PASSWORD="<your-key-password>"
   ```
4. Build the signed release artifacts:
   ```bash
   gradle :app:assembleRelease --console=plain
   gradle :app:bundleRelease --console=plain
   ```
   Output paths:
   - Signed APK: `app/build/outputs/apk/release/app-release.apk`
   - Signed AAB: `app/build/outputs/bundle/release/app-release.aab`
5. Verify the APK signature before distributing:
   ```bash
   apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
   ```

> **Note:** In AI Studio, you can also generate signed APK/AAB artifacts directly from the platform Settings menu once your upload keystore is configured.

---

## Private Tester Installation Instructions

1. Distribute **only** a verified, signed `app-release.apk` (or upload `app-release.aab` to a Google Play Internal Testing track). Do **not** distribute unsigned artifacts.
2. On the tester's Android device (Android 7.0 / API 24 or newer):
   - **Recommended:** Install via the Google Play Internal Testing opt-in link.
   - **Direct sideload:** Download `app-release.apk`, allow installation from that source when prompted, and install.
3. On first launch, test either **Play as Guest (Offline)** or **Sign in with Google** (requires release SHA-1/SHA-256 registered in Firebase Console).

---

## Known Issues & Limitations

- **R8 Minification Disabled (`isMinifyEnabled = false`):** Production-safe keep rules are prepared in `app/proguard-rules.pro` (Moshi, Retrofit, Room, Kotlin metadata, domain enums, `Log.v`/`Log.d` stripping), but minification remains disabled in RC1 until a minified release APK can be smoke-tested on a physical device with live Firebase Auth, Credential Manager, and PokeAPI deserialization.
- **Hardware Validation Pending:** Real-device testing is required for live Google Sign-In, GPU frame-time profiling, cold-start timing, background/process-death restoration, and the API 24–25 `Calendar` clock fallback.
- **Real-World Clock Gameplay:** Manual time-skipping is intentionally removed; time-exclusive spawns and NPCs follow device local time (quest-ready NPCs remain accessible via soft-lock protection).
- **Large Source Files (Maintainability Backlog):** Several core classes (`GameViewModel`, `AdventureExploreView`, `BattleEngine`, `WorldExploreScreen`, `AdventureViewModel`, `GameRepository`, `PokedexAndTrainerScreens`) exceed 1,000 lines and are deferred for post-1.0 modularization to avoid destabilizing RC1.

---

## RC1 Pre-Distribution Checklist

### Automated Verification (Completed)
- [x] Version bumped to `1.0.0-rc.1` (`versionCode = 2`)
- [x] Keystore & signing property files excluded in `.gitignore`
- [x] Full unit, Robolectric, and Compose UI test suite passes (`111/111`, 0 failures, 0 warnings)
- [x] Firestore security rules emulator tests pass (`5/5`, 0 failures)
- [x] Debug APK builds cleanly (`app-debug.apk`)
- [x] Release compilation, DEX, resource optimization, ART profile, and `lintVitalRelease` pass
- [x] Release manifest verified (`android:allowBackup="false"`, minimal permissions, not debuggable)

### Manual / Environment-Dependent Gates (Pending)
- [ ] Provide real upload keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, alias `upload`)
- [ ] Complete signed `:app:assembleRelease` and `:app:bundleRelease`
- [ ] Register release SHA-1 / SHA-256 in Firebase Console for Google Sign-In
- [ ] Execute physical-device smoke test (20 core user flows listed below):
  1. Fresh install
  2. Welcome screen
  3. Guest authentication
  4. Google Sign-In
  5. Trainer name entry
  6. Starter selection
  7. Main gameplay navigation
  8. Pokémon battle
  9. Battle victory and rewards
  10. Pokémon leveling and evolution
  11. Inventory and item usage
  12. Classic story progression
  13. Adventure world exploration
  14. NPC interactions
  15. Quest completion and rewards
  16. Real-world clock & weather updates (including timezone change)
  17. Offline restart & local save restoration
  18. Firebase cloud synchronization
  19. Sync conflict resolution
  20. Sign-out & account switching
