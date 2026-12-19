package com.example.ui.hud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldDark
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ParchmentCard

private data class TutorialTip(val title: String, val body: String)

private val tutorialSteps = listOf(
    TutorialTip("1/3 • Kamera & Petak", "Geser 1 jari untuk melihat lahan, cubit untuk zoom, lalu ketuk petak tanah untuk mulai bertani."),
    TutorialTip("2/3 • Tanam & Panen", "Bajak tanah kosong, pilih 9 jenis benih, siram rutin, beri pupuk, lalu panen saat keemasan."),
    TutorialTip("3/3 • Ekonomi & Armada", "Buka Toko & Gudang untuk menjual panen, membeli hewan ternak, membangun pabrik, dan mengemudikan kendaraan.")
)

@Composable
fun TutorialBanner(
    step: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeStep = step.coerceIn(0, tutorialSteps.lastIndex)
    val tip = tutorialSteps[safeStep]
    val isLast = safeStep == tutorialSteps.lastIndex

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ParchmentCard.copy(alpha = 0.96f),
        shadowElevation = 5.dp,
        modifier = modifier
            .widthIn(max = 360.dp)
            .testTag("tutorial_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = HarvestGoldDark, modifier = Modifier.size(18.dp))
                Text(tip.title, style = MaterialTheme.typography.titleSmall, color = InkDark)
            }
            Text(tip.body, style = MaterialTheme.typography.bodySmall, color = InkMuted)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.height(48.dp).testTag("tutorial_skip_button")
                ) {
                    Text("Lewati", style = MaterialTheme.typography.labelLarge, color = InkMuted)
                }
                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = InkDark),
                    modifier = Modifier.height(48.dp).testTag("tutorial_next_button")
                ) {
                    Text(if (isLast) "Selesai" else "Lanjut", style = MaterialTheme.typography.labelLarge, color = Color(0xFF231F18))
                }
            }
        }
    }
}
