package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.warchess.reborn.engine.Color as PieceColor
import com.warchess.reborn.engine.GameStatus
import com.warchess.reborn.engine.PieceType
import com.warchess.reborn.game.GameViewModel
import com.warchess.reborn.ui.theme.*

@Composable
fun GameScreen(vm: GameViewModel, onExit: () -> Unit) {
    val s = vm.state
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(PurpleMid, PurpleDeep)))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f).fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                BoardView(
                    pieces = s.board,
                    selected = s.selected,
                    highlights = s.highlights,
                    lastMove = s.lastMove,
                    flipped = s.vsAI && s.playerColor == PieceColor.BLACK,
                    onTap = { vm.tapSquare(it) },
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier
                    .width(260.dp).fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("WAR CHESS", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("REBORN", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    val statusText = when (s.status) {
                        GameStatus.CHECK -> "⚠ كش!"
                        GameStatus.CHECKMATE -> if (s.turn == s.playerColor) "✖ خسرت" else "★ فزت!"
                        GameStatus.STALEMATE -> "تعادل"
                        GameStatus.DRAW_50MOVE -> "تعادل 50 نقلة"
                        else -> if (s.isThinking) "🤖 يفكر..." else if (s.turn == s.playerColor) "🔵 دورك" else "🔴 دور الخصم"
                    }
                    Text(statusText, color = if (s.status == GameStatus.CHECKMATE) Gold else Color.White,
                        fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Text("النقلات:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth().height(140.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(8.dp)
                    ) {
                        val last = s.moveHistory.takeLast(10)
                        last.forEachIndexed { i, m ->
                            Text("${s.moveHistory.size - last.size + i + 1}. $m",
                                color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.undo() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Undo, null, tint = Gold)
                    }
                    OutlinedButton(onClick = onExit, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.ExitToApp, null, tint = Danger)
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
                        listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { t ->
                            Button(onClick = { vm.choosePromotion(t) }) {
                                Text(t.symbol, fontSize = 28.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
