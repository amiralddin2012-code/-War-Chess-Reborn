package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.warchess.reborn.ui.theme.*

@Composable
fun MainMenuScreen(
    onQuickMatch: () -> Unit,
    onCampaign: () -> Unit,
    onPuzzles: () -> Unit,
    onLan: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(PurpleMid, PurpleDeep))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("♔ WAR CHESS ♚", color = Gold, fontSize = 56.sp, fontWeight = FontWeight.Black)
            Text("REBORN — 2026", color = Color.White.copy(alpha = 0.8f),
                fontSize = 20.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(40.dp))

            MenuButton("⚔ مباراة سريعة", onQuickMatch)
            MenuButton("🏰 الحملة الأسطورية", onCampaign)
            MenuButton("🧩 ألغاز كش مات", onPuzzles)
            MenuButton("🌐 لعب شبكة محلية", onLan)

            Spacer(Modifier.height(32.dp))
            Text("GPL v3 © 2026 War Chess Reborn",
                color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
        }
    }
}

@Composable
fun MenuButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.width(340.dp).padding(vertical = 6.dp).clip(RoundedCornerShape(8.dp)),
        colors = ButtonDefaults.buttonColors(containerColor = Gold.copy(alpha = 0.9f), contentColor = PurpleDeep)
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
    }
}
