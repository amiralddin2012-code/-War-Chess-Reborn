package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warchess.reborn.ui.theme.*

@Composable
fun MainMenuScreen(
    onQuickPlay: () -> Unit,
    onNewGame: () -> Unit,
    onLoadGame: () -> Unit,
    onNetworkGame: () -> Unit,
    onOptions: () -> Unit,
    onHelp: () -> Unit,
    onCredits: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF5B4635), Color(0xFF17120F), Color(0xFF080706)))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("WAR CHESS REBORN", color = Color(0xFFE7C27A), fontSize = 42.sp, fontWeight = FontWeight.Black)
            Text("شطرنج الحروب الخيالي", color = Color(0xFFD8C6A2), fontSize = 16.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(24.dp))
            OriginalMenuButton("ابدأ اللعب الآن", onQuickPlay)
            OriginalMenuButton("لعبة جديدة", onNewGame)
            OriginalMenuButton("تحميل لعبة محفوظة", onLoadGame)
            OriginalMenuButton("اللعب عبر الشبكة المحلية", onNetworkGame)
            OriginalMenuButton("الإعدادات", onOptions)
            OriginalMenuButton("المساعدة", onHelp)
            OriginalMenuButton("حول اللعبة", onCredits)
            OriginalMenuButton("خروج", onExit)
            Spacer(Modifier.height(20.dp))
            Text("War Chess Reborn · إصدار أندرويد", color = Color.White.copy(alpha = 0.48f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun OriginalMenuButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(4.dp)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE8D3A4)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF9B7946)),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 5.dp))
    }
}
