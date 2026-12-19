package com.example.ui.hud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ParchmentCard

@Composable
fun CameraControlStrip(
    zoom: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ParchmentCard.copy(alpha = 0.94f),
        shadowElevation = 3.dp,
        modifier = modifier.width(56.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 2.dp)
        ) {
            IconButton(
                onClick = onZoomIn,
                modifier = Modifier.testTag("camera_zoom_in_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_zoom_in),
                    tint = InkDark,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = String.format("%.1f×", zoom),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = InkMuted
            )
            IconButton(
                onClick = onZoomOut,
                modifier = Modifier.testTag("camera_zoom_out_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.action_zoom_out),
                    tint = InkDark,
                    modifier = Modifier.size(20.dp)
                )
            }
            HorizontalDivider(
                color = DividerWarm,
                modifier = Modifier.width(32.dp)
            )
            IconButton(
                onClick = onResetCamera,
                modifier = Modifier.testTag("camera_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = stringResource(R.string.action_reset_camera),
                    tint = InkDark,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
