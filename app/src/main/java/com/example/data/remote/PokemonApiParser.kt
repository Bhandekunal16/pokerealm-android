package com.example.data.remote

import com.example.domain.model.PokemonAbilityInfo
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class ApiListItem(val name: String, val id: Int?)

data class PokemonPageResponse(
  val totalCount: Int,
  val nextUrl: String?,
  val previousUrl: String?,
  val results: List<ApiListItem>,
)

data class TypeMembershipResult(
  val typeName: String,
  val members: List<Pair<Int, Int>>, // Pair(pokemonId, slot)
)

object PokemonApiParser {
  private fun unwrapObject(raw: String): JSONObject? {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("{")) return null
    val root =
      try {
        JSONObject(trimmed)
      } catch (_: JSONException) {
        return null
      }
    val dataObj = root.optJSONObject("data")
    return dataObj ?: root
  }

  private fun formatSlug(slug: String): String =
    slug.trim().replace("-", " ").split(" ").filter { it.isNotBlank() }.joinToString(" ") { w ->
      w.replaceFirstChar { it.uppercase() }
    }

  private fun parseIdFromUrl(url: String): Int? =
    url.trimEnd('/').substringAfterLast('/').toIntOrNull()?.takeIf { it > 0 }

  fun parsePokemonPage(raw: String): PokemonPageResponse {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) {
      return PokemonPageResponse(0, null, null, emptyList())
    }
    if (trimmed.startsWith("[")) {
      val arr =
        try {
          JSONArray(trimmed)
        } catch (_: JSONException) {
          return PokemonPageResponse(0, null, null, emptyList())
        }
      val items = parseListItemsArray(arr)
      return PokemonPageResponse(
        totalCount = items.size,
        nextUrl = null,
        previousUrl = null,
        results = items,
      )
    }

    val obj = unwrapObject(trimmed) ?: return PokemonPageResponse(0, null, null, emptyList())
    val resultsArray =
      obj.optJSONArray("results")
        ?: obj.optJSONArray("data")
        ?: obj.optJSONArray("pokemon")
        ?: return PokemonPageResponse(0, null, null, emptyList())

    val items = parseListItemsArray(resultsArray)
    val parsedCount =
      when {
        obj.has("count") -> obj.optInt("count", items.size)
        obj.has("total") -> obj.optInt("total", items.size)
        else -> items.size
      }
    val totalCount = parsedCount.coerceAtLeast(items.size)
    val nextUrl =
      if (obj.isNull("next")) null
      else obj.optString("next", "").takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
    val prevUrl =
      if (obj.isNull("previous")) null
      else obj.optString("previous", "").takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

    return PokemonPageResponse(
      totalCount = totalCount,
      nextUrl = nextUrl,
      previousUrl = prevUrl,
      results = items,
    )
  }

  fun parsePokemonList(raw: String): List<ApiListItem> = parsePokemonPage(raw).results

  private fun parseListItemsArray(resultsArray: JSONArray): List<ApiListItem> {
    return buildList {
      for (i in 0 until resultsArray.length()) {
        val item = resultsArray.opt(i)
        when (item) {
          is JSONObject -> {
            val name = item.optString("name", "").trim()
            val url = item.optString("url", "")
            val idFromUrl = parseIdFromUrl(url) ?: item.optInt("id", 0).takeIf { it > 0 }
            if (name.isNotBlank()) {
              add(ApiListItem(name = name.lowercase(), id = idFromUrl))
            }
          }
          is String -> {
            if (item.isNotBlank()) add(ApiListItem(name = item.lowercase(), id = null))
          }
        }
      }
    }
  }

  fun parseTypeMembers(
    raw: String,
    fallbackTypeName: String = "",
    nameToIdLookup: Map<String, Int> = emptyMap(),
  ): TypeMembershipResult? {
    val obj = unwrapObject(raw) ?: return null
    val typeName =
      obj.optString("name", "").ifBlank { fallbackTypeName }.lowercase().trim()
    if (typeName.isBlank()) return null
    val pokemonArr =
      obj.optJSONArray("pokemon")
        ?: obj.optJSONArray("results")
        ?: return TypeMembershipResult(typeName, emptyList())
    val members =
      buildList {
        for (i in 0 until pokemonArr.length()) {
          val entry = pokemonArr.optJSONObject(i) ?: continue
          val pObj = entry.optJSONObject("pokemon") ?: entry
          val pName = pObj.optString("name", "").lowercase().trim()
          val id =
            parseIdFromUrl(pObj.optString("url", ""))
              ?: pObj.optInt("id", 0).takeIf { it > 0 }
              ?: entry.optInt("id", 0).takeIf { it > 0 }
              ?: nameToIdLookup[pName]
              ?: continue
          val slot = entry.optInt("slot", 1).coerceAtLeast(1)
          add(id to slot)
        }
      }
    return TypeMembershipResult(typeName = typeName, members = members)
  }

  fun parsePokemonDetail(raw: String, fallback: PokemonSpecies? = null): PokemonSpecies? {
    val obj = unwrapObject(raw) ?: return null
    val id = obj.optInt("id", fallback?.id ?: 0)
    val name = obj.optString("name", fallback?.name ?: "").lowercase().trim()
    if (id <= 0 || name.isBlank()) return null

    // Types sorted by slot
    val typedSlots = mutableListOf<Pair<Int, String>>()
    val typesArr = obj.optJSONArray("types")
    if (typesArr != null) {
      for (i in 0 until typesArr.length()) {
        val t = typesArr.opt(i)
        when (t) {
          is JSONObject -> {
            val slot = t.optInt("slot", i + 1)
            val nested = t.optJSONObject("type")?.optString("name")
            val direct = t.optString("name")
            val resolved = (nested ?: direct).orEmpty().lowercase().trim()
            if (resolved.isNotBlank()) typedSlots.add(slot to resolved)
          }
          is String -> if (t.isNotBlank()) typedSlots.add((i + 1) to t.lowercase().trim())
        }
      }
    }
    val orderedTypes = typedSlots.sortedBy { it.first }.map { it.second }.distinct()
    val primaryType = orderedTypes.firstOrNull() ?: fallback?.primaryType
    val secondaryType = orderedTypes.getOrNull(1) ?: if (orderedTypes.isEmpty()) fallback?.secondaryType else null

    // Stats (nullable if omitted by API; preserve real fallback only if API omitted)
    var hp: Int? = null
    var attack: Int? = null
    var defense: Int? = null
    var spAttack: Int? = null
    var spDefense: Int? = null
    var speed: Int? = null
    val statsArr = obj.optJSONArray("stats")
    if (statsArr != null) {
      for (i in 0 until statsArr.length()) {
        val sObj = statsArr.optJSONObject(i) ?: continue
        val statName =
          sObj.optJSONObject("stat")?.optString("name")
            ?: sObj.optString("name", "")
        val baseStat = sObj.optInt("base_stat", sObj.optInt("value", -1))
        if (baseStat >= 0) {
          when (statName.lowercase()) {
            "hp" -> hp = baseStat
            "attack" -> attack = baseStat
            "defense" -> defense = baseStat
            "special-attack" -> spAttack = baseStat
            "special-defense" -> spDefense = baseStat
            "speed" -> speed = baseStat
          }
        }
      }
    }

    // Physical dimensions & base exp
    val height = if (obj.has("height") && !obj.isNull("height")) obj.optInt("height", -1).takeIf { it >= 0 } else fallback?.height
    val weight = if (obj.has("weight") && !obj.isNull("weight")) obj.optInt("weight", -1).takeIf { it >= 0 } else fallback?.weight
    val baseExp =
      if (obj.has("base_experience") && !obj.isNull("base_experience")) {
        obj.optInt("base_experience", -1).takeIf { it >= 0 }
      } else {
        fallback?.baseExp
      }

    // Sprites (do not fabricate URLs when omitted by API)
    val spritesObj = obj.optJSONObject("sprites")
    val officialArtwork =
      spritesObj
        ?.optJSONObject("other")
        ?.optJSONObject("official-artwork")
        ?.takeIf { !it.isNull("front_default") }
        ?.optString("front_default")
        ?.takeIf { it.startsWith("http") }
    val homeArtwork =
      spritesObj
        ?.optJSONObject("other")
        ?.optJSONObject("home")
        ?.takeIf { !it.isNull("front_default") }
        ?.optString("front_default")
        ?.takeIf { it.startsWith("http") }
    val frontDefault =
      spritesObj
        ?.takeIf { !it.isNull("front_default") }
        ?.optString("front_default")
        ?.takeIf { it.startsWith("http") }

    val spriteUrl = frontDefault ?: fallback?.spriteUrl
    val artworkUrl = officialArtwork ?: homeArtwork ?: frontDefault ?: fallback?.artworkUrl

    // Abilities
    val parsedAbilities = mutableListOf<PokemonAbilityInfo>()
    val abilitiesArr = obj.optJSONArray("abilities")
    if (abilitiesArr != null) {
      for (i in 0 until abilitiesArr.length()) {
        val abObj = abilitiesArr.optJSONObject(i) ?: continue
        val rawName =
          abObj.optJSONObject("ability")?.optString("name")
            ?: abObj.optString("name", "")
        if (rawName.isNotBlank()) {
          parsedAbilities.add(
            PokemonAbilityInfo(
              name = formatSlug(rawName),
              isHidden = abObj.optBoolean("is_hidden", false),
              slot = abObj.optInt("slot", i + 1),
            )
          )
        }
      }
    }
    val finalAbilities = parsedAbilities.ifEmpty { fallback?.abilities.orEmpty() }

    // Moves (extract level-up learnset metadata when available, otherwise preserve basic move list)
    data class ParsedMoveEntry(val name: String, val learnLevel: Int, val hasLevelUpMeta: Boolean)
    val levelUpEntries = mutableListOf<ParsedMoveEntry>()
    val fallbackEntries = mutableListOf<ParsedMoveEntry>()
    val movesArr = obj.optJSONArray("moves")
    if (movesArr != null) {
      for (i in 0 until movesArr.length()) {
        val mObj = movesArr.optJSONObject(i) ?: continue
        val mName =
          mObj.optJSONObject("move")?.optString("name")
            ?: mObj.optString("name", "")
        if (mName.isBlank()) continue
        val formattedName = formatSlug(mName)
        val detailsArr = mObj.optJSONArray("version_group_details")
        if (detailsArr != null && detailsArr.length() > 0) {
          var minLevelUp: Int? = null
          for (d in 0 until detailsArr.length()) {
            val dObj = detailsArr.optJSONObject(d) ?: continue
            val method = dObj.optJSONObject("move_learn_method")?.optString("name")?.lowercase().orEmpty()
            if (method == "level-up") {
              val rawLv = dObj.optInt("level_learned_at", 1).coerceIn(1, 100)
              minLevelUp = minOf(minLevelUp ?: rawLv, rawLv)
            }
          }
          if (minLevelUp != null) {
            levelUpEntries.add(ParsedMoveEntry(formattedName, minLevelUp, hasLevelUpMeta = true))
          } else if (fallbackEntries.size < 6) {
            fallbackEntries.add(ParsedMoveEntry(formattedName, learnLevel = 1, hasLevelUpMeta = false))
          }
        } else if (fallbackEntries.size < 6) {
          fallbackEntries.add(ParsedMoveEntry(formattedName, learnLevel = 1, hasLevelUpMeta = false))
        }
      }
    }

    val chosenParsedMoves =
      if (levelUpEntries.isNotEmpty()) {
        levelUpEntries
          .distinctBy { it.name.lowercase() }
          .sortedWith(compareBy<ParsedMoveEntry> { it.learnLevel }.thenBy { it.name })
          .take(24)
      } else {
        fallbackEntries.distinctBy { it.name.lowercase() }.take(6)
      }

    val moves =
      if (fallback != null && fallback.learnableMoves.isNotEmpty()) {
        fallback.learnableMoves
      } else if (chosenParsedMoves.isNotEmpty()) {
        val movePrimaryType = primaryType ?: "normal"
        chosenParsedMoves.mapIndexed { idx, entry ->
          PokemonMove(
            name = entry.name,
            type = if (idx == 0) movePrimaryType else (secondaryType ?: movePrimaryType),
            power = 45 + (idx % 4) * 15,
            accuracy = 95,
            maxPp = 20,
            currentPp = 20,
            category = if (idx % 2 == 0) "Physical" else "Special",
            description = "",
            learnLevel = entry.learnLevel,
          )
        }
      } else {
        emptyList()
      }

    return PokemonSpecies(
      id = id,
      name = name,
      primaryType = primaryType,
      secondaryType = secondaryType,
      baseHp = hp ?: fallback?.baseHp,
      baseAttack = attack ?: fallback?.baseAttack,
      baseDefense = defense ?: fallback?.baseDefense,
      baseSpecialAttack = spAttack ?: fallback?.baseSpecialAttack,
      baseSpecialDefense = spDefense ?: fallback?.baseSpecialDefense,
      baseSpeed = speed ?: fallback?.baseSpeed,
      height = height,
      weight = weight,
      spriteUrl = spriteUrl,
      artworkUrl = artworkUrl,
      baseExp = baseExp,
      catchRate = fallback?.catchRate,
      evolvesToId = fallback?.evolvesToId,
      evolvesToName = fallback?.evolvesToName,
      evolveLevel = fallback?.evolveLevel,
      abilities = finalAbilities,
      abilityDescription = fallback?.abilityDescription.orEmpty(),
      description = fallback?.description,
      learnableMoves = moves,
      evolutions = fallback?.evolutions.orEmpty(),
      isCatalogSynced = true,
      isDetailSynced = true,
      lastUpdated = System.currentTimeMillis(),
    )
  }

  fun parseMoveDetail(raw: String, fallbackName: String): PokemonMove? {
    val obj = unwrapObject(raw) ?: return null
    val rawName = obj.optString("name", fallbackName).ifBlank { fallbackName }
    val displayName = formatSlug(rawName)
    val type =
      obj.optJSONObject("type")?.optString("name")?.lowercase()
        ?: obj.optString("type", "normal").lowercase()
    val power = obj.optInt("power", 55).let { if (it <= 0) 40 else it }
    val accuracy = obj.optInt("accuracy", 95).let { if (it <= 0) 100 else it }
    val pp = obj.optInt("pp", 20).let { if (it <= 0) 20 else it }
    val damageClass =
      obj.optJSONObject("damage_class")?.optString("name")?.replaceFirstChar { it.uppercase() }
        ?: "Physical"

    val flavor = extractEnglishFlavorOrEffect(obj)
    return PokemonMove(
      name = displayName,
      type = type,
      power = power,
      accuracy = accuracy,
      maxPp = pp,
      currentPp = pp,
      category = damageClass,
      description = flavor,
    )
  }

  fun parseAbilityDetail(raw: String): String {
    val obj = unwrapObject(raw) ?: return ""
    return extractEnglishFlavorOrEffect(obj)
  }

  private fun extractEnglishFlavorOrEffect(obj: JSONObject): String {
    val effectEntries = obj.optJSONArray("effect_entries")
    if (effectEntries != null) {
      for (i in 0 until effectEntries.length()) {
        val entry = effectEntries.optJSONObject(i) ?: continue
        val lang = entry.optJSONObject("language")?.optString("name")
        if (lang == "en" || lang.isNullOrBlank()) {
          val shortEff = entry.optString("short_effect", "").ifBlank { entry.optString("effect", "") }
          if (shortEff.isNotBlank()) return shortEff.replace("\n", " ").trim()
        }
      }
    }
    val flavorEntries = obj.optJSONArray("flavor_text_entries")
    if (flavorEntries != null) {
      for (i in 0 until flavorEntries.length()) {
        val entry = flavorEntries.optJSONObject(i) ?: continue
        val lang = entry.optJSONObject("language")?.optString("name")
        if (lang == "en" || lang.isNullOrBlank()) {
          val text = entry.optString("flavor_text", "")
          if (text.isNotBlank()) return text.replace("\n", " ").trim()
        }
      }
    }
    return obj.optString("description", "")
  }
}
