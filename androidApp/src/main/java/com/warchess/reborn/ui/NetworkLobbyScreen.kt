package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warchess.reborn.engine.Color as PieceColor
import com.warchess.reborn.game.NetworkViewModel
import com.warchess.reborn.network.LanDiscovery
import com.warchess.reborn.ui.theme.*

@Composable
fun NetworkLobbyScreen(vm: NetworkViewModel, onBack: () -> Unit, onEnterGame: () -> Unit) {
    val context = LocalContext.current
    val s = vm.state
    LaunchedEffect(Unit) { vm.initDiscovery(context) }

    var playerName by remember { mutableStateOf("WarChess_${(1000..9999).random()}") }

    // Auto-navigate when connected
    LaunchedEffect(s.connected) { if (s.connected) onEnterGame() }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(PurpleMid, PurpleDeep)))
    ) {
        val compact = maxWidth < 600.dp
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.stopAll(); onBack() }) {
                    Icon(Icons.Default.ArrowBack, null, tint = Gold)
                }
                Text("🌐 لعب شبكة محلية", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))

            val hostPanel: @Composable ColumnScope.() -> Unit = {
                Text("🖥 استضافة لعبة", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = playerName, onValueChange = { playerName = it },
                    label = { Text("اسم اللاعب") }, modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.hostGame(context, playerName) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = PurpleDeep)
                ) { Text("إنشاء واستضافة مباراة") }
                if (s.info.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(s.info, color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                }
            }
            val joinPanel: @Composable ColumnScope.() -> Unit = {
                Text("🔍 الانضمام إلى مباراة", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.startDiscovery() }, enabled = !s.discovering, modifier = Modifier.weight(1f)) {
                        Text(if (s.discovering) "جارٍ البحث…" else "البحث عن مباريات")
                    }
                    OutlinedButton(onClick = { vm.stopDiscovery() }, enabled = s.discovering, modifier = Modifier.weight(1f)) {
                        Text("إيقاف")
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (s.services.isEmpty()) {
                    Text(
                        if (s.discovering) "يتم البحث عن ألعاب على الشبكة المحلية…" else "لا توجد مباريات مكتشفة حالياً. ابدأ الاستضافة على الجهاز الآخر أولاً.",
                        color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp
                    )
                } else {
                    s.services.forEach { svc ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(6.dp)).background(PurpleMid.copy(alpha = 0.5f))
                                .clickable { vm.joinGame(svc) }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Wifi, null, tint = Gold)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(svc.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("${svc.host}:${svc.port}", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                            }
                            Text("انضمام", color = Gold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (s.error.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("⚠ ${s.error}", color = Danger, fontSize = 12.sp)
                }
            }
            if (compact) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.35f)).padding(16.dp), content = hostPanel)
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.35f)).padding(16.dp), content = joinPanel)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.35f)).padding(16.dp), content = hostPanel)
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.35f)).padding(16.dp), content = joinPanel)
                }
            }
        }
    }
}

@Composable
fun NetworkGameScreen(vm: NetworkViewModel, onExit: () -> Unit) {
    val s = vm.state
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
                    pieces = s.board, selected = s.selected, highlights = s.highlights,
                    lastMove = s.lastMove,
                    flipped = s.myColor == PieceColor.BLACK,
                    onTap = { vm.tapSquare(it) },
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.width(240.dp).fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.55f)).padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("🌐 LAN MATCH", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("أنت: ${if (s.myColor == PieceColor.WHITE) "الأبيض" else "الأسود"}",
                        color = Color.White, fontSize = 14.sp)
                    Text("الدور: ${if (s.turn == s.myColor) "🔵 دورك" else "🔴 دور الخصم"}",
                        color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    if (s.info.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(s.info, color = Highlight, fontSize = 12.sp)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.resign() }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Danger)) {
                        Text("🏳 استسلام")
                    }
                    OutlinedButton(onClick = { vm.stopAll(); onExit() }, modifier = Modifier.fillMaxWidth()) {
                        Text("🚪 خروج", color = Color.White)
                    }
                }
            }
        }
    }
}
