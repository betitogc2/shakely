package com.shakeflashlight.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotationAlt
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shakeflashlight.app.data.PreferencesRepository
import com.shakeflashlight.app.data.UserSettings
import com.shakeflashlight.app.ui.theme.AppTheme
import com.shakeflashlight.app.ui.theme.FastEaseOut
import com.shakeflashlight.app.ui.theme.rememberReducedMotion
import com.shakeflashlight.app.ui.theme.tactilePressScale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FlashlightScreen(
    isTorchOn: Boolean,
    hasFlash: Boolean,
    isServiceRunning: Boolean,
    remainingAutoOffSeconds: Int?,
    lastError: String?,
    needsNotificationPermission: Boolean,
    isIgnoringBatteryOptimizations: Boolean,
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
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AppTheme.semantic
    val reducedMotion = rememberReducedMotion()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    var showCalibrator by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    scrolledContainerColor = colorScheme.surfaceContainer,
                    titleContentColor = colorScheme.onSurface,
                    actionIconContentColor = colorScheme.onSurfaceVariant
                ),
                title = {
                    Column {
                        Text(
                            text = "Shakely",
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Agita dos veces para alternar",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    ServiceStatusPill(
                        isActive = isServiceRunning && isIgnoringBatteryOptimizations,
                        label = when {
                            !isServiceRunning -> "Pausado"
                            !isIgnoringBatteryOptimizations -> "Batería"
                            else -> "Activo"
                        },
                        isWarning = isServiceRunning && !isIgnoringBatteryOptimizations
                    )
                    IconButton(onClick = { showAboutSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Acerca de, novedades y créditos"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Error banner if flash is unavailable or in use
            if (!hasFlash || lastError != null) {
                item(key = "error_banner", contentType = "banner") {
                    AlertBanner(
                        icon = Icons.Rounded.WarningAmber,
                        containerColor = colorScheme.errorContainer,
                        contentColor = colorScheme.onErrorContainer,
                        actionContainerColor = colorScheme.error,
                        actionContentColor = colorScheme.onError,
                        title = if (!hasFlash) "Sin flash LED detectado" else "Aviso de linterna",
                        message = lastError ?: "Este dispositivo no reporta un flash LED compatible.",
                        actionLabel = if (lastError != null) "Cerrar" else null,
                        onAction = onDismissError
                    )
                }
            }

            // Notification permission notice on Android 13+
            if (needsNotificationPermission) {
                item(key = "notif_banner", contentType = "banner") {
                    AlertBanner(
                        icon = Icons.Rounded.NotificationsActive,
                        containerColor = semantic.warningContainer,
                        contentColor = semantic.onWarningContainer,
                        actionContainerColor = semantic.warning,
                        actionContentColor = semantic.onWarning,
                        title = "Permiso de notificaciones recomendado",
                        message = "Permite notificaciones para mantener el sensor activo en segundo plano y encender con la pantalla bloqueada.",
                        actionLabel = "Permitir",
                        onAction = onRequestNotificationPermission
                    )
                }
            }

            // Live battery optimization alert (homologated with SimWall)
            if (!isIgnoringBatteryOptimizations) {
                item(key = "battery_banner", contentType = "banner") {
                    AlertBanner(
                        icon = Icons.Rounded.BatteryAlert,
                        containerColor = colorScheme.errorContainer,
                        contentColor = colorScheme.onErrorContainer,
                        actionContainerColor = colorScheme.error,
                        actionContentColor = colorScheme.onError,
                        title = "Protección de batería pendiente",
                        message = "Android puede detener el sensor al bloquear la pantalla. Toca el botón y elige Batería → Sin restricciones.",
                        actionLabel = "Quitar restricción",
                        onAction = onOpenBatterySettings
                    )
                }
            }

            // Hero tactile flashlight control
            item(key = "hero_control", contentType = "hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FlashlightPowerButton(
                        isTorchOn = isTorchOn,
                        enabled = hasFlash,
                        reducedMotion = reducedMotion,
                        onClick = onToggleTorch
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (isTorchOn) "Linterna encendida" else "Linterna apagada",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isTorchOn) colorScheme.primary else colorScheme.onSurfaceVariant
                    )

                    AnimatedVisibility(
                        visible = isTorchOn && remainingAutoOffSeconds != null,
                        enter = fadeIn(tween(180, easing = FastEaseOut)) +
                            scaleIn(initialScale = 0.95f, animationSpec = tween(180, easing = FastEaseOut)) +
                            expandVertically(tween(180, easing = FastEaseOut)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(140))
                    ) {
                        val seconds = remainingAutoOffSeconds ?: 0
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colorScheme.primaryContainer,
                            modifier = Modifier.padding(top = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Se apaga en ${formatCountdown(seconds)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                TextButton(onClick = onResetAutoOffTimer) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Reiniciar temporizador",
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Reiniciar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Shake Detection & Sensitivity Card
            item(key = "shake_card", contentType = "settings_card") {
                SectionCard {
                    SettingSwitchRow(
                        icon = Icons.Rounded.ScreenRotationAlt,
                        iconTint = if (settings.shakeDetectionEnabled) semantic.success else colorScheme.onSurfaceVariant,
                        title = "Detección al agitar",
                        subtitle = "Activa en segundo plano y con pantalla apagada",
                        checked = settings.shakeDetectionEnabled,
                        checkedTrackColor = semantic.success,
                        checkedThumbColor = semantic.onSuccess,
                        onCheckedChange = onToggleShakeDetection
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sensibilidad",
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colorScheme.primaryContainer
                        ) {
                            Text(
                                text = sensitivityLabel(settings.sensitivity),
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Slider(
                        value = settings.sensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = colorScheme.primary,
                            activeTrackColor = colorScheme.primary,
                            inactiveTrackColor = colorScheme.surfaceContainerHigh
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Agitar fuerte",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Agitar suave",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val calibrateInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = { showCalibrator = true },
                        interactionSource = calibrateInteraction,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .tactilePressScale(calibrateInteraction, reducedMotion = reducedMotion)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Calibrar agitando el teléfono",
                            color = colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Auto-off Timer Card
            item(key = "auto_off_card", contentType = "settings_card") {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Apagado automático",
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Ahorra batería si olvidas apagar la linterna",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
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
                                label = {
                                    Text(
                                        text = formatAutoOffOption(seconds),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colorScheme.primaryContainer,
                                    selectedLabelColor = colorScheme.onPrimaryContainer,
                                    containerColor = colorScheme.surfaceContainer,
                                    labelColor = colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colorScheme.outlineVariant,
                                    selectedBorderColor = colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            // Extra preferences card (Pocket Protection + Vibration + Boot)
            item(key = "preferences_card", contentType = "settings_card") {
                SectionCard {
                    SettingSwitchRow(
                        icon = Icons.Rounded.Shield,
                        iconTint = if (settings.pocketDetectionEnabled) semantic.success else colorScheme.onSurfaceVariant,
                        title = "Protección de bolsillo",
                        subtitle = "Evita encender la linterna dentro del bolsillo o mochila",
                        checked = settings.pocketDetectionEnabled,
                        checkedTrackColor = semantic.success,
                        checkedThumbColor = semantic.onSuccess,
                        onCheckedChange = onTogglePocketDetection
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = colorScheme.outlineVariant
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        iconTint = colorScheme.primary,
                        title = "Vibración al alternar",
                        subtitle = "Confirmación táctil al encender o apagar",
                        checked = settings.vibrationEnabled,
                        checkedTrackColor = colorScheme.primary,
                        checkedThumbColor = colorScheme.onPrimary,
                        onCheckedChange = onToggleVibration
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = colorScheme.outlineVariant
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.PowerSettingsNew,
                        iconTint = colorScheme.onSurfaceVariant,
                        title = "Iniciar al encender el teléfono",
                        subtitle = "Reactiva la detección automáticamente tras reiniciar",
                        checked = settings.startOnBoot,
                        checkedTrackColor = colorScheme.primary,
                        checkedThumbColor = colorScheme.onPrimary,
                        onCheckedChange = onToggleStartOnBoot
                    )
                }
            }

            // Homologated Credits, Version & Changelog Footer
            item(key = "credits_footer", contentType = "footer") {
                Surface(
                    onClick = { showAboutSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Shakely $SHAKELY_VERSION_LABEL • $SHAKELY_RELEASE_DATE",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Creada por betitogc2 • Desarrollada con IA",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Novedades",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Abrir novedades y créditos",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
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

    if (showAboutSheet) {
        AboutChangelogSheet(onDismiss = { showAboutSheet = false })
    }
}

@Composable
private fun ServiceStatusPill(
    isActive: Boolean,
    label: String,
    isWarning: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AppTheme.semantic

    val containerColor = when {
        isWarning -> semantic.warningContainer
        isActive -> semantic.successContainer
        else -> colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        isWarning -> semantic.onWarningContainer
        isActive -> semantic.onSuccessContainer
        else -> colorScheme.onSurfaceVariant
    }
    val dotColor by animateColorAsState(
        targetValue = when {
            isWarning -> semantic.warning
            isActive -> semantic.success
            else -> colorScheme.outline
        },
        animationSpec = tween(180, easing = FastEaseOut),
        label = "serviceDotColor"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun FlashlightPowerButton(
    isTorchOn: Boolean,
    enabled: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = AppTheme.semantic
    val interactionSource = remember { MutableInteractionSource() }

    val duration = if (reducedMotion) 0 else 200
    val buttonColor by animateColorAsState(
        targetValue = if (isTorchOn) semantic.torchActive else colorScheme.surfaceContainerLow,
        animationSpec = tween(durationMillis = duration, easing = FastEaseOut),
        label = "buttonColor"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isTorchOn) semantic.onTorchActive else colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = duration, easing = FastEaseOut),
        label = "iconColor"
    )
    val ringScale by animateFloatAsState(
        targetValue = if (isTorchOn) 1f else 0.94f,
        animationSpec = tween(durationMillis = duration, easing = FastEaseOut),
        label = "ringScale"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = if (isTorchOn) 1f else 0f,
        animationSpec = tween(durationMillis = duration, easing = FastEaseOut),
        label = "ringAlpha"
    )

    Box(
        modifier = Modifier.size(188.dp),
        contentAlignment = Alignment.Center
    ) {
        // Purposeful concentric active ring (no infinite decorative glow)
        Box(
            modifier = Modifier
                .size(176.dp)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                    alpha = ringAlpha
                }
                .clip(CircleShape)
                .background(colorScheme.primaryContainer)
        )

        // Tactile circular power button
        Surface(
            shape = CircleShape,
            color = buttonColor,
            border = BorderStroke(
                width = if (isTorchOn) 2.dp else 1.5.dp,
                color = if (isTorchOn) semantic.torchActiveRing else colorScheme.outlineVariant
            ),
            modifier = Modifier
                .size(148.dp)
                .tactilePressScale(
                    interactionSource = interactionSource,
                    enabled = enabled,
                    reducedMotion = reducedMotion,
                    pressedScale = 0.95f
                )
                .clip(CircleShape)
                .semantics {
                    contentDescription = if (isTorchOn) "Apagar linterna" else "Encender linterna"
                }
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick
                )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(60.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    checkedTrackColor: Color,
    checkedThumbColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = checkedThumbColor,
                checkedTrackColor = checkedTrackColor
            )
        )
    }
}

@Composable
private fun AlertBanner(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    actionContainerColor: Color,
    actionContentColor: Color,
    title: String,
    message: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.88f)
            )
            if (actionLabel != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = actionContainerColor,
                        contentColor = actionContentColor
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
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
