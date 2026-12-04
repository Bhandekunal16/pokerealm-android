# PokéRealm — Credits & Acknowledgements

**Application:** PokéRealm (`com.aistudio.pokerealm.vnxkpq`)  
**Version:** `1.0.0` (`versionCode = 4`)

---

## API Data Chain

```text
PokéRealm Android Application
           │
           ├── REST Metadata (HTTPS via Retrofit / PokemonApiService.kt)
           │      ▼
           │   Free API Server (https://free-api-server.vercel.app/)
           │      ▼
           │   PokéAPI (https://pokeapi.co/)  [upstream data source]
           │
           └── Sprite & Official Artwork URLs (loaded & cached via Coil)
                  ▼
               PokeAPI/sprites repository (raw.githubusercontent.com/PokeAPI/sprites/...)
               [SeedCatalog.kt & GameModals.kt — direct image fetches]
```

*(Note: PokéRealm makes **zero** direct REST calls to `pokeapi.co`. All structured catalog requests go through Free API Server, which uses PokéAPI upstream, while starter/evolution fallback artwork and sprite URLs reference `raw.githubusercontent.com/PokeAPI/sprites/` directly.)*

---

## Special Thanks — Free API Server

We extend our sincere thanks to the developer of Free API Server for providing the API service that supports PokéRealm.

Your contribution helped us integrate Pokémon-related data into our game and made our development process easier.

We appreciate your effort in making API resources accessible to developers and independent projects.

- **Website:** [https://free-api-server.vercel.app/](https://free-api-server.vercel.app/)

### Verified Free API Server Integration (`PokemonApiService.kt`)

Configured via `BuildConfig.POKEMON_API_BASE_URL` (default `https://free-api-server.vercel.app/`, HTTPS enforced by `normalizeBaseUrl`), consumed by `PokemonCatalogRepository`, `CatalogSyncWorker`, and `GameRepository`:

| Retrofit Method | Endpoint & Query | Data Provided | Dependent Features |
| :--- | :--- | :--- | :--- |
| `getPokemonList` | `GET /pokemon?type=pokemon&limit={limit}&offset={offset}` | Paginated species listing | Full Pokédex catalog sync (`CatalogSyncWorker`, Paging 3 grid) |
| `getPokemonDetail` | `GET /pokemon?type=pokemon&value={speciesId}` | Species stats, types, moves, abilities, sprite/artwork URLs | Pokédex details & `PlayablePokemonMapper` enrichment |
| `getMoveDetail` | `GET /pokemon?type=move&value={slug}` | Move power, accuracy, PP, type, category & description | Cached in `moves_cache` for battle & move learning |
| `getAbilityDetail` | `GET /pokemon?type=ability&value={slug}` | Ability descriptions & metadata | Cached in `abilities_cache` for Pokémon info dialogs |
| `getTypeDetail` | `GET /pokemon?type=type&value={typeName}` | Elemental type member lists | Pokédex 18-type filtering |

- **Caching, Error Handling & Offline Fallback:** `PokemonCatalogRepository` uses a persistent cache-first **Room (`v7`)** database (`30`-day `CatalogCachePolicy` TTL), `syncMutex`, single-flight deduplication (`detailInFlightMap`, `moveInFlightMap`, `abilityInFlightMap`), retry backoff (`fetchWithRetry`), and automatic offline fallback to `SeedCatalog` + `PlayablePokemonMapper`.
- **Ownership Clarification:** Free API Server does **not** own PokéAPI, nor does it own Pokémon characters, artwork, or trademarks. No official public license document for `free-api-server.vercel.app` is bundled in this repository; confirm any rate-limit or attribution preferences directly with the operator.

---

## Data Source — PokéAPI

PokéRealm uses Pokémon data made available through **PokéAPI**, a community-maintained Pokémon data API.

We sincerely appreciate the PokéAPI contributors and maintainers for building and maintaining this resource for developers.

- **Website:** [https://pokeapi.co/](https://pokeapi.co/)
- **Documentation:** [https://pokeapi.co/docs/v2](https://pokeapi.co/docs/v2)

### PokéAPI Attribution & Fair Use Review

- **Fair Use Policy & Caching:** PokéAPI's Fair Use Policy requires developers to *"locally cache resources whenever you request them"* and avoid excessive uncached requests. PokéRealm satisfies this locally via persistent Room (`v7`) caching (`30`-day TTL), single-flight in-flight request deduplication, WorkManager periodic sync skipping valid caches, and Coil's RAM (25%) + disk (100 MB) image cache.
- **Source Code License vs. Content Rights:** PokéAPI's server source code is open-source under the **BSD 3-Clause License** (Paul Hallett and PokéAPI contributors). That license covers **PokéAPI's software code only** — it does **not** grant copyright or trademark rights to Pokémon names, characters, descriptions, artwork, or sprites.
- **Direct Sprite References:** `SeedCatalog.kt` (lines 16 & 19) and `GameModals.kt` (line 280) reference official artwork and sprite PNGs hosted in the community `PokeAPI/sprites` repository (`https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/...`).

---

## Pokémon Universe & Intellectual Property

We acknowledge **The Pokémon Company** and the respective creators and rights holders of the Pokémon franchise.

Pokémon names, characters, designs, trademarks and related intellectual property belong to their respective owners.

PokéRealm is an independent project and is not affiliated with, endorsed by, sponsored by or officially connected to **The Pokémon Company, Nintendo, Game Freak or Creatures Inc.**

---

## Open-Source Libraries

Active runtime, build, and test dependencies verified from `app/build.gradle.kts` and `gradle/libs.versions.toml`:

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

---

## Art, Audio & Third-Party Asset Inventory

| Asset | Source | Rights Holder | License | Attribution | Distribution Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `app/src/main/res/font/jetbrains_mono.ttf` | Google Fonts / JetBrains | JetBrains s.r.o. | SIL OFL 1.1 | Credit JetBrains Mono (OFL 1.1) | **Verified** |
| `app/src/main/res/font/outfit.ttf` | Google Fonts | Outfit Contributors | SIL OFL 1.1 | Credit Outfit (OFL 1.1) | **Verified** |
| `app/src/main/res/font/plus_jakarta_sans.ttf` | Google Fonts | Tokotype / Contributors | SIL OFL 1.1 | Credit Plus Jakarta Sans (OFL 1.1) | **Verified** |
| Synthesized chiptune BGM & SFX (`SoundEngine.kt`) | Runtime generated (`AudioTrack`) | Project authors (no `res/raw` audio bundled) | Project `LICENSE` | None externally | **Verified** |
| Procedural 2.5D tiles, buildings, chests & sprites (`Canvas`) | Original Kotlin Compose code | Project authors | Project `LICENSE` | None externally | **Needs review** *(visual motifs)* |
| `res/drawable/app_icon_pokerealm.jpg` & `mipmap-*/ic_launcher*.png` | Bundled project asset | Unverified for trademark clearance | Unverified | Review required | **Needs review** |
| `res/drawable/img_battle_arena.jpg`, `img_hero_adventure.jpg`, `img_world_biome.jpg` | Bundled background images | Unverified for trademark clearance | Unverified | Review required | **Needs review** |
| Brand terms (`PokéRealm`, `Pokémon`, `Pokédex`, `Poké Ball`, `Great Ball`, `Ultra Ball`, `PokéCoins`, `Poké Mart`) | In-game strings & code | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary trademark / copyright | Non-affiliation disclaimer; permission **not** obtained | **Needs review** *(unresolved IP)* |
| Pokémon names, moves, abilities & descriptions (`SeedCatalog.kt` & Room cache) | Seeded catalog + Free API Server → PokéAPI | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary copyright / trademark | Credit Free API Server + PokéAPI + non-affiliation notice; **no license obtained** | **Needs review** *(unresolved IP)* |
| Official artwork (`raw.githubusercontent.com/PokeAPI/sprites/.../official-artwork/{id}.png`) | `PokeAPI/sprites` repo (`SeedCatalog.kt:16`, `GameModals.kt:280`) | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary copyright *(NOT covered by PokéAPI BSD-3 code license)* | Credit PokéAPI + non-affiliation notice; **no license obtained** | **Needs review** *(unresolved IP)* |
| Standard sprites (`raw.githubusercontent.com/PokeAPI/sprites/.../pokemon/{id}.png`) | `PokeAPI/sprites` repo (`SeedCatalog.kt:19`) | The Pokémon Company / Nintendo / Creatures Inc. / GAME FREAK Inc. | Proprietary copyright | Credit PokéAPI + non-affiliation notice; **no license obtained** | **Needs review** *(unresolved IP)* |
| API metadata service (`https://free-api-server.vercel.app/pokemon`) | Free API Server (upstream: PokéAPI) | Intermediary service: Free API Server; upstream API code: PokéAPI (BSD-3-Clause); franchise data: Nintendo / TPC / Creatures / Game Freak | Intermediary: check with operator; PokéAPI code: BSD-3-Clause; franchise data: proprietary | Credit Free API Server & PokéAPI | **Needs review** *(unresolved IP)* |

---

## Disclaimer

Acknowledging an API provider or intellectual property owner does not imply that they have endorsed, sponsored, or licensed PokéRealm.

Third-party content remains subject to its respective ownership and licensing conditions. Free API access, attribution, and non-commercial distribution do **not** grant permission to redistribute copyrighted Pokémon assets.
