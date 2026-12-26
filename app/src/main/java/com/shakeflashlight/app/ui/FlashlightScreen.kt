package com.shakeflashlight.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotationAlt
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shakeflashlight.app.data.PreferencesRepository
import com.shakeflashlight.app.data.UserSettings
import com.shakeflashlight.app.ui.theme.AmberBright
import com.shakeflashlight.app.ui.theme.AmberGlow
import com.shakeflashlight.app.ui.theme.DarkBackground
import com.shakeflashlight.app.ui.theme.DarkSurface
import com.shakeflashlight.app.ui.theme.DarkSurfaceVariant
import com.shakeflashlight.app.ui.theme.EmeraldActive
import com.shakeflashlight.app.ui.theme.ErrorCoral
import com.shakeflashlight.app.ui.theme.TextPrimary
import com.shakeflashlight.app.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlashlightScreen(
    isTorchOn: Boolean,
    hasFlash: Boolean,
    isServiceRunning: Boolean,
    remainingAutoOffSeconds: Int?,
    lastError: String?,
    needsNotificationPermission: Boolean,
    settings: UserSettings,
    onToggleTorch: () -> Unit,
    onToggleShakeDetection: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onCalibrationActiveChanged: (Boolean) -> Unit,
    onValidShakeCaptured: () -> Unit,
    onAutoOffChange: (Int) -> Unit,
    onResetAutoOffTimer: () -> Unit,
    onTogglePocketDetection: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleStartOnBoot: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onDismissError: () -> Unit
) {
    val scrollState = rememberScrollState()
    var showCalibrator by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Shakely",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Agita dos veces rápido para alternar",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            ServiceStatusBadge(isActive = isServiceRunning)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Notification permission notice on Android 13+
        AnimatedVisibility(visible = needsNotificationPermission) {
            BannerCard(
                icon = Icons.Rounded.NotificationsActive,
                accentColor = AmberGlow,
                title = "Permiso de notificaciones recomendado",
                message = "Permite notificaciones para mantener el servicio activo en segundo plano y controlar la linterna desde la pantalla bloqueada.",
                actionLabel = "Permitir",
                onAction = onRequestNotificationPermission
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Error banner if flash is unavailable or in use
        AnimatedVisibility(visible = !hasFlash || lastError != null) {
            BannerCard(
                icon = Icons.Rounded.WarningAmber,
                accentColor = ErrorCoral,
                title = if (!hasFlash) "Sin flash LED detectado" else "Aviso de linterna",
                message = lastError ?: "Este dispositivo no reporta un flash LED compatible.",
                actionLabel = if (lastError != null) "Cerrar" else null,
                onAction = onDismissError
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Central tactile flashlight power button
        FlashlightPowerButton(
            isTorchOn = isTorchOn,
            enabled = hasFlash,
            onClick = onToggleTorch
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (isTorchOn) "ENCENDIDA" else "APAGADA",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            color = if (isTorchOn) AmberBright else TextSecondary
        )

        // Live auto-off countdown pill when torch is ON and timer is running
        AnimatedVisibility(visible = isTorchOn && remainingAutoOffSeconds != null) {
            val seconds = remainingAutoOffSeconds ?: 0
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = DarkSurface,
                border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = AmberBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Se apaga en ${formatCountdown(seconds)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(onClick = onResetAutoOffTimer) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reiniciar temporizador",
                            tint = AmberBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reiniciar",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberBright
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Background Shake Detection Card
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotationAlt,
                        contentDescription = null,
                        tint = if (settings.shakeDetectionEnabled) EmeraldActive else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Detección al agitar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Activa en segundo plano y con pantalla apagada",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = settings.shakeDetectionEnabled,
                    onCheckedChange = onToggleShakeDetection,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = EmeraldActive
                    )
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = DarkSurfaceVariant
            )

            // Sensitivity slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sensibilidad",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = sensitivityLabel(settings.sensitivity),
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberBright,
                    fontWeight = FontWeight.Medium
                )
            }

            Slider(
                value = settings.sensitivity,
                onValueChange = onSensitivityChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = AmberBright,
                    activeTrackColor = AmberGlow,
                    inactiveTrackColor = DarkSurfaceVariant
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Agitar fuerte",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = "Agitar suave",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { showCalibrator = true },
                border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sensors,
                    contentDescription = null,
                    tint = AmberBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Calibrar agitando el teléfono",
                    color = AmberBright,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Auto-off Timer Card
        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = AmberGlow,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Apagado automático",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Ahorra batería si olvidas apagar la linterna",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PreferencesRepository.AUTO_OFF_OPTIONS_SECONDS.forEach { seconds ->
                    val selected = settings.autoOffSeconds == seconds
                    FilterChip(
                        selected = selected,
                        onClick = { onAutoOffChange(seconds) },
                        label = { Text(formatAutoOffOption(seconds)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberGlow.copy(alpha = 0.2f),
                            selectedLabelColor = AmberBright,
                            containerColor = DarkSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color.Transparent,
                            selectedBorderColor = AmberGlow
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Extra preferences card (Pocket Protection + Vibration + Boot)
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (settings.pocketDetectionEnabled) EmeraldActive else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Protección de bolsillo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Evita encender la linterna dentro del bolsillo o mochila",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = settings.pocketDetectionEnabled,
                    onCheckedChange = onTogglePocketDetection,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = EmeraldActive
                    )
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = DarkSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = AmberGlow,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Vibración al alternar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Confirmación táctil al encender o apagar",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Switch(
                    checked = settings.vibrationEnabled,
                    onCheckedChange = onToggleVibration,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AmberGlow
                    )
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = DarkSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Iniciar al encender el teléfono",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Reactiva la detección automáticamente tras reiniciar",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = settings.startOnBoot,
                    onCheckedChange = onToggleStartOnBoot,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AmberGlow
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Battery optimization guidance card
        Card(
            onClick = onOpenBatterySettings,
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, DarkSurfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.BatterySaver,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Evitar cierre en segundo plano",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Si el sistema detiene la detección al bloquear la pantalla, toca aquí para desactivar la restricción de batería.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Credits footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Shakely v1.1.2",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Creada por betitogc2 • Desarrollada con IA",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
        }
    }

    if (showCalibrator) {
        ShakeCalibratorDialog(
            currentSensitivity = settings.sensitivity,
            onCalibrationActiveChanged = onCalibrationActiveChanged,
            onValidShakeCaptured = onValidShakeCaptured,
            onSaveSensitivity = { newSensitivity ->
                onSensitivityChange(newSensitivity)
                showCalibrator = false
            },
            onDismiss = { showCalibrator = false }
        )
    }
}

@Composable
private fun ServiceStatusBadge(isActive: Boolean) {
    val dotColor by animateColorAsState(
        targetValue = if (isActive) EmeraldActive else TextSecondary,
        label = "serviceDotColor"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = DarkSurface,
        border = BorderStroke(1.dp, if (isActive) EmeraldActive.copy(alpha = 0.5f) else DarkSurfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isActive) "Activo" else "Pausado",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) TextPrimary else TextSecondary
            )
        }
    }
}

@Composable
private fun FlashlightPowerButton(
    isTorchOn: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "haloPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val buttonColor by animateColorAsState(
        targetValue = if (isTorchOn) AmberGlow else DarkSurface,
        animationSpec = tween(250),
        label = "buttonColor"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isTorchOn) Color(0xFF1A1200) else TextSecondary,
        animationSpec = tween(250),
        label = "iconColor"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isTorchOn) AmberBright else DarkSurfaceVariant,
        animationSpec = tween(250),
        label = "borderColor"
    )

    Box(
        modifier = Modifier.size(210.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer radial glow when torch is ON
        if (isTorchOn) {
            Box(
                modifier = Modifier
                    .size(196.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                AmberGlow.copy(alpha = 0.42f),
                                AmberGlow.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Tactile circular button
        Surface(
            shape = CircleShape,
            color = buttonColor,
            border = BorderStroke(3.dp, borderColor),
            shadowElevation = if (isTorchOn) 16.dp else 4.dp,
            modifier = Modifier
                .size(156.dp)
                .clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    contentDescription = if (isTorchOn) "Apagar linterna" else "Encender linterna",
                    tint = iconColor,
                    modifier = Modifier.size(64.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkSurfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            content()
        }
    }
}

@Composable
private fun BannerCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    title: String,
    message: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Start
            )
            if (actionLabel != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color(0xFF121212)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

internal fun sensitivityLabel(value: Float): String {
    return when {
        value < 0.25f -> "Muy baja"
        value < 0.45f -> "Baja"
        value < 0.65f -> "Media"
        value < 0.85f -> "Alta"
        else -> "Muy alta"
    }
}

private fun formatAutoOffOption(seconds: Int): String {
    return when (seconds) {
        0 -> "Desactivado"
        60 -> "1 min"
        else -> "${seconds / 60} min"
    }
}

private fun formatCountdown(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
