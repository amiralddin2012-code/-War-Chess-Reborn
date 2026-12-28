package com.warchess.reborn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warchess.reborn.ui.theme.Gold
import com.warchess.reborn.ui.theme.PurpleDeep
import com.warchess.reborn.ui.theme.PurpleMid

@Composable
fun OptionsScreen(
    soundEnabled: Boolean,
    soundVolume: Float,
    onSoundEnabledChange: (Boolean) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onBack: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(PurpleDeep), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp).widthIn(max = 560.dp)
                .background(PurpleMid.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Gold)
                }
                Text("إعدادات اللعبة", color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = Gold.copy(alpha = 0.35f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("المؤثرات الصوتية", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("أصوات الحركة والقتال والظواهر السحرية", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
                Switch(checked = soundEnabled, onCheckedChange = onSoundEnabledChange)
            }
            Text("مستوى الصوت: ${(soundVolume * 100).toInt()}٪", color = Color.White, fontWeight = FontWeight.Medium)
            Slider(
                value = soundVolume,
                onValueChange = onSoundVolumeChange,
                valueRange = 0f..1f,
                enabled = soundEnabled,
                colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold)
            )
            HorizontalDivider(color = Gold.copy(alpha = 0.25f))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("الموسيقى الخلفية", color = Color.White, fontWeight = FontWeight.Bold)
                Text("مشغل الموسيقى غير مضاف بعد؛ لن يظهر هذا الخيار كأنه يعمل قبل تنفيذ محرك الموسيقى.", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            }
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = PurpleDeep)) {
                Text("حفظ والعودة", fontWeight = FontWeight.Bold)
            }
        }
    }
}
