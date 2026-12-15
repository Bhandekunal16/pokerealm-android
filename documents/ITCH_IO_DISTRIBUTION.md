# PokéRealm 1.0.0 — itch.io Distribution Listing Draft

This document provides ready-to-paste metadata, copy, asset specifications, and upload settings for publishing **PokéRealm 1.0.0** as a free Android download on [itch.io](https://itch.io/).

> **Do NOT upload unsigned APKs or debug builds.** Only upload the production-signed `PokeRealm-1.0.0.apk` after signing verification, physical-device testing, and intellectual property review are complete.

---

## Basic Project Settings

| Field | Value |
| :--- | :--- |
| **Title** | PokéRealm |
| **Project URL** | `https://<creator>.itch.io/pokerealm` *(customize to match your itch.io handle)* |
| **Short Description / Tagline** | Native Android 2.5D creature-catching RPG with Classic Story, Open Adventure, and real-world clock. |
| **Classification** | Games |
| **Kind of Project** | Downloadable |
| **Release Status** | Released (`v1.0.0`, build `4`) |
| **Pricing** | **$0 or Free** *(recommended: disable donations/payments while third-party IP review is pending)* |
| **Platform** | **Android** |
| **Genre** | Role Playing |
| **Tags** | `android`, `rpg`, `turn-based`, `adventure`, `2d`, `offline`, `singleplayer`, `exploration` |
| **Minimum Android Version** | Android 7.0 (Nougat, API 24) |
| **Target Android Version** | Android 16 (API 36) |

---

## Upload File Configuration

- **Primary File:** `PokeRealm-1.0.0.apk` (check **Android** platform box)
- **Optional Checksum File:** `SHA256SUMS.txt` (do *not* mark as executable)
- **Exclude from Upload:**
  - `app-debug.apk`
  - Any unsigned APK or `intermediary-bundle.aab`
  - `.jks` / `.keystore` files, `.env`, or signing passwords

---

## Required Visual Assets (Prepare Before Publishing)

| Asset | Dimensions | Format | Notes |
| :--- | :--- | :--- | :--- |
| **Cover Image** *(required)* | `630 × 500 px` (or `315 × 250 px` min) | PNG / JPG | Clean, readable title, no excessive text clutter |
| **Banner / Header** *(optional)* | `960 × 200 px` to `1200 × 300 px` | PNG / JPG | Wide banner matching app theme palette |
| **Screenshots** *(recommended: 4–6)* | Native phone portrait (`1080 × 2400 px` or similar) | PNG / JPG | Suggested shots: Starter Selection, Open Adventure 2.5D Overworld (with Day/Night weather), Turn-Based Battle, Party/Evolution popup, Pokédex Grid, World Map Atlas / Quests |
| **Gameplay GIF** *(optional)* | `≤ 3 MB`, `16:9` or portrait | GIF | Overworld walk + chest opening or battle animation |

---

## Page Description (Copy & Paste)

```markdown
**PokéRealm** is a native Android adventure RPG built with Kotlin and Jetpack Compose, featuring dual exploration modes, a full turn-based battle engine, persistent offline-first saves, optional Google Cloud Sync, and a live world synchronized to your device's real-world clock.

### Key Features
- **Dual Exploration Modes:**
  - **Open Adventure Mode:** Explore 11 interconnected 2.5D pixel-art locations across 10 biomes—including organic forest paths, multi-stage dungeons, ancient ruins, abandoned labs, hidden villages, and legendary shrines—using floating virtual joystick & contextual overlay HUD controls, 4 environmental puzzle types, quests, and 4-tier 3D treasure chests.
  - **Classic Story Mode:** Progress through 4 region-gated biomes (*Verdant Meadow*, *Sapphire Coast*, *Mystic Ruins*, and *Ember Ridge*), defeat ordered bosses, and earn regional badges.
- **Real-World Clock & Dynamic Weather:** The overworld clock matches your device's local date, time, and timezone (`Morning`, `Day`, `Evening`, `Night`), affecting wild encounters and dynamic NPC schedules (with quest-ready soft-lock protection). Independent weather shifts bring atmospheric effects and battle interactions.
- **Enhanced 1v1 Turn-Based Battle System:** Classic RPG battle screen with animated sprites, angled status plates, and damage popups. Includes 18×18 type effectiveness, physical/special split, accuracy & PP management with Struggle fallback, speed/priority turn order, critical hits, status conditions, healing/drain/recoil/stat-stage effects, functional abilities, difficulty-based AI, Full Heal & Revive battle items, forced switch prompts, multi-creature trainer rosters, and capture mechanics.
- **Progression, Evolution & Pokémon Transfer:** Starter selection (with reset protection), 6-stat leveling, level-based move learning with 4-move replacement prompts, level/item/friendship/branching evolutions, a Poké Mart store, and a Pokémon Transfer system that grants duplicate-species XP rewards across your Party and PC Storage.
- **Offline-First Pokédex & Saves:** Cache-first Room database with Paging 3 catalog browsing, search, and type filtering. Play immediately in **Guest Mode** offline, or link a **Google Account** for version-checked Cloud Firestore save sync across devices.
- **Native Android Polish:** Synthesized chiptune BGM/SFX, tactile haptics, light/dark themes, edge-to-edge UI, and adaptive phone/tablet layouts.

### Android Requirements
- **OS:** Android 7.0 (API 24) or newer
- **Storage:** ~150 MB free space recommended
- **Network:** Optional for Guest Mode play; required for initial Pokédex enrichment and optional Google Cloud Sync

### How to Install on Android
1. Download **`PokeRealm-1.0.0.apk`** from the files section below.
2. *(Optional)* Verify the download against **`SHA256SUMS.txt`**.
3. Open the downloaded `.apk` file in your browser or Files app.
4. If prompted, enable **Allow from this source** for your browser/file manager in Android Settings, then tap **Install**.
5. Disable **Allow from this source** again after installation.

*(Because this APK is distributed outside Google Play, Google Play Protect may display a confirmation dialog for unrecognized apps.)*

### Version Info
- **Version:** `1.0.0` (Build `4`)
- **Package ID:** `com.aistudio.pokerealm.vnxkpq`

### Known Limitations
- Battles are currently single-player only (wild Pokémon, Zone Bosses, and Dungeon Bosses); online/local PvP between two players is not included in 1.0.0.
- Manual time-skipping is intentionally not included; time-based spawns and NPC availability follow your device's local clock (quest-ready NPCs remain accessible).
- First-time full Pokédex sprite and metadata enrichment requires an active internet connection (cached locally afterward).
- Uninstalling removes local Guest saves unless synced to a linked Google account.

### Acknowledgements & Credits
- **Free API Server:** Special thanks to the developer of Free API Server (https://free-api-server.vercel.app/) for providing the intermediary API service that supports PokéRealm. Free API Server does not own PokéAPI or Pokémon IP.
- **PokéAPI:** PokéRealm uses Pokémon data made available through PokéAPI (https://pokeapi.co/), upstream of Free API Server, and loads cached sprite/artwork references from the community `PokeAPI/sprites` repository. PokéAPI's server code is BSD 3-Clause; PokéAPI does not own Pokémon characters, artwork, or trademarks.
- **Pokémon Universe & Characters:** We acknowledge The Pokémon Company and the creators and rights holders of the Pokémon franchise. PokéRealm is an independent, unofficial fan-made project. All Pokémon names, characters, designs, and trademarks belong to their respective owners. PokéRealm is **not** affiliated with, endorsed by, sponsored by, or officially connected to The Pokémon Company, Nintendo, Game Freak, or Creatures Inc.
- See `CREDITS.md` (and in-game **Settings → Credits & Acknowledgements**) for open-source library licenses and full asset attributions.

### Support & Feedback
Found a bug or have feedback? Leave a comment below or open an issue on GitHub:
https://github.com/<owner>/<repo>/issues
```

---

## Pre-Publish Checklist for itch.io
- [ ] Release APK signed with persistent `upload` keystore and verified via `apksigner verify`
- [ ] `SHA256SUMS.txt` generated from the final signed `PokéRealm-1.0.0.apk`
- [ ] 30-scenario physical-device regression checklist completed on the signed APK
- [ ] Release keystore SHA-1 / SHA-256 registered in Firebase Console (for Google Sign-In)
- [ ] Intellectual property / trademark review resolved (see `CREDITS.md` & `FREE_DISTRIBUTION_RELEASE_REPORT.md` §15)
- [ ] Cover image (`630 × 500 px`) and 4–6 real screenshots captured and uploaded
- [ ] Placeholder URLs (`<owner>/<repo>`, `<creator>`) replaced with live links
- [ ] Explicit owner approval obtained before switching visibility from **Draft** to **Public**
