package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities =
    [
      PokemonSpeciesEntity::class,
      CatalogSyncMetaEntity::class,
      MoveEntity::class,
      AbilityEntity::class,
      OwnedPokemonEntity::class,
      InventoryItemEntity::class,
      TrainerProfileEntity::class,
      PokedexEntryEntity::class,
      AdventureProgressEntity::class,
      DiscoveredLocationEntity::class,
      SolvedPuzzleEntity::class,
      CollectedTreasureEntity::class,
      AdventureQuestStateEntity::class,
      CaughtLegendaryEntity::class,
    ],
  version = 7,
  exportSchema = false,
)
abstract class PokeRealmDatabase : RoomDatabase() {
  abstract fun speciesDao(): SpeciesDao

  abstract fun catalogSyncMetaDao(): CatalogSyncMetaDao

  abstract fun moveAbilityDao(): MoveAbilityDao

  abstract fun ownedPokemonDao(): OwnedPokemonDao

  abstract fun inventoryDao(): InventoryDao

  abstract fun trainerDao(): TrainerDao

  abstract fun pokedexDao(): PokedexDao

  abstract fun adventureDao(): AdventureDao

  companion object {
    val MIGRATION_1_2: Migration =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `pokemon_species_new` (
              `id` INTEGER NOT NULL,
              `name` TEXT NOT NULL,
              `primaryType` TEXT,
              `secondaryType` TEXT,
              `baseHp` INTEGER,
              `baseAttack` INTEGER,
              `baseDefense` INTEGER,
              `baseSpecialAttack` INTEGER,
              `baseSpecialDefense` INTEGER,
              `baseSpeed` INTEGER,
              `height` INTEGER,
              `weight` INTEGER,
              `spriteUrl` TEXT,
              `artworkUrl` TEXT,
              `baseExp` INTEGER,
              `catchRate` INTEGER,
              `evolvesToId` INTEGER,
              `evolvesToName` TEXT,
              `evolveLevel` INTEGER,
              `abilityName` TEXT,
              `abilityDescription` TEXT NOT NULL,
              `abilitiesJson` TEXT NOT NULL,
              `description` TEXT,
              `movesJson` TEXT NOT NULL,
              `isCatalogSynced` INTEGER NOT NULL,
              `isDetailSynced` INTEGER NOT NULL,
              `catalogOrder` INTEGER NOT NULL,
              `lastUpdated` INTEGER NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            INSERT INTO `pokemon_species_new` (
              `id`, `name`, `primaryType`, `secondaryType`,
              `baseHp`, `baseAttack`, `baseDefense`, `baseSpecialAttack`, `baseSpecialDefense`, `baseSpeed`,
              `height`, `weight`, `spriteUrl`, `artworkUrl`, `baseExp`, `catchRate`,
              `evolvesToId`, `evolvesToName`, `evolveLevel`,
              `abilityName`, `abilityDescription`, `abilitiesJson`, `description`, `movesJson`,
              `isCatalogSynced`, `isDetailSynced`, `catalogOrder`, `lastUpdated`
            )
            SELECT
              `id`, `name`, `primaryType`, `secondaryType`,
              `baseHp`, `baseAttack`, `baseDefense`, NULL, NULL, `baseSpeed`,
              NULL, NULL, `spriteUrl`, `artworkUrl`, `baseExp`, `catchRate`,
              `evolvesToId`, `evolvesToName`, `evolveLevel`,
              `abilityName`, `abilityDescription`, '[]', `description`, `movesJson`,
              0, `isSyncedFromApi`, `id`, `lastUpdated`
            FROM `pokemon_species`
            """.trimIndent()
          )
          db.execSQL("DROP TABLE `pokemon_species`")
          db.execSQL("ALTER TABLE `pokemon_species_new` RENAME TO `pokemon_species`")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_species_name` ON `pokemon_species` (`name`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_species_primaryType` ON `pokemon_species` (`primaryType`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_species_secondaryType` ON `pokemon_species` (`secondaryType`)")
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `catalog_sync_meta` (
              `id` INTEGER NOT NULL,
              `totalApiCount` INTEGER NOT NULL,
              `syncedListCount` INTEGER NOT NULL,
              `typesSynced` INTEGER NOT NULL,
              `typesSyncedCount` INTEGER NOT NULL,
              `detailedCount` INTEGER NOT NULL,
              `lastFullSyncAt` INTEGER NOT NULL,
              `lastError` TEXT,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
        }
      }

    val MIGRATION_2_3: Migration =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `adventure_progress` (
              `id` INTEGER NOT NULL,
              `currentLocationId` TEXT NOT NULL,
              `playerX` INTEGER NOT NULL,
              `playerY` INTEGER NOT NULL,
              `currentWeather` TEXT NOT NULL,
              `activeCheckpointLocationId` TEXT,
              `activeCheckpointX` INTEGER,
              `activeCheckpointY` INTEGER,
              `stepsInAdventure` INTEGER NOT NULL,
              `eventsTriggeredCount` INTEGER NOT NULL,
              `lastUpdatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `discovered_locations` (
              `locationId` TEXT NOT NULL,
              `discovered` INTEGER NOT NULL,
              `unlocked` INTEGER NOT NULL,
              `bossDefeated` INTEGER NOT NULL,
              `discoveredAt` INTEGER,
              PRIMARY KEY(`locationId`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `adventure_puzzles` (
              `puzzleId` TEXT NOT NULL,
              `locationId` TEXT NOT NULL,
              `solvedAt` INTEGER NOT NULL,
              PRIMARY KEY(`puzzleId`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `adventure_treasures` (
              `treasureId` TEXT NOT NULL,
              `locationId` TEXT NOT NULL,
              `grantedKeyId` TEXT,
              `collectedAt` INTEGER NOT NULL,
              PRIMARY KEY(`treasureId`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `adventure_quests` (
              `questId` TEXT NOT NULL,
              `status` TEXT NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              PRIMARY KEY(`questId`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `adventure_legendaries` (
              `speciesId` INTEGER NOT NULL,
              `locationId` TEXT NOT NULL,
              `caughtAt` INTEGER NOT NULL,
              PRIMARY KEY(`speciesId`)
            )
            """.trimIndent()
          )
        }
      }

    val MIGRATION_3_4: Migration =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `trainer_profile` ADD COLUMN `unlockedRegionIdsCsv` TEXT NOT NULL DEFAULT 'verdant_meadow'"
          )
          db.execSQL(
            "ALTER TABLE `trainer_profile` ADD COLUMN `completedRegionIdsCsv` TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE `trainer_profile` ADD COLUMN `defeatedBossIdsCsv` TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE `trainer_profile` ADD COLUMN `earnedBadgeIdsCsv` TEXT NOT NULL DEFAULT ''"
          )

          db.execSQL(
            """
            UPDATE `trainer_profile`
            SET
              `unlockedRegionIdsCsv` = CASE
                WHEN `badges` >= 3 THEN 'ember_ridge,mystic_ruins,sapphire_coast,verdant_meadow'
                WHEN `badges` = 2 THEN 'mystic_ruins,sapphire_coast,verdant_meadow'
                WHEN `badges` = 1 THEN 'sapphire_coast,verdant_meadow'
                ELSE 'verdant_meadow'
              END,
              `completedRegionIdsCsv` = CASE
                WHEN `badges` >= 4 THEN 'ember_ridge,mystic_ruins,sapphire_coast,verdant_meadow'
                WHEN `badges` = 3 THEN 'mystic_ruins,sapphire_coast,verdant_meadow'
                WHEN `badges` = 2 THEN 'sapphire_coast,verdant_meadow'
                WHEN `badges` = 1 THEN 'verdant_meadow'
                ELSE ''
              END,
              `defeatedBossIdsCsv` = CASE
                WHEN `badges` >= 4 THEN 'ember_ridge,mystic_ruins,sapphire_coast,verdant_meadow'
                WHEN `badges` = 3 THEN 'mystic_ruins,sapphire_coast,verdant_meadow'
                WHEN `badges` = 2 THEN 'sapphire_coast,verdant_meadow'
                WHEN `badges` = 1 THEN 'verdant_meadow'
                ELSE ''
              END,
              `earnedBadgeIdsCsv` = CASE
                WHEN `badges` >= 4 THEN 'badge_ember_ridge,badge_mystic_ruins,badge_sapphire_coast,badge_verdant_meadow'
                WHEN `badges` = 3 THEN 'badge_mystic_ruins,badge_sapphire_coast,badge_verdant_meadow'
                WHEN `badges` = 2 THEN 'badge_sapphire_coast,badge_verdant_meadow'
                WHEN `badges` = 1 THEN 'badge_verdant_meadow'
                ELSE ''
              END
            """.trimIndent()
          )
        }
      }

    val MIGRATION_4_5: Migration =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `owned_pokemon` ADD COLUMN `specialAttack` INTEGER NOT NULL DEFAULT 10"
          )
          db.execSQL(
            "ALTER TABLE `owned_pokemon` ADD COLUMN `specialDefense` INTEGER NOT NULL DEFAULT 10"
          )
          db.execSQL(
            "ALTER TABLE `owned_pokemon` ADD COLUMN `statusCondition` TEXT NOT NULL DEFAULT 'NONE'"
          )
          db.execSQL(
            """
            UPDATE `owned_pokemon`
            SET
              `specialAttack` = `attack`,
              `specialDefense` = `defense`,
              `statusCondition` = 'NONE'
            """.trimIndent()
          )
        }
      }

    val MIGRATION_5_6: Migration =
      object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `pokemon_species` ADD COLUMN `evolutionsJson` TEXT NOT NULL DEFAULT '[]'"
          )
          db.execSQL(
            "ALTER TABLE `owned_pokemon` ADD COLUMN `friendship` INTEGER NOT NULL DEFAULT 70"
          )
          db.execSQL(
            "ALTER TABLE `owned_pokemon` ADD COLUMN `pendingMovesJson` TEXT NOT NULL DEFAULT '[]'"
          )
          db.execSQL(
            "ALTER TABLE `trainer_profile` ADD COLUMN `starterChosen` INTEGER NOT NULL DEFAULT 1"
          )
        }
      }

    val MIGRATION_6_7: Migration =
      object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `adventure_progress` ADD COLUMN `gameDay` INTEGER NOT NULL DEFAULT 1"
          )
          db.execSQL(
            "ALTER TABLE `adventure_progress` ADD COLUMN `gameMinuteOfDay` INTEGER NOT NULL DEFAULT 480"
          )
          db.execSQL(
            "ALTER TABLE `adventure_progress` ADD COLUMN `weatherRemainingMinutes` INTEGER NOT NULL DEFAULT 180"
          )
        }
      }

    @Volatile private var INSTANCE: PokeRealmDatabase? = null

    fun getInstance(context: Context): PokeRealmDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                PokeRealmDatabase::class.java,
                "pokerealm_rpg.db",
              )
              .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
