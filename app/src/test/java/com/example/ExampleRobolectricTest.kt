package com.example

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.SeedCatalog
import com.example.data.remote.PokemonApiParser
import com.example.data.remote.PokemonApiService
import com.example.data.repository.GameRepository
import com.example.data.repository.PokemonCatalogRepository
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.model.PokedexDiscoveryFilter
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.PokedexSortOrder
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.StarterCatalogConfig
import com.example.domain.model.TypeChart
import com.example.world.TrainerSpriteSheet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private lateinit var repo: GameRepository

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = GameRepository(db, PokemonApiService.create())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `app name matches PokéRealm`() {
    val appName = context.getString(R.string.app_name)
    assertEquals("PokéRealm", appName)
  }

  @Test
  fun `start new game seeds starter inventory and trainer save`() = runTest {
    val ach = repo.startNewGame("Ashwin", starterSpeciesId = 4)
    assertNotNull(ach)
    assertTrue(repo.hasActiveSave())

    val party = repo.partyPokemon.first()
    assertEquals(1, party.size)
    assertEquals("charmander", party.first().speciesName)
    assertEquals(5, party.first().level)

    val bag = repo.inventory.first()
    assertTrue(bag.any { it.itemId == "poke_ball" && it.quantity == 10 })
  }

  @Test
  fun `capture pokemon and level up triggers evolution cleanly`() = runTest {
    repo.startNewGame("Ashwin", starterSpeciesId = 1)
    val caterpie = SeedCatalog.initialSpecies.first { it.id == 10 }
    val (captured, _) = repo.addCapturedPokemon(caterpie, level = 6, currentHp = 18, biome = "Verdant Meadow")
    assertEquals(2, repo.partyPokemon.first().size)

    // Level Caterpie from 6 -> 7 to evolve into Metapod (#11)
    val (evolvedMon, evolvedSpecies, _) = repo.grantExpAndCheckEvolution(captured.uid, gainedExp = 600)
    assertEquals(11, evolvedMon.speciesId)
    assertNotNull(evolvedSpecies)
    assertEquals("metapod", evolvedSpecies?.name)
  }

  @Test
  fun `type chart calculates super effective and resistance`() {
    assertEquals(2.0f, TypeChart.multiplier("fire", "grass", null))
    assertEquals(0.5f, TypeChart.multiplier("fire", "water", null))
    assertEquals(4.0f, TypeChart.multiplier("electric", "water", "flying"))
  }

  @Test
  fun `api parser handles wrapped paginated responses, type membership, and missing detail fields`() {
    val pageJson =
      """
      {
        "success": true,
        "statusCode": 200,
        "data": {
          "count": 1351,
          "next": "https://pokeapi.co/api/v2/pokemon?offset=2&limit=2",
          "previous": null,
          "results": [
            {"name": "pikachu", "url": "https://pokeapi.co/api/v2/pokemon/25/"},
            {"name": "charizard-mega-x", "url": "https://pokeapi.co/api/v2/pokemon/10034/"}
          ]
        }
      }
      """.trimIndent()
    val parsedPage = PokemonApiParser.parsePokemonPage(pageJson)
    assertEquals(1351, parsedPage.totalCount)
    assertNotNull(parsedPage.nextUrl)
    assertEquals(2, parsedPage.results.size)
    assertEquals(25, parsedPage.results[0].id)
    assertEquals(10034, parsedPage.results[1].id)

    val typeJson =
      """
      {
        "data": {
          "name": "fire",
          "pokemon": [
            {"pokemon": {"name": "charizard-mega-x", "url": "https://pokeapi.co/api/v2/pokemon/10034/"}, "slot": 1}
          ]
        }
      }
      """.trimIndent()
    val typeMembers = PokemonApiParser.parseTypeMembers(typeJson)
    assertNotNull(typeMembers)
    assertEquals("fire", typeMembers?.typeName)
    assertEquals(listOf(10034 to 1), typeMembers?.members)

    // Missing stats/moves/sprites/abilities should stay null/empty on PokemonSpecies,
    // while PlayablePokemonMapper converts them safely for battle!
    val minimalDetailJson = """{"id": 999, "name": "roaring-moon", "types": [{"slot": 1, "type": {"name": "dragon"}}]}"""
    val parsedMinimal = PokemonApiParser.parsePokemonDetail(minimalDetailJson)
    assertNotNull(parsedMinimal)
    assertEquals("dragon", parsedMinimal?.primaryType)
    assertNull(parsedMinimal?.baseHp)
    assertNull(parsedMinimal?.artworkUrl)
    assertTrue(parsedMinimal?.abilities.isNullOrEmpty())
    assertTrue(parsedMinimal?.learnableMoves.isNullOrEmpty())

    val battleState =
      PlayablePokemonMapper.toBattleState(
        species = parsedMinimal!!,
        level = 12,
        zoneName = "Ember Ridge",
        isTrainerBattle = false,
        trainerName = null,
        activePartyIndex = 0,
      )
    assertTrue(battleState.enemyMaxHp > 0)
    assertTrue(battleState.enemyMoves.isNotEmpty())
  }

  @Test
  fun `paginated catalog sync fetches all pages, deduplicates, classifies types, preserves offline data on error, and does not mark caught`() =
    runTest {
      var failSync = false
      val fakeApi =
        object : PokemonApiService {
          override suspend fun getPokemonList(type: String, limit: Int, offset: Int): Response<ResponseBody> {
            if (failSync) return Response.error(503, "Service Unavailable".toResponseBody("text/plain".toMediaType()))
            val json =
              when (offset) {
                0 ->
                  """
                  {"data":{"count":4,"next":"https://pokeapi.co/api/v2/pokemon?offset=2&limit=2","results":[
                    {"name":"bulbasaur","url":"https://pokeapi.co/api/v2/pokemon/1/"},
                    {"name":"charmander","url":"https://pokeapi.co/api/v2/pokemon/4/"}
                  ]}}
                  """.trimIndent()
                2 ->
                  // Deliberately includes a duplicate #4 to test deduplication + #150 Mewtwo + #10034 Mega Charizard X
                  """
                  {"data":{"count":4,"next":null,"results":[
                    {"name":"charmander","url":"https://pokeapi.co/api/v2/pokemon/4/"},
                    {"name":"mewtwo","url":"https://pokeapi.co/api/v2/pokemon/150/"},
                    {"name":"charizard-mega-x","url":"https://pokeapi.co/api/v2/pokemon/10034/"}
                  ]}}
                  """.trimIndent()
                else -> """{"data":{"count":4,"next":null,"results":[]}}"""
              }
            return Response.success(json.toResponseBody("application/json".toMediaType()))
          }

          override suspend fun getPokemonDetail(type: String, value: String): Response<ResponseBody> {
            val id = value.toIntOrNull() ?: 1
            val typeName = if (id == 4 || id == 10034) "fire" else if (id == 150) "psychic" else "grass"
            val json =
              """
              {
                "id": $id,
                "name": "mon-$id",
                "height": 7,
                "weight": 90,
                "base_experience": 100,
                "types": [{"slot": 1, "type": {"name": "$typeName"}}],
                "stats": [
                  {"base_stat": 70, "stat": {"name": "hp"}},
                  {"base_stat": 80, "stat": {"name": "attack"}},
                  {"base_stat": 65, "stat": {"name": "defense"}},
                  {"base_stat": 90, "stat": {"name": "special-attack"}},
                  {"base_stat": 75, "stat": {"name": "special-defense"}},
                  {"base_stat": 95, "stat": {"name": "speed"}}
                ],
                "abilities": [{"is_hidden": false, "slot": 1, "ability": {"name": "pressure"}}],
                "moves": [{"move": {"name": "psychic"}}]
              }
              """.trimIndent()
            return Response.success(json.toResponseBody("application/json".toMediaType()))
          }

          override suspend fun getMoveDetail(type: String, value: String): Response<ResponseBody> =
            Response.success("""{"name":"psychic","type":{"name":"psychic"},"power":90,"accuracy":100,"pp":10}""".toResponseBody("application/json".toMediaType()))

          override suspend fun getAbilityDetail(type: String, value: String): Response<ResponseBody> =
            Response.success("""{"effect_entries":[{"language":{"name":"en"},"short_effect":"Raises PP usage."}]}""".toResponseBody("application/json".toMediaType()))

          override suspend fun getTypeDetail(type: String, value: String): Response<ResponseBody> {
            val members =
              when (value) {
                "fire" -> """[{"pokemon":{"name":"charmander","url":".../4/"},"slot":1},{"pokemon":{"name":"charizard-mega-x","url":".../10034/"},"slot":1}]"""
                "psychic" -> """[{"pokemon":{"name":"mewtwo","url":".../150/"},"slot":1}]"""
                "grass" -> """[{"pokemon":{"name":"bulbasaur","url":".../1/"},"slot":1}]"""
                else -> "[]"
              }
            return Response.success("""{"data":{"name":"$value","pokemon":$members}}""".toResponseBody("application/json".toMediaType()))
          }
        }

      val catalogRepo = PokemonCatalogRepository(db, fakeApi)
      val syncRes = catalogRepo.syncFullCatalog(forceRefresh = true, initialDetailBatchSize = 10)
      assertTrue(syncRes.isSuccess)
      assertEquals(4, db.speciesDao().countSpecies())

      val mewtwo = db.speciesDao().getSpeciesById(150)?.toDomain()
      assertNotNull(mewtwo)
      assertEquals("psychic", mewtwo?.primaryType)
      assertEquals(90, mewtwo?.baseSpecialAttack)

      // Catalog sync must NEVER mark entries as seen or caught
      assertNull(db.pokedexDao().getEntry(150))

      // Failing subsequent refresh must preserve all cached species intact
      failSync = true
      val failedRes = catalogRepo.syncFullCatalog(forceRefresh = true)
      assertTrue(failedRes.isFailure)
      assertEquals(4, db.speciesDao().countSpecies())
      assertNotNull(db.speciesDao().getSpeciesById(10034))
    }

  @Test
  fun `speciesDao paging filter, sort, wild zone encounter, and starter eligibility work across catalog`() =
    runTest {
      val catalogRepo = PokemonCatalogRepository(db, PokemonApiService.create())
      db.speciesDao().upsertAllSpecies(
        listOf(
          com.example.data.local.PokemonSpeciesEntity.fromDomain(
            PokemonSpecies(id = 1, name = "bulbasaur", primaryType = "grass", isCatalogSynced = true)
          ),
          com.example.data.local.PokemonSpeciesEntity.fromDomain(
            PokemonSpecies(id = 4, name = "charmander", primaryType = "fire", isCatalogSynced = true)
          ),
          com.example.data.local.PokemonSpeciesEntity.fromDomain(
            PokemonSpecies(id = 7, name = "squirtle", primaryType = "water", isCatalogSynced = true)
          ),
          com.example.data.local.PokemonSpeciesEntity.fromDomain(
            PokemonSpecies(id = 37, name = "vulpix", primaryType = "fire", isCatalogSynced = true)
          ),
        )
      )
      repo.markPokedexSeenAndCaught(speciesId = 37, caught = false)
      repo.markPokedexSeenAndCaught(speciesId = 4, caught = true)

      // Filter by type=fire sorted Z->A
      val pagingSource =
        db.speciesDao().observePagedCatalog(
          PokedexFilterState(typeFilter = "fire", sortOrder = PokedexSortOrder.NAME_DESC)
        )
      val loadResult =
        pagingSource.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false))
          as PagingSource.LoadResult.Page
      assertEquals(listOf("vulpix", "charmander"), loadResult.data.map { it.species.name })

      // Filter by Captured only
      val caughtSource =
        db.speciesDao().observePagedCatalog(PokedexFilterState(discoveryFilter = PokedexDiscoveryFilter.CAPTURED))
      val caughtPage =
        caughtSource.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false))
          as PagingSource.LoadResult.Page
      assertEquals(listOf(4), caughtPage.data.map { it.species.id })

      // Zone wild encounter matches Ember Ridge (fire) including synced Vulpix (#37)
      val emberRidge = SeedCatalog.zoneById("ember_ridge")
      val wildCandidates =
        db.speciesDao().getWildCandidatesForZone(
          preferredTypes = emberRidge.preferredTypes,
          maxStatTotal = emberRidge.maxBaseStatTotal,
          excludeIds = listOf(emberRidge.bossSpeciesId),
        )
      assertTrue(wildCandidates.any { it.id == 37 })

      // Starter selection stays restricted to StarterCatalogConfig (Bulbasaur, Charmander, Squirtle, Pikachu, Eevee)
      val starters = repo.getEligibleStarters()
      assertEquals(listOf(1, 4, 7, 25, 133), starters.map { it.id })
      assertFalse(starters.any { it.id == 37 })
    }

  @Test
  fun `migration 1 to 2 preserves trainer saves, owned pokemon, and existing species`() {
    val dbName = "migration_test_${System.currentTimeMillis()}.db"
    context.deleteDatabase(dbName)

    // Create a v1 database manually using FrameworkSQLiteOpenHelperFactory
    val helper =
      FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(dbName)
          .callback(
            object : SupportSQLiteOpenHelper.Callback(1) {
              override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `pokemon_species` (
                    `id` INTEGER NOT NULL,
                    `name` TEXT NOT NULL,
                    `primaryType` TEXT NOT NULL,
                    `secondaryType` TEXT,
                    `baseHp` INTEGER NOT NULL,
                    `baseAttack` INTEGER NOT NULL,
                    `baseDefense` INTEGER NOT NULL,
                    `baseSpeed` INTEGER NOT NULL,
                    `spriteUrl` TEXT NOT NULL,
                    `artworkUrl` TEXT NOT NULL,
                    `baseExp` INTEGER NOT NULL,
                    `catchRate` INTEGER NOT NULL,
                    `evolvesToId` INTEGER,
                    `evolvesToName` TEXT,
                    `evolveLevel` INTEGER,
                    `abilityName` TEXT NOT NULL,
                    `abilityDescription` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    `movesJson` TEXT NOT NULL,
                    `isSyncedFromApi` INTEGER NOT NULL,
                    `lastUpdated` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `moves_cache` (
                    `name` TEXT NOT NULL, `type` TEXT NOT NULL, `power` INTEGER NOT NULL,
                    `accuracy` INTEGER NOT NULL, `pp` INTEGER NOT NULL, `category` TEXT NOT NULL,
                    `description` TEXT NOT NULL, `lastUpdated` INTEGER NOT NULL, PRIMARY KEY(`name`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `abilities_cache` (
                    `name` TEXT NOT NULL, `description` TEXT NOT NULL, `lastUpdated` INTEGER NOT NULL,
                    PRIMARY KEY(`name`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `owned_pokemon` (
                    `uid` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `speciesId` INTEGER NOT NULL,
                    `speciesName` TEXT NOT NULL, `nickname` TEXT, `level` INTEGER NOT NULL,
                    `exp` INTEGER NOT NULL, `currentHp` INTEGER NOT NULL, `maxHp` INTEGER NOT NULL,
                    `attack` INTEGER NOT NULL, `defense` INTEGER NOT NULL, `speed` INTEGER NOT NULL,
                    `primaryType` TEXT NOT NULL, `secondaryType` TEXT, `spriteUrl` TEXT NOT NULL,
                    `artworkUrl` TEXT NOT NULL, `abilityName` TEXT NOT NULL, `movesJson` TEXT NOT NULL,
                    `isInParty` INTEGER NOT NULL, `partySlot` INTEGER NOT NULL,
                    `caughtBiome` TEXT NOT NULL, `caughtAt` INTEGER NOT NULL
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `inventory_items` (
                    `itemId` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL,
                    `quantity` INTEGER NOT NULL, `description` TEXT NOT NULL,
                    `price` INTEGER NOT NULL, `power` INTEGER NOT NULL, PRIMARY KEY(`itemId`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `trainer_profile` (
                    `id` INTEGER NOT NULL, `name` TEXT NOT NULL, `coins` INTEGER NOT NULL,
                    `badges` INTEGER NOT NULL, `stepsWalked` INTEGER NOT NULL, `battlesWon` INTEGER NOT NULL,
                    `pokemonCaught` INTEGER NOT NULL, `currentZoneId` TEXT NOT NULL,
                    `playerX` INTEGER NOT NULL, `playerY` INTEGER NOT NULL,
                    `achievementsJson` TEXT NOT NULL, `lastSavedAt` INTEGER NOT NULL, PRIMARY KEY(`id`)
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  CREATE TABLE IF NOT EXISTS `pokedex_entries` (
                    `speciesId` INTEGER NOT NULL, `seen` INTEGER NOT NULL, `caught` INTEGER NOT NULL,
                    `firstSeenAt` INTEGER NOT NULL, `caughtAt` INTEGER, PRIMARY KEY(`speciesId`)
                  )
                  """.trimIndent()
                )

                db.execSQL(
                  """
                  INSERT INTO `pokemon_species` VALUES (
                    25, 'pikachu', 'electric', NULL, 35, 55, 40, 90,
                    'https://s/25.png', 'https://a/25.png', 112, 190,
                    26, 'raichu', 18, 'Static', 'Paralysis', 'Electric mouse', '[]', 1, 1000
                  )
                  """.trimIndent()
                )
                db.execSQL(
                  """
                  INSERT INTO `trainer_profile` VALUES (
                    1, 'Red', 900, 2, 150, 12, 6, 'sapphire_coast', 4, 4, '[]', 2000
                  )
                  """.trimIndent()
                )
              }

              override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
          )
          .build()
      )
    helper.writableDatabase.close()

    val migratedDb =
      Room.databaseBuilder(context, PokeRealmDatabase::class.java, dbName)
        .addMigrations(
          PokeRealmDatabase.MIGRATION_1_2,
          PokeRealmDatabase.MIGRATION_2_3,
          PokeRealmDatabase.MIGRATION_3_4,
          PokeRealmDatabase.MIGRATION_4_5,
          PokeRealmDatabase.MIGRATION_5_6,
          PokeRealmDatabase.MIGRATION_6_7,
        )
        .allowMainThreadQueries()
        .build()

    runTest {
      val trainerEntity = migratedDb.trainerDao().getTrainerOnce()
      assertNotNull(trainerEntity)
      assertEquals("Red", trainerEntity?.name)
      assertEquals(900, trainerEntity?.coins)
      val domainTrainer = trainerEntity!!.toDomain()
      assertEquals(2, domainTrainer.badges)
      assertEquals(
        setOf("verdant_meadow", "sapphire_coast", "mystic_ruins"),
        domainTrainer.unlockedRegionIds,
      )
      assertEquals(
        setOf("verdant_meadow", "sapphire_coast"),
        domainTrainer.completedRegionIds,
      )

      val pikachu = migratedDb.speciesDao().getSpeciesById(25)?.toDomain()
      assertNotNull(pikachu)
      assertEquals("pikachu", pikachu?.name)
      assertTrue(pikachu?.isDetailSynced == true)
      assertEquals("Static", pikachu?.abilityName)

      assertNull(migratedDb.catalogSyncMetaDao().getMetaOnce())
      assertNull(migratedDb.adventureDao().getProgressOnce())
    }
    migratedDb.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun `trainer sprite sheets generate 4x3 transparent frames`() {
    val playerSheet = TrainerSpriteSheet.playerSheet
    val rivalSheet = TrainerSpriteSheet.rivalSheet
    assertEquals(TrainerSpriteSheet.FRAME_W * TrainerSpriteSheet.COLS, playerSheet.width)
    assertEquals(TrainerSpriteSheet.FRAME_H * TrainerSpriteSheet.ROWS, playerSheet.height)
    assertEquals(TrainerSpriteSheet.FRAME_W * TrainerSpriteSheet.COLS, rivalSheet.width)
    assertEquals(TrainerSpriteSheet.FRAME_H * TrainerSpriteSheet.ROWS, rivalSheet.height)
  }

  @Test
  fun `snapshot export restore and clear preserves full trainer progress`() = runTest {
    repo.startNewGame("Ashwin", starterSpeciesId = 7)
    val snapshot = repo.getFullLocalSnapshot()
    assertNotNull(snapshot)
    assertEquals("Ashwin", snapshot!!.trainer.name)
    assertEquals(1, snapshot.ownedPokemon.size)

    repo.clearUserProgress()
    assertEquals(false, repo.hasActiveSave())

    repo.restoreFromSnapshot(snapshot)
    assertTrue(repo.hasActiveSave())
    val restoredParty = repo.partyPokemon.first()
    assertEquals(7, restoredParty.first().speciesId)
  }

  @Test
  fun `firestore database id resource is configured and non-default`() {
    val dbId = context.getString(R.string.firestore_database_id)
    assertTrue(dbId.isNotBlank())
    assertTrue(dbId != "(default)")
  }

  @Test
  fun `cloudJsonCodec round-trips pokemon inventory and pokedex entries`() {
    val starter = SeedCatalog.initialSpecies.first { it.id == 4 }
    val mon =
      com.example.domain.model.OwnedPokemon(
        uid = 7L,
        speciesId = starter.id,
        speciesName = starter.name,
        nickname = "Blaze",
        level = 12,
        exp = 340,
        currentHp = 42,
        maxHp = 42,
        attack = 24,
        defense = 18,
        speed = 26,
        primaryType = starter.resolvedPrimaryType,
        secondaryType = starter.secondaryType,
        spriteUrl = starter.spriteUrl.orEmpty(),
        artworkUrl = starter.resolvedArtworkUrl,
        abilityName = PlayablePokemonMapper.abilityName(starter),
        moves = starter.learnableMoves.take(2),
        isInParty = true,
        partySlot = 0,
        caughtBiome = "Verdant Meadow",
        caughtAt = 1700000000000L,
      )
    val decodedMons =
      com.example.domain.model.CloudJsonCodec.decodeOwnedPokemon(
        com.example.domain.model.CloudJsonCodec.encodeOwnedPokemon(listOf(mon))
      )
    assertEquals(1, decodedMons.size)
    assertEquals("Blaze", decodedMons.first().nickname)
    assertEquals(12, decodedMons.first().level)
    assertEquals(2, decodedMons.first().moves.size)

    val decodedInv =
      com.example.domain.model.CloudJsonCodec.decodeInventory(
        com.example.domain.model.CloudJsonCodec.encodeInventory(SeedCatalog.initialInventory)
      )
    assertEquals(SeedCatalog.initialInventory.size, decodedInv.size)
    assertEquals("poke_ball", decodedInv.first().itemId)

    val dexEntry =
      com.example.data.local.PokedexEntryEntity(
        speciesId = 4,
        seen = true,
        caught = true,
        firstSeenAt = 1700000000000L,
        caughtAt = 1700000005000L,
      )
    val decodedDex =
      com.example.domain.model.CloudJsonCodec.decodePokedex(
        com.example.domain.model.CloudJsonCodec.encodePokedex(listOf(dexEntry))
      )
    assertEquals(1, decodedDex.size)
    assertTrue(decodedDex.first().caught)
    assertEquals(4, decodedDex.first().speciesId)
  }
}
