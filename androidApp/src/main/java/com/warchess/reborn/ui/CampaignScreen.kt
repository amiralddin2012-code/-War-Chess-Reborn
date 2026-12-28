package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warchess.reborn.campaign.Campaign
import com.warchess.reborn.campaign.Mission
import com.warchess.reborn.ui.theme.*

@Composable
fun CampaignScreen(onSelect: (Mission) -> Unit, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(PurpleDeep)) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Gold) }
                Text("🏰 الحملة الأسطورية", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Campaign.missions) { m -> MissionCard(m) { onSelect(m) } }
            }
        }
    }
}

@Composable
private fun MissionCard(m: Mission, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(PurpleMid.copy(alpha = 0.5f))
            .clickable { onClick() }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(Gold),
            contentAlignment = Alignment.Center
        ) {
            Text("${m.id}", color = PurpleDeep, fontWeight = FontWeight.Black, fontSize = 20.sp)
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(m.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("الفصل ${m.chapter} • ${m.biome.name} • ${m.enemyPersonality}",
                color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
        }
    }
}
