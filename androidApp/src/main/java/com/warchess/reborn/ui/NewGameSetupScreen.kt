package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warchess.reborn.engine.Color as PieceColor
import com.warchess.reborn.ui.theme.*

enum class OriginalGameMode { WHITE_VS_COMPUTER, BLACK_VS_COMPUTER, HOT_SEAT, AUTO_BATTLE }

@Composable
fun NewGameSetupScreen(
    onStart: (OriginalGameMode, PieceColor, Int) -> Unit,
    onBack: () -> Unit
) {
    var mode by remember { mutableStateOf(OriginalGameMode.WHITE_VS_COMPUTER) }
    var difficulty by remember { mutableFloatStateOf(5f) }
    var humanColor by remember { mutableStateOf(PieceColor.WHITE) }

    Box(
        Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF51402F), Color(0xFF17120F), Color(0xFF080706))))
    ) {
        Column(
            Modifier.fillMaxWidth().align(Alignment.Center).verticalScroll(rememberScrollState()).padding(20.dp)
                .widthIn(max = 520.dp).background(Color(0xFF211A14).copy(alpha = 0.94f), RoundedCornerShape(8.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("NEW GAME", color = Color(0xFFE7C27A), fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            Text("Game Mode", color = Color.White, fontWeight = FontWeight.Bold)
            val modes = listOf(
                OriginalGameMode.WHITE_VS_COMPUTER to "Single Player — White",
                OriginalGameMode.BLACK_VS_COMPUTER to "Single Player — Dark",
                OriginalGameMode.HOT_SEAT to "Two Players — Same Device",
                OriginalGameMode.AUTO_BATTLE to "Automatic Battle — Computer vs Computer"
            )
            modes.forEach { (value, label) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == value, onClick = { mode = value }, colors = RadioButtonDefaults.colors(selectedColor = Gold))
                    Text(label, color = Color(0xFFE8DCC8), fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Difficulty: ${difficulty.toInt()} / 10", color = Color.White, fontWeight = FontWeight.Bold)
            Slider(
                value = difficulty,
                onValueChange = { difficulty = it },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold)
            )
            Text("The original Windows release offers ten difficulty levels.", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Back") }
                Button(
                    onClick = {
                        humanColor = if (mode == OriginalGameMode.BLACK_VS_COMPUTER) PieceColor.BLACK else PieceColor.WHITE
                        onStart(mode, humanColor, difficulty.toInt())
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF17120F))
                ) { Text("Start Game", fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(8.dp))
            Text("Arena selection and the original 11 arena environments are the next reconstruction stage.", color = Color(0xFFD8C6A2).copy(alpha = 0.7f), fontSize = 10.sp)
        }
    }
}
