package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.warchess.reborn.engine.Color as PieceColor
import com.warchess.reborn.engine.GameStatus
import com.warchess.reborn.engine.Piece
import com.warchess.reborn.engine.PieceType
import com.warchess.reborn.game.GameViewModel
import com.warchess.reborn.sound.BackgroundMusicEngine
import com.warchess.reborn.ui.theme.*

private enum class BoardDisplayMode { BOTH, THREE_D, TWO_D }

@Composable
fun GameScreen(vm: GameViewModel, onExit: () -> Unit) {
    val context = LocalContext.current
    val musicEngine = remember(context) { BackgroundMusicEngine(context.applicationContext) }
    var musicEnabled by remember { mutableStateOf(true) }
    var musicVolume by remember { mutableStateOf(0.22f) }
    LaunchedEffect(musicEnabled) {
        if (musicEnabled) musicEngine.start() else musicEngine.stop()
    }
    LaunchedEffect(musicVolume) { musicEngine.setVolume(musicVolume) }
    DisposableEffect(musicEngine) {
        onDispose { musicEngine.release() }
    }
    val s = vm.state
    val arenaIds = listOf(
        "desert", "enchanted_forest", "frozen_wastes", "graveyard", "catacombs", "sky_sanctum",
        "jungle_sanctuaries", "ancient_temples", "dragon_cave", "volcanic_lava", "ruined_castle"
    )
    val arenaLabels = listOf(
        "الصحراء", "الغابة المسحورة", "الأراضي الجليدية", "المقبرة", "السراديب", "الحرم السماوي",
        "ملاذات الأدغال", "المعابد القديمة", "كهف التنين", "حمم البركان", "القلعة المدمرة"
    )
    var arenaIndex by remember { mutableStateOf(0) }
    var boardMode by remember { mutableStateOf(BoardDisplayMode.BOTH) }
    val activeFactions = "white_army" to "dark_army"
    val flipped = s.vsAI && s.playerColor == PieceColor.BLACK
    val statusText = when (s.status) {
        GameStatus.CHECK -> "⚠ كش!"
        GameStatus.CHECKMATE -> if (s.turn == s.playerColor) "✖ خسرت" else "★ فزت!"
        GameStatus.STALEMATE -> "تعادل"
        GameStatus.DRAW_50MOVE -> "تعادل 50 نقلة"
        GameStatus.DRAW_INSUFFICIENT -> "تعادل: قطع غير كافية"
        else -> if (s.isThinking) "🤖 يفكر..." else if (s.turn == s.playerColor) "🔵 دورك" else "🔴 دور الخصم"
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
            .safeDrawingPadding()
            .background(Brush.radialGradient(listOf(PurpleMid, PurpleDeep)))
    ) {
        val compact = maxWidth < 680.dp
        val landscape = maxWidth > maxHeight
        // In landscape, allocate the remaining viewport to the battlefield instead
        // of forcing a tall scrollable page that clips the audio controls.
        val tacticalInsetWidth = (maxWidth * 0.24f).coerceIn(112.dp, 210.dp)
        val stageHeight = minOf(
            maxWidth * (9f / 16f),
            (maxHeight - if (compact) 150.dp else 175.dp).coerceAtLeast(120.dp)
        )
        Column(
            modifier = Modifier.fillMaxSize()
                .then(if (landscape) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(if (compact) 6.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (landscape) 5.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("WAR CHESS REBORN", color = Gold, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    Text(statusText, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { vm.undo() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Icon(Icons.Default.Undo, contentDescription = "تراجع", tint = Gold) }
                    OutlinedButton(
                        onClick = onExit,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Icon(Icons.Default.ExitToApp, contentDescription = "خروج", tint = Danger) }
                }
            }

            // Both boards are live views of the exact same GameViewModel position.
            if (!landscape) Text("طريقة عرض الرقعتين", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BoardModeButton("2D + 3D", boardMode == BoardDisplayMode.BOTH, Modifier.weight(1f)) {
                    boardMode = BoardDisplayMode.BOTH
                }
                BoardModeButton("3D فقط", boardMode == BoardDisplayMode.THREE_D, Modifier.weight(1f)) {
                    boardMode = BoardDisplayMode.THREE_D
                }
                BoardModeButton("2D فقط", boardMode == BoardDisplayMode.TWO_D, Modifier.weight(1f)) {
                    boardMode = BoardDisplayMode.TWO_D
                }
            }

            OutlinedButton(
                onClick = { arenaIndex = (arenaIndex + 1) % arenaIds.size },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("ساحة القتال: ${arenaLabels[arenaIndex]}", fontSize = 12.sp, maxLines = 1)
            }

            when (boardMode) {
                BoardDisplayMode.BOTH -> Box(
                    modifier = if (landscape) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth().height(stageHeight)
                ) {
                    // Main battlefield fills the available landscape viewport.
                    FilamentGameView(
                        modifier = Modifier.fillMaxSize(),
                        flipped = flipped,
                        board = s.board,
                        selected = s.selected,
                        legalSquares = s.highlights,
                        lastMove = s.lastMove,
                        battleEvent = s.battleEvent,
                        arenaId = arenaIds[arenaIndex],
                        whiteFaction = activeFactions.first,
                        blackFaction = activeFactions.second,
                        onSquareTap = vm::tapSquare
                    )
                    // Reference-style tactical 2D inset: compact, framed, and live.
                    Column(
                        modifier = Modifier.align(Alignment.TopEnd)
                            .padding(8.dp)
                            .widthIn(max = tacticalInsetWidth)
                            .fillMaxWidth(0.58f)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xE817171B))
                            .border(2.dp, Color(0xFFC9A45C), RoundedCornerShape(5.dp))
                            .padding(3.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "TACTICAL 2D",
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFFE2C27B),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        ChessBoard2D(
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                            board = s.board,
                            selected = s.selected,
                            legalSquares = s.highlights,
                            lastMove = s.lastMove,
                            flipped = flipped,
                            miniMap = true,
                            onSquareTap = vm::tapSquare
                        )
                    }
                }
                BoardDisplayMode.THREE_D -> FilamentGameView(
                    modifier = if (landscape) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth().height(stageHeight),
                    flipped = flipped,
                    board = s.board,
                    selected = s.selected,
                    legalSquares = s.highlights,
                    lastMove = s.lastMove,
                    battleEvent = s.battleEvent,
                    arenaId = arenaIds[arenaIndex],
                    whiteFaction = activeFactions.first,
                    blackFaction = activeFactions.second,
                    onSquareTap = vm::tapSquare
                )
                BoardDisplayMode.TWO_D -> Box(
                    modifier = if (landscape) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    ChessBoard2D(
                        modifier = Modifier.fillMaxWidth(0.72f).aspectRatio(1f),
                        board = s.board,
                        selected = s.selected,
                        legalSquares = s.highlights,
                        lastMove = s.lastMove,
                        flipped = flipped,
                        onSquareTap = vm::tapSquare
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("♫", color = Gold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("الموسيقى", color = Color.White, fontSize = 11.sp)
                Switch(
                    checked = musicEnabled,
                    onCheckedChange = { musicEnabled = it }
                )
                Slider(
                    value = musicVolume,
                    onValueChange = { musicVolume = it },
                    enabled = musicEnabled,
                    modifier = Modifier.weight(1f)
                )
                Text("${(musicVolume * 100).toInt()}%", color = Gold, fontSize = 10.sp)
            }

            if (!landscape) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.4f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "النقلات: ${s.moveHistory.takeLast(4).joinToString("  ")}",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${s.moveHistory.size}",
                        color = Gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                }
        }

        if (s.promotionPending != null) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(PurpleDeep).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("اختر ترقية البيدق", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
                            Button(onClick = { vm.choosePromotion(type) }) {
                                Text(type.symbol, fontSize = 28.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardModeButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 5.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) Gold.copy(alpha = 0.2f) else Color.Transparent,
            contentColor = if (selected) Gold else Color.White
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, if (selected) Gold else Color.White.copy(alpha = 0.35f)
        )
    ) {
        Text(label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun BoardPanel(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, Gold.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            title,
            modifier = Modifier.fillMaxWidth(),
            color = Gold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        content()
    }
}

@Composable
private fun ChessBoard2D(
    modifier: Modifier = Modifier,
    board: List<Piece?>,
    selected: Int?,
    legalSquares: Set<Int>,
    lastMove: Pair<Int, Int>?,
    flipped: Boolean,
    miniMap: Boolean = false,
    onSquareTap: (Int) -> Unit
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(5.dp)).border(2.dp, Color(0xFFB88A4A), RoundedCornerShape(5.dp))
    ) {
        for (displayRow in 0..7) {
            Row(modifier = Modifier.weight(1f)) {
                for (displayFile in 0..7) {
                    val rank = if (flipped) displayRow else 7 - displayRow
                    val file = if (flipped) 7 - displayFile else displayFile
                    val square = rank * 8 + file
                    val piece = board.getOrNull(square)
                    val isLight = (rank + file) % 2 == 1
                    val isSelected = selected == square
                    val isLegal = square in legalSquares
                    val isLastMove = lastMove?.first == square || lastMove?.second == square
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight()
                            .background(
                                when {
                                    isSelected -> Color(0xFFE5C34B)
                                    isLastMove -> if (isLight) Color(0xFFE8D77A) else Color(0xFFB6A64E)
                                    miniMap && isLight -> Color(0xFF77797D)
                                    miniMap -> Color(0xFF17191E)
                                    isLight -> Color(0xFFE8D8B8)
                                    else -> Color(0xFF79563D)
                                }
                            )
                            .clickable { onSquareTap(square) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLegal) {
                            Box(
                                modifier = Modifier.size(if (piece == null) 10.dp else 26.dp)
                                    .border(2.dp, Color(0xFF287A45), CircleShape)
                                    .background(
                                        if (piece == null) Color(0x55287A45) else Color.Transparent,
                                        CircleShape
                                    )
                            )
                        }
                        if (piece != null) {
                            Text(
                                text = piece.type.symbol,
                                color = if (miniMap) {
                                    if (piece.color == PieceColor.WHITE) Color(0xFF3977FF) else Color(0xFFE34B4B)
                                } else if (piece.color == PieceColor.WHITE) Color(0xFFFFFDF4) else Color(0xFF17120F),
                                fontSize = if (miniMap) 12.sp else 29.sp,
                                lineHeight = if (miniMap) 12.sp else 30.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        // Coordinate labels follow the same orientation as the 3D camera.
                        if (!miniMap && (displayRow == 7 || displayFile == 0)) {
                            val coordinate = buildString {
                                if (displayRow == 7) append(('a'.code + file).toChar())
                                if (displayFile == 0) append(rank + 1)
                            }
                            Text(
                                text = coordinate,
                                modifier = Modifier.align(Alignment.BottomStart).padding(2.dp),
                                color = if (isLight) Color(0xFF4A3526) else Color(0xFFE9D9B9),
                                fontSize = 8.sp,
                                lineHeight = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
