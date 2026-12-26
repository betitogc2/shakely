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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.shakeflashlight.app.sensor.ShakeCalibrationListener
import com.shakeflashlight.app.sensor.ShakeDetectorEngine
import com.shakeflashlight.app.ui.theme.AmberBright
import com.shakeflashlight.app.ui.theme.AmberGlow
import com.shakeflashlight.app.ui.theme.DarkBackground
import com.shakeflashlight.app.ui.theme.DarkSurface
import com.shakeflashlight.app.ui.theme.DarkSurfaceVariant
import com.shakeflashlight.app.ui.theme.EmeraldActive
import com.shakeflashlight.app.ui.theme.TextPrimary
import com.shakeflashlight.app.ui.theme.TextSecondary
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
        animationSpec = tween(durationMillis = 80),
        label = "liveShakeMeter"
    )
    val peakFraction by animateFloatAsState(
        targetValue = (peakMps2 / 30f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 140),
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
        containerColor = DarkSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Sensors,
                    contentDescription = null,
                    tint = AmberBright,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Calibrar agitación",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Agita el teléfono como quieres encender la linterna. La linterna está pausada mientras pruebas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Live force meter card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkBackground,
                    border = BorderStroke(
                        1.dp,
                        if (hasCapturedShake) EmeraldActive.copy(alpha = 0.55f) else DarkSurfaceVariant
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
                                text = "Sensor en vivo",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "%.1f m/s²".format(liveMps2),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = AmberBright
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Layered bar: peak ghost + live active bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(50))
                                .background(DarkSurfaceVariant)
                        ) {
                            // Peak indicator fill
                            if (peakFraction > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(peakFraction)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(AmberGlow.copy(alpha = 0.35f))
                                )
                            }
                            // Live reading bar
                            if (liveFraction > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(liveFraction)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(EmeraldActive, AmberGlow, AmberBright)
                                            )
                                        )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (!hasCapturedShake) {
                            Text(
                                text = "Esperando tu agitación...",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                            Text(
                                text = "Mueve la muñeca con firmeza para detectar tu nivel",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        } else {
                            val detectedPercent = (recommendedSensitivity * 100f).roundToInt()
                            val currentPercent = (currentSensitivity * 100f).roundToInt()

                            Text(
                                text = "Nivel detectado: ${sensitivityLabel(recommendedSensitivity)} ($detectedPercent%)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldActive,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Fuerza pico medida: %.1f m/s²".format(peakMps2),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Actual: ${sensitivityLabel(currentSensitivity)} ($currentPercent%)  →  Nuevo: ${sensitivityLabel(recommendedSensitivity)} ($detectedPercent%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (hasCapturedShake) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            peakMps2 = 0f
                            liveMps2 = 0f
                            hasCapturedShake = false
                        },
                        border = BorderStroke(1.dp, DarkSurfaceVariant),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Probar otra vez", color = TextPrimary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveSensitivity(recommendedSensitivity) },
                enabled = hasCapturedShake,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberGlow,
                    contentColor = Color(0xFF1A1200)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Guardar nivel", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
