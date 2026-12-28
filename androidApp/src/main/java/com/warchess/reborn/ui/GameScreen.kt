package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warchess.reborn.engine.GameStatus
import com.warchess.reborn.engine.PieceType
import com.warchess.reborn.game.GameViewModel
import com.warchess.reborn.ui.theme.*

@Composable
fun GameScreen(vm: GameViewModel, onExit: () -> Unit) {
    val s = vm.state
    val arenaIds = listOf("desert", "enchanted_forest", "frozen_wastes", "graveyard", "catacombs", "sky_sanctum")
    val arenaLabels = listOf("الصحراء", "الغابة", "الجليد", "المقبرة", "السراديب", "الحرم السماوي")
    val factionPairs = listOf(
        "celestial" to "infernal",
        "emerald" to "shadow",
        "frostborn" to "crimson",
        "royal" to "bone",
        "stormweaver" to "plague"
    )
    val factionLabels = listOf("السماوي / الجحيمي", "الزمرد / الظلال", "الجليد / القرمزي", "الملكي / العظمي", "العاصفة / الطاعون")
    var arenaIndex by remember { mutableStateOf(5) }
    var factionIndex by remember { mutableStateOf(0) }
    val activeFactions = factionPairs[factionIndex]
    val statusText = when (s.status) {
        GameStatus.CHECK -> "⚠ كش!"
        GameStatus.CHECKMATE -> if (s.turn == s.playerColor) "✖ خسرت" else "★ فزت!"
        GameStatus.STALEMATE -> "تعادل"
        GameStatus.DRAW_50MOVE -> "تعادل 50 نقلة"
        else -> if (s.isThinking) "🤖 يفكر..." else if (s.turn == s.playerColor) "🔵 دورك" else "🔴 دور الخصم"
    }
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(PurpleMid, PurpleDeep)))
    ) {
        val compact = maxWidth < 680.dp
        if (compact) {
            Column(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("WAR CHESS REBORN", color = Gold, fontSize = 15.sp, fontWeight = FontWeight.Black)
                        Text(statusText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { vm.undo() }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Icon(Icons.Default.Undo, contentDescription = "تراجع", tint = Gold)
                        }
                        OutlinedButton(onClick = onExit, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "خروج", tint = Danger)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { arenaIndex = (arenaIndex + 1) % arenaIds.size },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) { Text("الساحة: ${arenaLabels[arenaIndex]}", fontSize = 10.sp, maxLines = 1) }
                    OutlinedButton(
                        onClick = { factionIndex = (factionIndex + 1) % factionPairs.size },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) { Text("الفصيل: ${factionLabels[factionIndex]}", fontSize = 10.sp, maxLines = 1) }
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(2.dp)
                ) {
                    FilamentGameView(
                        modifier = Modifier.fillMaxSize(),
                        flipped = s.vsAI && s.playerColor == com.warchess.reborn.engine.Color.BLACK,
                        board = s.board,
                        selected = s.selected,
                        legalSquares = s.highlights,
                        lastMove = s.lastMove,
                        arenaId = arenaIds[arenaIndex],
                        whiteFaction = activeFactions.first,
                        blackFaction = activeFactions.second,
                        onSquareTap = vm::tapSquare
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp, max = 54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.4f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("النقلات: ${s.moveHistory.takeLast(3).joinToString("  ")}", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, maxLines = 2, modifier = Modifier.weight(1f))
                    Text("${s.moveHistory.size}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(4.dp)
                ) {
                    FilamentGameView(
                        modifier = Modifier.fillMaxSize(),
                        flipped = s.vsAI && s.playerColor == com.warchess.reborn.engine.Color.BLACK,
                        board = s.board,
                        selected = s.selected,
                        legalSquares = s.highlights,
                        lastMove = s.lastMove,
                        arenaId = arenaIds[arenaIndex],
                        whiteFaction = activeFactions.first,
                        blackFaction = activeFactions.second,
                        onSquareTap = vm::tapSquare
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(
                    modifier = Modifier.width(240.dp).fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("WAR CHESS", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("REBORN", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { arenaIndex = (arenaIndex + 1) % arenaIds.size },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) { Text("ساحة القتال: ${arenaLabels[arenaIndex]}", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = { factionIndex = (factionIndex + 1) % factionPairs.size },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) { Text("الفصائل: ${factionLabels[factionIndex]}", fontSize = 11.sp) }
                        Spacer(Modifier.height(12.dp))
                        Text(statusText, color = if (s.status == GameStatus.CHECKMATE) Gold else Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Text("النقلات:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().height(180.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.35f))
                                .padding(8.dp)
                        ) {
                            val last = s.moveHistory.takeLast(10)
                            last.forEachIndexed { i, move ->
                                Text("${s.moveHistory.size - last.size + i + 1}. $move", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.undo() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Undo, contentDescription = "تراجع", tint = Gold)
                        }
                        OutlinedButton(onClick = onExit, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "خروج", tint = Danger)
                        }
                    }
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
