package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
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
            Text("لعبة جديدة", color = Color(0xFFE7C27A), fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            Text("اختر نمط اللعب", color = Color.White, fontWeight = FontWeight.Bold)
            val modes = listOf(
                OriginalGameMode.WHITE_VS_COMPUTER to "لاعب ضد الكمبيوتر — الجيش الأبيض",
                OriginalGameMode.BLACK_VS_COMPUTER to "لاعب ضد الكمبيوتر — جيش الظلام",
                OriginalGameMode.HOT_SEAT to "لاعبان على الجهاز نفسه",
                OriginalGameMode.AUTO_BATTLE to "معركة تلقائية — الكمبيوتر ضد الكمبيوتر"
            )
            modes.forEach { (value, label) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .background(if (mode == value) Gold.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { mode = value }.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = mode == value, onClick = { mode = value }, colors = RadioButtonDefaults.colors(selectedColor = Gold))
                    Text(label, color = Color(0xFFE8DCC8), fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("مستوى الصعوبة: ${difficulty.toInt()} / 10", color = Color.White, fontWeight = FontWeight.Bold)
            Slider(
                value = difficulty,
                onValueChange = { difficulty = it },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold)
            )
            Text("اختر مستوى تحدي الكمبيوتر.", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("رجوع") }
                Button(
                    onClick = {
                        humanColor = if (mode == OriginalGameMode.BLACK_VS_COMPUTER) PieceColor.BLACK else PieceColor.WHITE
                        onStart(mode, humanColor, difficulty.toInt())
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF17120F))
                ) { Text("ابدأ المباراة", fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(8.dp))
            Text("يمكنك تغيير نمط اللعب بالضغط على أي خيار كامل، ثم اضغط ابدأ المباراة.", color = Color(0xFFD8C6A2).copy(alpha = 0.8f), fontSize = 11.sp)
        }
    }
}
