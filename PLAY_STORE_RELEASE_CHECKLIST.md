# PokéRealm — Google Play Store Release Checklist (`1.0.0`)

> **Important:** Do **not** upload, submit, or publish to Google Play without explicit developer authorization and verified signed artifacts.

## 1. Store Listing Assets & Copy

- **App Title (≤ 30 chars):** `PokéRealm` *(9 characters — no emojis, ALL CAPS, or promotional buzzwords)*
- **Recommended Category:** Games → Role Playing
- **Short Description (≤ 80 chars, draft for developer review):**
  > Offline-ready monster-catching RPG with tactical battles, cloud sync & live clock.
- **Full Description (draft for developer review):**
  > Explore PokéRealm, an offline-capable Android role-playing adventure featuring turn-based battles, Classic Story Mode region progression, and a dynamic Adventure World synchronized to your device's real-world clock.
  >
  > Features:
  > - Classic Story Mode with ordered region progression, boss battles, and badges
  > - 2.5D pixel-art Adventure World with 11 interconnected locations, floating virtual joystick & contextual HUD controls, dungeons, puzzles, quests, and treasure chests
  > - Enhanced 1v1 turn-based battle system with 18-type effectiveness, physical/special moves, status conditions, healing/drain/recoil effects, abilities, weather, strategic AI, Full Heal & Revive items, Struggle fallback, forced switch prompts, and multi-opponent trainer battles
  > - Starter selection, 6-stat leveling, move learning & replacement, branching/item/friendship evolutions, and Pokémon Transfer to the Professor with duplicate-species XP rewards
  > - Real-world synchronized local clock driving Morning, Day, Evening, and Night encounters and dynamic NPC schedules
  > - Searchable Pokédex with offline-first Room caching and HTTPS catalog enrichment
  > - Play offline as a Guest or sign in with Google for Cloud Firestore save backup and conflict resolution
- **Required Graphic Assets (Developer to supply in Play Console):**
  - [ ] App Icon: `512 × 512 px` PNG (32-bit, alpha allowed — matches in-app adaptive icon)
  - [ ] Feature Graphic: `1024 × 500 px` PNG or JPEG (no alpha)
  - [ ] Phone Screenshots: at least 2 (recommended 4–8), 16:9 or 9:16, minimum 320 px, maximum 3840 px (capture Welcome/Auth, Starter Selection, Classic/Adventure Map, Battle Screen, Party/Evolution, Pokédex)
  - [ ] Optional 7-inch & 10-inch Tablet Screenshots if targeting tablets in store listing

---

## 2. Policy, Legal & Compliance

- **Privacy Policy URL (REQUIRED — developer must provide real hosted URL):**
  - [ ] `https://<YOUR_REAL_PRIVACY_POLICY_URL>` *(do not use a placeholder)*
- **Intellectual Property / Branding Review:**
  - [ ] Confirm all names, artwork, and third-party API references comply with Google Play Intellectual Property & Impersonation policies before public submission.
- **Data Safety Declaration (derived from actual app code & SDKs — verify against Firebase SDK disclosures):**
  - **Guest Mode (Offline):** No personal account data is sent to Firebase; game progress stays in local Room/DataStore storage.
  - **Google Sign-In / Cloud Sync (Optional):**
    - *Personal Info:* Name (`displayName`), Email address (`email`), Profile photo URL (`photoUrl`), Firebase User ID (`uid`) — collected via Google Sign-In / Firebase Auth and stored in owner-only Cloud Firestore `users/{uid}` document.
    - *App Activity / Game Data:* Trainer profile, owned team, inventory, Pokédex progress, and Adventure World progress stored under `users/{uid}/gameData/*` for app functionality (cloud backup & sync).
    - *Encryption in Transit:* HTTPS / TLS enforced for PokeAPI and Firebase SDK traffic.
    - *Account & Data Deletion:* In-app permanent account deletion is implemented (`DeleteAccountUseCase` + confirmation dialog via Settings/Trainer profile). If required by Play Console, also publish a web deletion request URL linked to your support process.
    - *Data Sharing:* Confirm in Play Console whether any third-party sharing occurs (app includes **no** ad networks or analytics SDKs beyond Firebase Auth/Firestore and Retrofit PokeAPI calls).
- **Ads Declaration:**
  - [ ] Select **No, my app does not contain ads** (no advertising SDKs are included in `app/build.gradle.kts`).
- **Content Rating Questionnaire (IARC):**
  - [ ] Complete in Play Console (fantasy cartoon battles, no gambling, no user-to-user chat).
- **Target Audience & Families Policy:**
  - [ ] Select appropriate age groups in Play Console; verify compliance if targeting children under 13.
- **Declared Android Permissions (`app/src/main/AndroidManifest.xml`):**
  - `INTERNET` (install-time) — PokeAPI catalog sync & optional Firebase cloud sync.
  - `ACCESS_NETWORK_STATE` (install-time) — Online/offline status indicator.
  - `VIBRATE` (install-time) — Optional haptic feedback (toggleable in Settings).
  - `POST_NOTIFICATIONS` (runtime on Android 13+) — Optional achievement notifications (toggleable in Settings).
  - *No broad storage, location, camera, microphone, or contacts permissions requested.*
- **App Access Instructions for Play Reviewers:**
  - Provide reviewer note explaining that all core gameplay can be reviewed immediately without credentials by tapping **Play as Guest (Offline)** on the welcome screen; optionally provide a dedicated test Google account if reviewers test cloud sync.

---

## 3. Release Track & Rollout Configuration

- [ ] Configure production upload keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, alias `upload`)
- [ ] Verify release SHA-1 and SHA-256 certificates are registered in Firebase Console (required for Google Sign-In in Play-signed builds; also add Play App Signing SHA-1/SHA-256 after uploading first AAB)
- [ ] Build & verify signed `app-release.aab` (`versionName = 1.0.0`, `versionCode = 4`)
- [ ] Upload signed AAB to **Internal Testing** track first
- [ ] Paste release notes from `RELEASE_NOTES_1.0.0.md` and invite private testers
- [ ] Complete the 30-scenario physical-device checklist in `FINAL_RELEASE_REPORT.md`
- [ ] Review Google Play **Pre-launch Report** (crashes, ANRs, accessibility, security)
- [ ] Promote to staged **Production Rollout** (e.g., 10% -> 25% -> 50% -> 100%) only after internal testing passes with zero P0/P1 issues
