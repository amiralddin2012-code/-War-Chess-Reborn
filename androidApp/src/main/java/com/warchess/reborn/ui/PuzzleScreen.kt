package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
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
import com.warchess.reborn.game.PuzzleViewModel
import com.warchess.reborn.puzzles.Puzzle
import com.warchess.reborn.puzzles.PuzzleLibrary
import com.warchess.reborn.ui.theme.*

@Composable
fun PuzzleListScreen(onSelect: (Puzzle) -> Unit, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(PurpleDeep)) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Gold) }
                Text("🧩 ألغاز كش مات", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PuzzleLibrary.all) { p ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .background(PurpleMid.copy(alpha = 0.5f))
                            .clickable { onSelect(p) }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(Gold),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${p.mateIn}", color = PurpleDeep,
                                fontWeight = FontWeight.Black, fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(p.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("كش مات في ${p.mateIn} نقلة",
                                color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PuzzlePlayScreen(vm: PuzzleViewModel, onBack: () -> Unit) {
    val s = vm.state
    val puzzle = s.puzzle ?: return
    Box(
        modifier = Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(PurpleMid, PurpleDeep)))
    ) {
        Row(modifier = Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.35f)).padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                BoardView(
                    pieces = s.board,
                    selected = s.selected,
                    highlights = s.highlights,
                    lastMove = null,
                    flipped = s.solverColor == PieceColor.BLACK,
                    onTap = { vm.tapSquare(it) },
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.width(280.dp).fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.55f)).padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("🧩 ${puzzle.title}", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("كش مات في ${puzzle.mateIn} نقلة",
                        color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(s.message,
                        color = if (s.solved) Success else Color.White,
                        fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    if (puzzle.hint.isNotEmpty() && !s.solved) {
                        Spacer(Modifier.height(12.dp))
                        Text("💡 ${puzzle.hint}",
                            color = Highlight, fontSize = 12.sp)
                    }
                    if (s.solved) {
                        Spacer(Modifier.height(12.dp))
                        Text("الحل:", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(s.solutionMoves.joinToString(" → "),
                            color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!s.solved && !s.solutionShown) {
                        OutlinedButton(onClick = { vm.showSolution() }, modifier = Modifier.fillMaxWidth()) {
                            Text("👁 إظهار الحل", color = Color.White)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.reset() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Refresh, null, tint = Gold)
                        }
                        OutlinedButton(onClick = { vm.nextPuzzle() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.SkipNext, null, tint = Gold)
                        }
                        OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Danger)
                        }
                    }
                }
            }
        }
    }
}
