package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.OwnedPokemon
import com.example.ui.components.NatureBiome
import com.example.ui.theme.CrimsonOrb
import com.example.ui.theme.EmeraldMeadow
import com.example.ui.theme.GoldenCompass
import com.example.ui.theme.adaptiveAccent
import com.example.world.FacingDirection
import com.example.world.TrainerSpriteSheet
import kotlin.math.abs
import kotlin.math.floor

private enum class InteriorObject(val label: String) {
  BED("Rest & Heal"),
  BOOKSHELF("Read Journal"),
  TV_PC("Check Status"),
  EXIT_MAT("Exit House"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseInteriorScreen(
  title: String,
  subtitle: String,
  biome: NatureBiome,
  trainerName: String,
  party: List<OwnedPokemon>,
  badges: Int,
  snackbarHostState: SnackbarHostState,
  onRestAndHeal: () -> Unit,
  onShowMessage: (String) -> Unit,
  onExit: () -> Unit,
) {
  BackHandler(onBack = onExit)

  val roomGrid =
    remember {
      listOf(
        "WWWWWWWW",
        "W..TK..W",
        "WB....PW",
        "WB.....W",
        "W..DD..W",
        "W......W",
        "WP....PW",
        "WWWEWWWW",
      )
    }
  val rows = roomGrid.size
  val cols = roomGrid.first().length

  var playerX by remember { mutableIntStateOf(3) }
  var playerY by remember { mutableIntStateOf(6) }
  var facing by remember { mutableStateOf(FacingDirection.UP) }
  var isMoving by remember { mutableStateOf(false) }
  var walkToggle by remember { mutableStateOf(false) }
  var dialogueNote by remember {
    mutableStateOf("Welcome home, $trainerName! Rest in the bed to restore your party, read the trainer journal, or step onto the doorway mat to exit.")
  }

  fun isWalkable(x: Int, y: Int): Boolean {
    if (y !in roomGrid.indices || x !in roomGrid[y].indices) return false
    return when (roomGrid[y][x]) {
      '.', 'E' -> true
      else -> false
    }
  }

  fun objectAt(x: Int, y: Int): Pair<InteriorObject, Pair<Int, Int>>? {
    if (y !in roomGrid.indices || x !in roomGrid[y].indices) return null
    return when (roomGrid[y][x]) {
      'B' -> InteriorObject.BED to (x to y)
      'K' -> InteriorObject.BOOKSHELF to (x to y)
      'T' -> InteriorObject.TV_PC to (x to y)
      'E' -> InteriorObject.EXIT_MAT to (x to y)
      else -> null
    }
  }

  fun findNearby(): Pair<InteriorObject, Pair<Int, Int>>? {
    if (roomGrid[playerY][playerX] == 'E') {
      return InteriorObject.EXIT_MAT to (playerX to playerY)
    }
    val (fdx, fdy) =
      when (facing) {
        FacingDirection.UP -> 0 to -1
        FacingDirection.DOWN -> 0 to 1
        FacingDirection.LEFT -> -1 to 0
        FacingDirection.RIGHT -> 1 to 0
      }
    objectAt(playerX + fdx, playerY + fdy)?.let { return it }
    val neighbors = listOf(playerX to (playerY - 1), playerX to (playerY + 1), (playerX - 1) to playerY, (playerX + 1) to playerY)
    for ((nx, ny) in neighbors) {
      objectAt(nx, ny)?.let { return it }
    }
    return null
  }

  val nearby = remember(playerX, playerY, facing) { findNearby() }

  fun interactWith(target: InteriorObject) {
    when (target) {
      InteriorObject.BED -> {
        onRestAndHeal()
        dialogueNote = "After a peaceful rest in the warm bed, all ${party.size} party Pokémon are back at peak strength!"
      }
      InteriorObject.BOOKSHELF -> {
        val tip = "Trainer Journal: Super-effective moves deal 2x damage, and catching injured wild Pokémon boosts your Poké Ball odds."
        dialogueNote = tip
        onShowMessage(tip)
      }
      InteriorObject.TV_PC -> {
        val aliveCount = party.count { !it.isFainted }
        val statusMsg = "Home PC & Weather Report: Trainer $trainerName • $badges Regional Badges • $aliveCount/${party.size} Pokémon ready."
        dialogueNote = statusMsg
        onShowMessage(statusMsg)
      }
      InteriorObject.EXIT_MAT -> onExit()
    }
  }

  fun move(dx: Int, dy: Int) {
    facing =
      when {
        dx > 0 -> FacingDirection.RIGHT
        dx < 0 -> FacingDirection.LEFT
        dy > 0 -> FacingDirection.DOWN
        else -> FacingDirection.UP
      }
    val nx = playerX + dx
    val ny = playerY + dy
    if (isWalkable(nx, ny)) {
      playerX = nx
      playerY = ny
      walkToggle = !walkToggle
      isMoving = false
      if (roomGrid[ny][nx] == 'E') {
        onExit()
      }
    } else {
      isMoving = false
    }
  }

  val animX by animateFloatAsState(targetValue = playerX.toFloat(), animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f), label = "int_x")
  val animY by animateFloatAsState(targetValue = playerY.toFloat(), animationSpec = spring(stiffness = 460f, dampingRatio = 0.88f), label = "int_y")
  val pulse by rememberInfiniteTransition(label = "int_pulse").animateFloat(
    initialValue = 0.55f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(tween(1050), RepeatMode.Reverse),
    label = "int_pulse_val",
  )

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      CenterAlignedTopAppBar(
        title = {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onExit,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("house_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit House")
          }
        },
        actions = {
          Icon(
            imageVector = Icons.Filled.Home,
            contentDescription = null,
            tint = adaptiveAccent(GoldenCompass),
            modifier = Modifier.padding(end = 14.dp),
          )
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, GoldenCompass.copy(alpha = 0.45f)),
        ) {
          Text(
            text = dialogueNote,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp),
          )
        }

        Card(
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
          elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
          modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        ) {
          Canvas(
            modifier =
              Modifier.fillMaxSize()
                .testTag("house_interior_canvas")
                .pointerInput(Unit) {
                  detectTapGestures { offset ->
                    val tw = size.width / cols.toFloat()
                    val th = size.height / rows.toFloat()
                    val tx = floor(offset.x / tw).toInt().coerceIn(0, cols - 1)
                    val ty = floor(offset.y / th).toInt().coerceIn(0, rows - 1)
                    val dx = tx - playerX
                    val dy = ty - playerY
                    val target = objectAt(tx, ty)?.first
                    when {
                      dx == 0 && dy == 0 -> nearby?.first?.let { interactWith(it) }
                      abs(dx) + abs(dy) == 1 && target != null -> {
                        facing =
                          when {
                            dx > 0 -> FacingDirection.RIGHT
                            dx < 0 -> FacingDirection.LEFT
                            dy > 0 -> FacingDirection.DOWN
                            else -> FacingDirection.UP
                          }
                        interactWith(target)
                      }
                      abs(dx) >= abs(dy) && dx != 0 -> move(if (dx > 0) 1 else -1, 0)
                      dy != 0 -> move(0, if (dy > 0) 1 else -1)
                    }
                  }
                }
          ) {
            val tw = size.width / cols.toFloat()
            val th = size.height / rows.toFloat()

            drawInteriorFloorAndWalls(roomGrid, biome, tw, th, pulse)
            drawCentralPokeballRug(tw, th)
            drawInteriorFurniture(roomGrid, biome, tw, th, nearby?.second, pulse)

            TrainerSpriteSheet.drawCharacterFrame(
              drawScope = this,
              sheet = TrainerSpriteSheet.playerSheet,
              direction = facing,
              frameCol = if (walkToggle) 1 else 0,
              tileLeft = animX * tw,
              tileTop = animY * th,
              tileWidth = tw,
              tileHeight = th,
            )
          }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val isCompact = maxWidth < 460.dp
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              HoldableDPadButton(Icons.Filled.KeyboardArrowUp, "Up", "house_dpad_up", { move(0, -1) }, { isMoving = false })
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HoldableDPadButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Left", "house_dpad_left", { move(-1, 0) }, { isMoving = false })
                Box(
                  modifier = Modifier.size(50.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Filled.Home, contentDescription = null, tint = adaptiveAccent(GoldenCompass), modifier = Modifier.size(20.dp))
                }
                HoldableDPadButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Right", "house_dpad_right", { move(1, 0) }, { isMoving = false })
              }
              HoldableDPadButton(Icons.Filled.KeyboardArrowDown, "Down", "house_dpad_down", { move(0, 1) }, { isMoving = false })
            }

            Column(
              modifier = Modifier.weight(1f).padding(start = if (isCompact) 12.dp else 18.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { nearby?.first?.let { interactWith(it) } },
                enabled = nearby != null,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp).testTag("house_interact_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonOrb),
              ) {
                Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = nearby?.first?.label ?: "Interact",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Button(
                onClick = { interactWith(InteriorObject.BED) },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("house_rest_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMeadow, contentColor = Color(0xFF06201D)),
              ) {
                Icon(Icons.Filled.Bed, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Rest & Heal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }

              OutlinedButton(
                onClick = onExit,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("house_exit_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.medium,
              ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Exit House", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }
    }
  }
}
