package com.example.ui.hud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.gameplay.model.VehicleType
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentCard
import com.example.ui.theme.SproutTint

@Composable
fun VehicleControlPad(
    vehicleType: VehicleType,
    onDrive: (Float, Float) -> Unit,
    onExecuteTask: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ParchmentCard.copy(alpha = 0.94f),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("vehicle_control_pad")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column {
                    Text(vehicleType.displayName, style = MaterialTheme.typography.labelLarge, color = InkDark)
                    Text(vehicleType.roleLabel, style = MaterialTheme.typography.labelSmall, color = MeadowGreen)
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("vehicle_pad_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup kontrol kendaraan", tint = InkMuted, modifier = Modifier.size(18.dp))
                }
            }

            // Isometric screen-aligned D-pad controls
            PadButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                description = "Maju ke atas",
                onClick = { onDrive(-0.7f, -0.7f) },
                testTag = "vehicle_drive_up"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PadButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    description = "Belok kiri",
                    onClick = { onDrive(-0.7f, 0.7f) },
                    testTag = "vehicle_drive_left"
                )
                PadButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    description = "Mundur ke bawah",
                    onClick = { onDrive(0.7f, 0.7f) },
                    testTag = "vehicle_drive_down"
                )
                PadButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    description = "Belok kanan",
                    onClick = { onDrive(0.7f, -0.7f) },
                    testTag = "vehicle_drive_right"
                )
            }

            Button(
                onClick = onExecuteTask,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = InkDark),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("vehicle_execute_task_button")
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(vehicleType.roleLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PadButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = SproutTint,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = InkDark,
            modifier = Modifier.padding(12.dp)
        )
    }
}
