package com.shakeflashlight.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.shakeflashlight.app.R
import com.shakeflashlight.app.sensor.ShakeCalibrationListener
import com.shakeflashlight.app.sensor.ShakeDetectorEngine
import com.shakeflashlight.app.ui.theme.AppTheme
import com.shakeflashlight.app.ui.theme.FastEaseOut
import kotlin.math.roundToInt

@Composable
fun ShakeCalibratorDialog(
    currentSensitivity: Float,
    onCalibrationActiveChanged: (Boolean) -> Unit,
    onValidShakeCaptured: () -> Unit,
    onSaveSensitivity: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AppTheme.semantic

    var liveMps2 by remember { mutableFloatStateOf(0f) }
    var peakMps2 by remember { mutableFloatStateOf(0f) }
    var hasCapturedShake by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onCalibrationActiveChanged(true)
        val listener = ShakeCalibrationListener(context) { reading ->
            liveMps2 = reading
            if (reading > peakMps2) {
                val crossedValidThreshold = !hasCapturedShake &&
                    reading >= ShakeDetectorEngine.MIN_CALIBRATION_PEAK_MPS2
                peakMps2 = reading
                if (crossedValidThreshold) {
                    hasCapturedShake = true
                    onValidShakeCaptured()
                }
            }
        }
        listener.start()
        onDispose {
            listener.stop()
            onCalibrationActiveChanged(false)
        }
    }

    val liveFraction by animateFloatAsState(
        targetValue = (liveMps2 / 30f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 80, easing = FastEaseOut),
        label = "liveShakeMeter"
    )
    val peakFraction by animateFloatAsState(
        targetValue = (peakMps2 / 30f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 150, easing = FastEaseOut),
        label = "peakShakeMeter"
    )

    val recommendedSensitivity = remember(peakMps2) {
        ShakeDetectorEngine.sensitivityForPeakMps2(peakMps2)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        ),
        containerColor = colorScheme.surfaceContainer,
        titleContentColor = colorScheme.onSurface,
        textContentColor = colorScheme.onSurfaceVariant,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Sensors,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.cal_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.cal_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Live force meter panel
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (hasCapturedShake) semantic.success else colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.cal_live_sensor),
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "%.1f m/s²".format(liveMps2),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Layered bar animated in Draw phase via graphicsLayer (no layout churn)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colorScheme.surfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        scaleX = peakFraction
                                    }
                                    .background(colorScheme.primary.copy(alpha = 0.28f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        scaleX = liveFraction
                                    }
                                    .background(
                                        if (hasCapturedShake) semantic.success else colorScheme.primary
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (!hasCapturedShake) {
                            Text(
                                text = stringResource(R.string.cal_waiting_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.cal_waiting_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            val detectedPercent = (recommendedSensitivity * 100f).roundToInt()
                            val currentPercent = (currentSensitivity * 100f).roundToInt()
                            val detectedLabel = sensitivityLabel(recommendedSensitivity)
                            val currentLabel = sensitivityLabel(currentSensitivity)

                            Text(
                                text = stringResource(R.string.cal_detected_level, detectedLabel, detectedPercent),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = semantic.success,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.cal_peak_force, peakMps2),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(
                                    R.string.cal_comparison,
                                    currentLabel,
                                    currentPercent,
                                    detectedLabel,
                                    detectedPercent
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (hasCapturedShake) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            peakMps2 = 0f
                            liveMps2 = 0f
                            hasCapturedShake = false
                        },
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.cal_try_again))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveSensitivity(recommendedSensitivity) },
                enabled = hasCapturedShake,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.cal_save_level))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}
