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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.MenuBook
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.SapphireSky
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

  // 8x8 cozy interior layout
  // W = Back wall + windows, B = Bed, T = TV/PC console, K = Bookshelf,
  // D = Dining table, P = Potted plant, E = Exit welcome mat, . = Oak floor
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
            tint = GoldenCompass,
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
        // Interior Dialogue / Room Info Banner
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

        // Interactive 8x8 House Interior Canvas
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

        // D-Pad + Interior Quick Action Buttons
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
                  Icon(Icons.Filled.Home, contentDescription = null, tint = GoldenCompass, modifier = Modifier.size(20.dp))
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

private fun DrawScope.drawInteriorFloorAndWalls(
  roomGrid: List<String>,
  biome: NatureBiome,
  tw: Float,
  th: Float,
  pulse: Float,
) {
  val wallTopColor =
    when (biome) {
      NatureBiome.COASTAL_PALM -> Color(0xFFE0F2FE)
      NatureBiome.MYSTIC_RUINS, NatureBiome.CAVE_GLOW -> Color(0xFF334155)
      NatureBiome.ALPINE_MOUNTAIN -> Color(0xFFFEF3C7)
      NatureBiome.EMBER_VOLCANIC -> Color(0xFF44403C)
      NatureBiome.LUSH_FOREST -> Color(0xFFFEF3C7)
    }

  for (y in roomGrid.indices) {
    for (x in roomGrid[y].indices) {
      val left = x * tw
      val top = y * th
      val ch = roomGrid[y][x]
      if (ch == 'W' && (y == 0 || y == 7 || x == 0 || x == 7)) {
        if (y == 0) {
          // Interior North Wainscoting Wall
          drawRect(wallTopColor, Offset(left, top), Size(tw + 0.5f, th * 0.72f))
          drawRect(Color(0xFF92400E), Offset(left, top + th * 0.72f), Size(tw + 0.5f, th * 0.28f))
          drawLine(Color(0xFF451A03), Offset(left, top + th * 0.72f), Offset(left + tw, top + th * 0.72f), 2f)
        } else {
          // Timber border walls
          drawRect(Color(0xFF3F2312), Offset(left, top), Size(tw + 0.5f, th + 0.5f))
          drawRect(Color(0xFF5C341C), Offset(left + 2f, top + 2f), Size(tw - 4f, th - 4f))
        }
      } else {
        // Warm Oak Hardwood Floor Planks
        val plankLight = if ((x + y) % 2 == 0) Color(0xFFD6A876) else Color(0xFFC99763)
        drawRect(plankLight, Offset(left, top), Size(tw + 0.5f, th + 0.5f))
        drawLine(Color(0xFF9C6B3B).copy(alpha = 0.45f), Offset(left, top + th * 0.5f), Offset(left + tw, top + th * 0.5f), 1.3f)
        drawLine(Color(0xFF9C6B3B).copy(alpha = 0.35f), Offset(left + tw * 0.5f, top), Offset(left + tw * 0.5f, top + th), 1f)
      }
    }
  }

  // Sunlit Back Windows at tiles (2,0) & (5,0) casting diagonal light shafts
  listOf(2, 5).forEach { wx ->
    val wLeft = wx * tw + tw * 0.16f
    val wTop = th * 0.14f
    val wW = tw * 0.68f
    val wH = th * 0.48f
    drawRoundRect(Color(0xFF5C2D0C), Offset(wLeft - 2f, wTop - 2f), Size(wW + 4f, wH + 4f), CornerRadius(3f, 3f))
    drawRect(Color(0xFFBAE6FD), Offset(wLeft, wTop), Size(wW, wH))
    drawLine(Color(0xFF5C2D0C), Offset(wLeft + wW * 0.5f, wTop), Offset(wLeft + wW * 0.5f, wTop + wH), 1.5f)
    // Sunlight beam onto floor
    val beam =
      Path().apply {
        moveTo(wLeft, th)
        lineTo(wLeft + wW, th)
        lineTo(wLeft + wW + tw * 0.35f, th * 2.5f)
        lineTo(wLeft + tw * 0.25f, th * 2.5f)
        close()
      }
    drawPath(beam, Color(0xFFFEF08A).copy(alpha = 0.18f))
  }

  // Exit Welcome Mat at (3,7)
  val eLeft = 3 * tw
  val eTop = 7 * th
  drawRect(Color(0xFFC99763), Offset(eLeft, eTop), Size(tw, th))
  drawRoundRect(CrimsonOrb, Offset(eLeft + tw * 0.10f, eTop + th * 0.18f), Size(tw * 0.80f, th * 0.64f), CornerRadius(5f, 5f))
  drawRoundRect(
    color = GoldenCompass.copy(alpha = pulse),
    topLeft = Offset(eLeft + tw * 0.10f, eTop + th * 0.18f),
    size = Size(tw * 0.80f, th * 0.64f),
    cornerRadius = CornerRadius(5f, 5f),
    style = Stroke(2.2f),
  )
}

private fun DrawScope.drawCentralPokeballRug(tw: Float, th: Float) {
  val left = 2.15f * tw
  val top = 3.15f * th
  val w = 3.7f * tw
  val h = 2.7f * th
  drawRoundRect(Color(0xFF991B1B), Offset(left, top), Size(w, h), CornerRadius(12f, 12f))
  drawRoundRect(Color(0xFFDC2626), Offset(left + 4f, top + 4f), Size(w - 8f, h - 8f), CornerRadius(10f, 10f))
  val cx = left + w / 2f
  val cy = top + h / 2f
  drawCircle(Color.White, tw * 0.42f, Offset(cx, cy))
  drawArc(CrimsonOrb, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - tw * 0.42f, cy - tw * 0.42f), size = Size(tw * 0.84f, tw * 0.84f))
  drawLine(Color(0xFF1E293B), Offset(cx - tw * 0.42f, cy), Offset(cx + tw * 0.42f, cy), 3.5f)
  drawCircle(Color.White, tw * 0.14f, Offset(cx, cy))
  drawCircle(Color(0xFF1E293B), tw * 0.14f, Offset(cx, cy), style = Stroke(2.4f))
}

private fun DrawScope.drawInteriorFurniture(
  roomGrid: List<String>,
  biome: NatureBiome,
  tw: Float,
  th: Float,
  highlightedCoord: Pair<Int, Int>?,
  pulse: Float,
) {
  for (y in roomGrid.indices) {
    for (x in roomGrid[y].indices) {
      val left = x * tw
      val top = y * th
      val isHi = highlightedCoord != null && highlightedCoord.first == x && highlightedCoord.second == y
      when (roomGrid[y][x]) {
        'B' -> {
          // Cozy Bed spanning (1,2)-(1,3)
          drawRoundRect(Color(0xFF78350F), Offset(left + tw * 0.12f, top + th * 0.08f), Size(tw * 0.76f, th * 0.86f), CornerRadius(6f, 6f))
          if (y == 2) {
            // Pillow head of bed
            drawRoundRect(Color(0xFFF8FAFC), Offset(left + tw * 0.22f, top + th * 0.18f), Size(tw * 0.56f, th * 0.36f), CornerRadius(5f, 5f))
            drawRect(CrimsonOrb, Offset(left + tw * 0.16f, top + th * 0.58f), Size(tw * 0.68f, th * 0.38f))
          } else {
            drawRoundRect(CrimsonOrb, Offset(left + tw * 0.16f, top + th * 0.04f), Size(tw * 0.68f, th * 0.80f), CornerRadius(5f, 5f))
          }
        }
        'K' -> {
          // Bookshelf
          drawRoundRect(Color(0xFF5C2D0C), Offset(left + tw * 0.08f, top + th * 0.10f), Size(tw * 0.84f, th * 0.82f), CornerRadius(4f, 4f))
          drawRect(Color(0xFFEF4444), Offset(left + tw * 0.16f, top + th * 0.20f), Size(tw * 0.14f, th * 0.22f))
          drawRect(Color(0xFF3B82F6), Offset(left + tw * 0.34f, top + th * 0.20f), Size(tw * 0.14f, th * 0.22f))
          drawRect(Color(0xFF22C55E), Offset(left + tw * 0.52f, top + th * 0.20f), Size(tw * 0.14f, th * 0.22f))
          drawRect(Color(0xFFFACC15), Offset(left + tw * 0.20f, top + th * 0.56f), Size(tw * 0.48f, th * 0.20f))
        }
        'T' -> {
          // Retro Console & Monitor
          drawRoundRect(Color(0xFF334155), Offset(left + tw * 0.12f, top + th * 0.16f), Size(tw * 0.76f, th * 0.64f), CornerRadius(5f, 5f))
          drawRect(
            brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))),
            topLeft = Offset(left + tw * 0.20f, top + th * 0.24f),
            size = Size(tw * 0.60f, th * 0.38f),
          )
          drawCircle(EmeraldMeadow.copy(alpha = pulse), tw * 0.05f, Offset(left + tw * 0.76f, top + th * 0.70f))
        }
        'D' -> {
          // Oak Dining Table
          drawRoundRect(Color(0xFF78350F), Offset(left + tw * 0.06f, top + th * 0.16f), Size(tw * 0.88f, th * 0.70f), CornerRadius(6f, 6f))
          drawRoundRect(Color(0xFFB45309), Offset(left + tw * 0.12f, top + th * 0.20f), Size(tw * 0.76f, th * 0.44f), CornerRadius(4f, 4f))
        }
        'P' -> {
          // Potted House Fern
          drawRoundRect(Color(0xFFB45309), Offset(left + tw * 0.28f, top + th * 0.56f), Size(tw * 0.44f, th * 0.30f), CornerRadius(4f, 4f))
          drawCircle(Color(0xFF15803D), tw * 0.24f, Offset(left + tw * 0.50f, top + th * 0.40f))
          drawCircle(Color(0xFF4ADE80), tw * 0.16f, Offset(left + tw * 0.44f, top + th * 0.34f))
        }
      }
      if (isHi) {
        drawRoundRect(
          color = GoldenCompass.copy(alpha = pulse),
          topLeft = Offset(left + 2f, top + 2f),
          size = Size(tw - 4f, th - 4f),
          cornerRadius = CornerRadius(6f, 6f),
          style = Stroke(2.8f),
        )
      }
    }
  }
}
