# PokéRealm — Credits & Acknowledgements

**Application:** PokéRealm (`com.aistudio.pokerealm.vnxkpq`)  
**Version:** `1.0.0` (`versionCode = 4`)

---

## Pokémon Universe & Characters

We would like to express our sincere appreciation to The Pokémon Company and the creators and rights holders of the Pokémon franchise for creating the wonderful Pokémon universe that has inspired generations of players.

PokéRealm is an independent, unofficial fan-made project inspired by the Pokémon universe. The Pokémon names, characters, designs, trademarks and other related intellectual property belong to their respective owners.

We are grateful for the creativity and imagination behind this universe, which inspired us to build this project.

PokéRealm is not affiliated with, endorsed by, sponsored by, or officially connected to The Pokémon Company, Nintendo, Game Freak or Creatures Inc.

> **Important:** This acknowledgement expresses appreciation only. It does **not** claim development assistance, approval, sponsorship, or licensing from The Pokémon Company, Nintendo, Game Freak, or Creatures Inc., and it does **not** grant permission to distribute copyrighted or trademarked assets.

---

## API Services — Free API Server

Special thanks to the Free API Server project for providing API services that helped support the development of PokéRealm.

We appreciate the work behind making accessible API resources available to developers and hobby projects.

- **Website:** https://free-api-server.vercel.app/

Thank you for supporting the developer community and helping make projects like PokéRealm possible.

### Verified API Integration in PokéRealm

PokéRealm accesses Free API Server directly over **HTTPS** via Retrofit (`PokemonApiService.kt`, configured through `BuildConfig.POKEMON_API_BASE_URL` with `https://free-api-server.vercel.app/` as default), wrapped by `PokemonCatalogRepository`, `CatalogSyncWorker`, and `GameRepository` with Room (`v7`) acting as the offline-first cache:

| Method | Endpoint & Query | Data Provided | Dependent Features |
| :--- | :--- | :--- | :--- |
| `getPokemonList` | `GET /pokemon?type=pokemon&limit={limit}&offset={offset}` | Paginated species listing | Full Pokédex catalog sync (`CatalogSyncWorker`, Paging 3 grid) |
| `getPokemonDetail` | `GET /pokemon?type=pokemon&value={speciesId}` | Species stats, types, moves, abilities, sprite/artwork references | Pokédex detail view, `PlayablePokemonMapper` enrichment |
| `getMoveDetail` | `GET /pokemon?type=move&value={slug}` | Move metadata cached in `moves_cache` | Battle move info & move-learning enrichment |
| `getAbilityDetail` | `GET /pokemon?type=ability&value={slug}` | Ability descriptions/metadata cached in `abilities_cache` | Pokémon info dialogs & ability lookups |
| `getTypeDetail` | `GET /pokemon?type=type&value={typeName}` | Elemental type classification lists | Pokédex 18-type filtering |

- **Usage / Attribution Terms:** No separate license or mandatory attribution text from Free API Server is bundled in this repository. Please check https://free-api-server.vercel.app/ for current rate limits or terms of service.
- **IP Clarification:** Free API Server does **not** own Pokémon characters, Pokémon artwork, or Pokémon intellectual property. No sponsorship, partnership, or official endorsement by Free API Server is claimed.

---

## Open-Source Libraries & Frameworks

The following active dependencies and build plugins are confirmed in `app/build.gradle.kts` and `gradle/libs.versions.toml`:

| Library / Framework | Version | Provider | Standard License |
| :--- | :--- | :--- | :--- |
| Kotlin & Compose Compiler Plugin | `2.4.21` | JetBrains | Apache-2.0 |
| Kotlinx Coroutines (`core`, `android`, `test`) | `1.10.2` | JetBrains | Apache-2.0 |
| Android Gradle Plugin (`com.android.application`) | `9.1.1` | Google | Apache-2.0 |
| KSP (`com.google.devtools.ksp`) | `2.3.5` | Google | Apache-2.0 |
| Jetpack Compose BOM (`ui`, `graphics`, `tooling`, `material3`, `material-icons-core`, `material-icons-extended`) | `2024.09.00` | Google / AndroidX | Apache-2.0 |
| AndroidX Core KTX | `1.18.0` | Google / AndroidX | Apache-2.0 |
| AndroidX Activity Compose | `1.10.1` | Google / AndroidX | Apache-2.0 |
| AndroidX Lifecycle (`runtime-ktx`, `runtime-compose`, `viewmodel-compose`) | `2.8.7` | Google / AndroidX | Apache-2.0 |
| AndroidX Navigation Compose | `2.8.9` | Google / AndroidX | Apache-2.0 |
| AndroidX Room (`runtime`, `ktx`, `paging`, `compiler`) | `2.7.0` | Google / AndroidX | Apache-2.0 |
| AndroidX Paging 3 (`runtime`, `compose`) | `3.3.6` | Google / AndroidX | Apache-2.0 |
| AndroidX WorkManager (`work-runtime-ktx`) | `2.10.0` | Google / AndroidX | Apache-2.0 |
| AndroidX DataStore Preferences | `1.1.7` | Google / AndroidX | Apache-2.0 |
| AndroidX Credential Manager (`credentials`, `credentials-play-services-auth`) | `1.5.0` | Google / AndroidX | Apache-2.0 |
| Google Identity (`googleid`) | `1.1.1` | Google | Apache-2.0 |
| Firebase Android BoM (`firebase-auth`, `firebase-firestore`) | `35.1.0` | Google / Firebase | Apache-2.0 |
| Google Services Gradle Plugin | `4.5.0` | Google | Apache-2.0 |
| Secrets Gradle Plugin | `2.0.1` | Google | Apache-2.0 |
| Retrofit (`retrofit`, `converter-moshi`) | `2.12.0` | Square | Apache-2.0 |
| OkHttp (`okhttp`, `logging-interceptor`) | `4.10.0` | Square | Apache-2.0 |
| Moshi (`moshi-kotlin`, `moshi-kotlin-codegen`) | `1.15.2` | Square | Apache-2.0 |
| Coil Compose (`coil-compose`) | `2.7.0` | Coil Contributors | Apache-2.0 |
| Material Symbols / Material Icons | Bundled via Compose | Google | Apache-2.0 |
| JUnit 4 *(test)* | `4.13.2` | JUnit Team | EPL-1.0 |
| Robolectric *(test)* | `4.16.1` | Robolectric Contributors | MIT |
| AndroidX Test (`core` `1.6.1`, `junit` `1.3.0`, `runner` `1.6.2`, `espresso-core` `3.7.0`) *(test)* | See left | Google / AndroidX | Apache-2.0 |

*(Note: Verify individual artifact licenses from Gradle dependency metadata if publishing a formal commercial legal notice bundle.)*

---

## Art, Audio & Other Assets

### Asset Attribution & Intellectual Property Inventory

| Asset | Source | Rights Holder | License | Attribution | Distribution Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `app/src/main/res/font/jetbrains_mono.ttf` | Google Fonts / JetBrains | JetBrains s.r.o. | SIL Open Font License 1.1 | Credit JetBrains Mono (OFL 1.1) | **Verified** |
| `app/src/main/res/font/outfit.ttf` | Google Fonts | Outfit Contributors (Rodrigo Fuenzalida / On Brand) | SIL Open Font License 1.1 | Credit Outfit (OFL 1.1) | **Verified** |
| `app/src/main/res/font/plus_jakarta_sans.ttf` | Google Fonts | Tokotype / Plus Jakarta Sans Contributors | SIL Open Font License 1.1 | Credit Plus Jakarta Sans (OFL 1.1) | **Verified** |
| Procedural chiptune BGM & SFX (`SoundEngine.kt`) | Synthesized at runtime (`AudioTrack`) | Project authors (no `res/raw` audio files bundled) | Original project code (`LICENSE`) | None required externally | **Verified** |
| Procedural 2.5D tiles, buildings, chests & trainer sprites (`NatureTileRenderer`, `BuildingTileRenderer`, `ChestTileRenderer`, `TrainerSpriteSheet`) | Drawn via Jetpack Compose `Canvas` | Project authors | Original project code (`LICENSE`) | None required externally | **Needs review** *(if referencing Pokémon-style terminology/visual motifs)* |
| `app/src/main/res/drawable/app_icon_pokerealm.jpg` & `mipmap-*/ic_launcher*.png` | Bundled project asset | Project / generated asset — inspect for derivative motifs | Unverified for third-party trademark clearance | Review required | **Needs review** |
| `app/src/main/res/drawable/img_battle_arena.jpg` | Bundled project asset | Project / generated asset — inspect for derivative motifs | Unverified for third-party trademark clearance | Review required | **Needs review** |
| `app/src/main/res/drawable/img_hero_adventure.jpg` | Bundled project asset | Project / generated asset — inspect for derivative motifs | Unverified for third-party trademark clearance | Review required | **Needs review** |
| `app/src/main/res/drawable/img_world_biome.jpg` | Bundled project asset | Project / generated asset — inspect for derivative motifs | Unverified for third-party trademark clearance | Review required | **Needs review** |
| Brand & terminology (`PokéRealm`, `Pokémon`, `Pokédex`, `Poké Ball`, `Great Ball`, `Ultra Ball`, `PokéCoins`, `Poké Mart`) | In-game strings & code | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary trademark / copyright | Non-affiliation disclaimer; permission **not** obtained | **Needs review** *(unresolved IP)* |
| Species names, moves, abilities (`SeedCatalog.kt` & synced Room cache) | Seeded catalog + Free API Server | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary copyright / trademark | Non-affiliation disclaimer; permission **not** obtained | **Needs review** *(unresolved IP)* |
| Remote official artwork URLs (`https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/{id}.png` in `SeedCatalog.kt` & `GameModals.kt`) | PokeAPI sprites repository (GitHub) | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary copyright (PokeAPI hosts sprites but does not grant rights to Nintendo IP) | Non-affiliation disclaimer; permission **not** obtained | **Needs review** *(unresolved IP)* |
| Remote sprite URLs (`https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/{id}.png` in `SeedCatalog.kt`) | PokeAPI sprites repository (GitHub) | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary copyright | Non-affiliation disclaimer; permission **not** obtained | **Needs review** *(unresolved IP)* |
| Live API metadata (`https://free-api-server.vercel.app/pokemon`) | Free API Server | API service: Free API Server; underlying Pokémon data: respective rights holders | Check provider website; underlying franchise data is proprietary | Credit Free API Server + non-affiliation disclaimer | **Needs review** *(unresolved IP)* |

---

## Disclaimer

PokéRealm is an independent, unofficial fan-made project.

All third-party trademarks, characters and intellectual property remain the property of their respective owners.

PokéRealm is not affiliated with or endorsed by the respective Pokémon rights holders.
