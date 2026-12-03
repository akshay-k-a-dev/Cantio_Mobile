package com.appplayer.music.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.appplayer.music.ui.components.LiquidGlassIconButton
import com.appplayer.music.ui.components.LiquidGlassSurface
import com.appplayer.music.ui.theme.*
import com.appplayer.music.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    var showQualityDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var passwordChangeError by remember { mutableStateOf<String?>(null) }
    var passwordChangeSuccess by remember { mutableStateOf<String?>(null) }

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = AbyssOnSilver,
        checkedTrackColor = SilverGray,
        uncheckedThumbColor = PaleMist,
        uncheckedTrackColor = AbyssSurfaceHigh,
        uncheckedBorderColor = SteelBlue.copy(alpha = 0.4f)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssNight)
    ) {
        // Atmospheric Dawn FM Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepAbyss.copy(alpha = 0.45f))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassIconButton(
                onClick = onBack,
                icon = Icons.Default.ArrowBack,
                contentDescription = "Back"
            )
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MistInkPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Floating Liquid Glass Profile Card
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                shape = RoundedCornerShape(24.dp),
                elevation = 12.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(DeepAbyss, SteelBlue))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (uiState.userProfile?.name ?: uiState.userProfile?.username ?: "?").take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = SilverGray
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.userProfile?.name ?: uiState.userProfile?.username ?: "User Profile",
                            style = MaterialTheme.typography.titleMedium,
                            color = MistInkPrimary
                        )
                        Text(
                            text = uiState.userProfile?.email ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = PaleMist
                        )
                    }
                    Button(
                        onClick = { viewModel.logout(onLogout) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SilverGray,
                            contentColor = AbyssOnSilver
                        )
                    ) {
                        Text("Logout", color = AbyssOnSilver)
                    }
                }
            }

            // Playback Category
            SettingsSectionLabel("Playback Settings")
            SettingsTonalCard {
                SettingsSwitchRow(
                    title = "Volume Normalization",
                    subtitle = "Maintain stable volume output",
                    checked = uiState.volumeNormalization,
                    onCheckedChange = { viewModel.setVolumeNormalization(it) },
                    switchColors = switchColors
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Autoplay",
                    subtitle = "Play recommended tracks automatically",
                    checked = uiState.autoplay,
                    onCheckedChange = { viewModel.setAutoplay(it) },
                    switchColors = switchColors
                )
                SettingsDivider()
                SettingsChevronRow(
                    title = "Audio Quality",
                    subtitle = uiState.audioQuality,
                    onClick = { showQualityDialog = true }
                )
            }

            // Storage & Cache Category
            SettingsSectionLabel("Storage & Cache")
            SettingsTonalCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Player Cache", style = MaterialTheme.typography.bodyLarge, color = MistInkPrimary)
                        Text(uiState.cacheSizeStr, style = MaterialTheme.typography.bodySmall, color = PaleMist)
                    }
                    Spacer(Modifier.width(16.dp))
                    OutlinedButton(
                        onClick = { viewModel.clearCache() },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, StatusMutedCoral.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusMutedCoral)
                    ) {
                        Text("Clear Cache", maxLines = 1)
                    }
                }
            }

            // Application Options
            SettingsSectionLabel("Application Settings")
            SettingsTonalCard {
                SettingsChevronRow(
                    title = "Theme",
                    subtitle = uiState.theme,
                    onClick = { showThemeDialog = true }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Background Playback",
                    subtitle = "Keep audio streaming when screen is off",
                    checked = uiState.backgroundPlayback,
                    onCheckedChange = { viewModel.setBackgroundPlayback(it) },
                    switchColors = switchColors
                )
            }

            // Security & Account
            SettingsSectionLabel("Security & Account")
            SettingsTonalCard {
                SettingsChevronRow(
                    title = "Change Password",
                    subtitle = "Update your account security credentials",
                    onClick = {
                        currentPassword = ""
                        newPassword = ""
                        passwordChangeError = null
                        passwordChangeSuccess = null
                        showChangePasswordDialog = true
                    }
                )
                SettingsDivider()
                SettingsChevronRow(
                    title = "Reset Password",
                    subtitle = "Recover access to your account via browser",
                    onClick = {
                        try {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                android.net.Uri.parse("https://music-mu-p6h9.vercel.app/forgot-password")
                            )
                            context.startActivity(intent)
                            android.widget.Toast.makeText(
                                context,
                                "Reset your password on the browser and return to settings",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        } catch (e: Exception) {
                            android.widget.Toast.makeText(
                                context,
                                "Could not open browser",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }

            // Nearby Device Management
            SettingsSectionLabel("Nearby Device Management")
            SettingsTonalCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                try {
                                    val intent = Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                                        putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    try {
                                        context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                                    } catch (_: Exception) {
                                    }
                                }
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Audio Output Destination", style = MaterialTheme.typography.bodyLarge, color = MistInkPrimary)
                            Text("Switch between speaker and bluetooth", style = MaterialTheme.typography.bodySmall, color = PaleMist)
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Manage",
                            tint = PaleMist
                        )
                    }

                    if (uiState.activeDevices.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Active Output Devices:", style = MaterialTheme.typography.bodyMedium, color = SilverGray)
                        uiState.activeDevices.forEach { device ->
                            Text(
                                text = "• $device",
                                style = MaterialTheme.typography.bodySmall,
                                color = PaleMist,
                                modifier = Modifier.padding(top = 4.dp, start = 8.dp)
                            )
                        }
                    }
                }
            }

            // Equalizer
            SettingsSectionLabel("Audio Equalizer")
            SettingsTonalCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Enable Equalizer", style = MaterialTheme.typography.bodyLarge, color = MistInkPrimary)
                            Text("Apply custom frequency adjustments", style = MaterialTheme.typography.bodySmall, color = PaleMist)
                        }
                        Switch(
                            checked = uiState.eqEnabled,
                            onCheckedChange = { viewModel.setEqEnabled(it) },
                            colors = switchColors
                        )
                    }

                    if (uiState.eqEnabled && uiState.eqBands.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        uiState.eqBands.forEachIndexed { index, band ->
                            val freqHz = band.first
                            val levelMilliBels = band.second
                            val label = if (freqHz >= 1000) "${freqHz / 1000.0} kHz" else "$freqHz Hz"
                            val levelDb = levelMilliBels / 100

                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium, color = MistInkPrimary)
                                    Text(
                                        text = "${if (levelDb > 0) "+" else ""}$levelDb dB",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SilverGray
                                    )
                                }
                                Slider(
                                    value = levelMilliBels.toFloat(),
                                    onValueChange = { viewModel.setEqBandLevel(index, it.toInt()) },
                                    valueRange = uiState.eqRange.first.toFloat()..uiState.eqRange.second.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = SilverGray,
                                        activeTrackColor = SilverGray,
                                        inactiveTrackColor = SteelBlue.copy(alpha = 0.3f)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Smart Crossfade Settings
            SettingsSectionLabel("Smart Crossfade (Beta)")
            SettingsTonalCard {
                Column {
                    SettingsSwitchRow(
                        title = "Smart Crossfade",
                        subtitle = "Seamless transition between songs",
                        checked = uiState.smartCrossfade,
                        onCheckedChange = { viewModel.setSmartCrossfade(it) },
                        switchColors = switchColors
                    )

                    if (uiState.smartCrossfade) {
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Dynamic Fade Length",
                            subtitle = "Adapt fade length based on music style",
                            checked = uiState.dynamicFadeLength,
                            onCheckedChange = { viewModel.setDynamicFadeLength(it) },
                            switchColors = switchColors
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Loudness Matching",
                            subtitle = "Balance track levels automatically",
                            checked = uiState.loudnessMatching,
                            onCheckedChange = { viewModel.setLoudnessMatching(it) },
                            switchColors = switchColors
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Gapless Playback",
                            subtitle = "Skip fade on continuous/live albums",
                            checked = uiState.gaplessPlayback,
                            onCheckedChange = { viewModel.setGaplessPlayback(it) },
                            switchColors = switchColors
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Analyze Tracks Automatically",
                            subtitle = "Optimize next transition in background",
                            checked = uiState.analyzeSongsAuto,
                            onCheckedChange = { viewModel.setAnalyzeSongsAuto(it) },
                            switchColors = switchColors
                        )
                        SettingsDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Transition Analysis Cache", style = MaterialTheme.typography.bodyLarge, color = MistInkPrimary)
                                Text("Cached waveform peaks & loudness data", style = MaterialTheme.typography.bodySmall, color = PaleMist)
                            }
                            Spacer(Modifier.width(16.dp))
                            Button(
                                onClick = { viewModel.rebuildAnalysisCache() },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SilverGray,
                                    contentColor = AbyssOnSilver
                                )
                            ) {
                                Text("Clear Analysis", maxLines = 1, color = AbyssOnSilver)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            containerColor = AbyssSurfaceHigh,
            titleContentColor = MistInkPrimary,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Select Audio Quality") },
            text = {
                Column {
                    listOf("High", "Medium", "Low").forEach { quality ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.setAudioQuality(quality)
                                    showQualityDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.audioQuality == quality,
                                onClick = {
                                    viewModel.setAudioQuality(quality)
                                    showQualityDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = SilverGray,
                                    unselectedColor = PaleMist
                                )
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(quality, color = MistInkPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) {
                    Text("Cancel", color = SilverGray)
                }
            }
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = AbyssSurfaceHigh,
            titleContentColor = MistInkPrimary,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Select App Theme") },
            text = {
                Column {
                    listOf("System", "Dark", "Light").forEach { theme ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.setTheme(theme)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.theme == theme,
                                onClick = {
                                    viewModel.setTheme(theme)
                                    showThemeDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = SilverGray,
                                    unselectedColor = PaleMist
                                )
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(theme, color = MistInkPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Cancel", color = SilverGray)
                }
            }
        )
    }

    if (showChangePasswordDialog) {
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            containerColor = AbyssSurfaceHigh,
            titleContentColor = MistInkPrimary,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Change Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it; passwordChangeError = null },
                        label = { Text("Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SilverGray,
                            unfocusedBorderColor = SteelBlue.copy(alpha = 0.4f),
                            focusedLabelColor = SilverGray,
                            cursorColor = SilverGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it; passwordChangeError = null },
                        label = { Text("New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SilverGray,
                            unfocusedBorderColor = SteelBlue.copy(alpha = 0.4f),
                            focusedLabelColor = SilverGray,
                            cursorColor = SilverGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (passwordChangeError != null) {
                        Text(
                            text = passwordChangeError!!,
                            color = StatusMutedCoral,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (passwordChangeSuccess != null) {
                        Text(
                            text = passwordChangeSuccess!!,
                            color = StatusPositive,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (currentPassword.isBlank() || newPassword.isBlank()) {
                            passwordChangeError = "Fields cannot be empty"
                            return@Button
                        }
                        viewModel.changePassword(currentPassword, newPassword) { result ->
                            when (result) {
                                is com.appplayer.music.data.repository.ApiResult.Success -> {
                                    passwordChangeSuccess = "Password changed successfully!"
                                    passwordChangeError = null
                                }
                                is com.appplayer.music.data.repository.ApiResult.Error -> {
                                    passwordChangeError = result.message
                                    passwordChangeSuccess = null
                                }
                            }
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SilverGray,
                        contentColor = AbyssOnSilver
                    ),
                    enabled = !uiState.isLoading
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = AbyssOnSilver, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Save", color = AbyssOnSilver)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) {
                    Text("Cancel", color = PaleMist)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = PaleMist,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SettingsTonalCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AbyssSurfaceContainer,
        border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.16f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 22.dp),
        content = { Column(content = content) }
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = SteelBlue.copy(alpha = 0.18f),
        thickness = 0.6.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchColors: SwitchColors
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MistInkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PaleMist)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = switchColors
        )
    }
}

@Composable
private fun SettingsChevronRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MistInkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PaleMist)
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = PaleMist
        )
    }
}
