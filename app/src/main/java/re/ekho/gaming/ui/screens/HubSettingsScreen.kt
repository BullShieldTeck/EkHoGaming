package re.ekho.gaming.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.audio.MusicPackUiState
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.components.SfxIcon
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.data.HubRepository
import re.ekho.gaming.data.HubState
import re.ekho.gaming.notifications.HubStreakReminderManager
import re.ekho.gaming.ui.components.HubAccountProfileCard
import java.util.Locale

@Composable
fun HubSettingsScreen(
    theme: GameTheme,
    hubState: HubState,
    appVersionName: String,
    musicState: MusicPlaybackState,
    musicPackState: MusicPackUiState,
    isCheckingUpdate: Boolean,
    statusBanner: String?,
    onDismissBanner: () -> Unit,
    isSavingPseudo: Boolean,
    pseudoError: String?,
    showAuthSupportContact: Boolean,
    onClearPseudoError: () -> Unit,
    onRegisterAccount: (String, String, () -> Unit) -> Unit,
    onLoginAccount: (String, String, () -> Unit) -> Unit,
    onRenamePseudo: (String, () -> Unit) -> Unit,
    onChangePassword: (String, String, String, () -> Unit) -> Unit,
    onDisableLeaderboard: (Boolean, () -> Unit) -> Unit,
    onSelectHubTheme: (String) -> Unit,
    onToggleMusic: () -> Unit,
    onPreviousMusic: () -> Unit,
    onNextMusic: () -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onToggleSound: () -> Unit,
    onSetSoundVolume: (Float) -> Unit,
    onPreviewSfxVolume: () -> Unit,
    onDownloadMusicPack: () -> Unit,
    onCancelMusicPackDownload: () -> Unit,
    onDeleteMusicPack: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleScreenShake: () -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit = {},
    onSetUnlockAllThemes: (Boolean) -> Unit,
    onSetStreakReminderEnabled: (Boolean) -> Unit,
    onSetStreakReminderTime: (Int, Int) -> Unit,
    onTestStreakReminder: () -> Unit,
    onExportBackupUri: (android.net.Uri) -> Unit,
    onImportBackupUri: (android.net.Uri) -> Unit,
    onCheckUpdate: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    var showDeletePackConfirm by remember { mutableStateOf(false) }
    var pendingTestAfterGrant by remember { mutableStateOf(false) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionDeniedNote = !granted
        if (granted && pendingTestAfterGrant) {
            onTestStreakReminder()
        }
        pendingTestAfterGrant = false
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackupUri(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackupUri(uri)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.statusBars))
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)
        ) {
            Text(
                text = "RÉGLAGES DU HUB",
                style = MaterialTheme.typography.headlineLarge,
                color = theme.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Compte, apparence, audio Open Lo-Fi, rappels et sauvegarde globale",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textSecondary
            )

            if (!statusBanner.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    onClick = onDismissBanner,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = theme.accentPrimary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = theme.textPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Player Account Card (sync / register / login / rename / password / offline)
                HubAccountProfileCard(
                    theme = theme,
                    hubState = hubState,
                    isSavingPseudo = isSavingPseudo,
                    pseudoError = pseudoError,
                    showAuthSupportContact = showAuthSupportContact,
                    onClearPseudoError = onClearPseudoError,
                    onRegisterAccount = onRegisterAccount,
                    onLoginAccount = onLoginAccount,
                    onRenamePseudo = onRenamePseudo,
                    onChangePassword = onChangePassword,
                    onDisableLeaderboard = onDisableLeaderboard,
                    cornerRadius = 22
                )

                // Hub Theme Card (Automatique / AMOLED Pur / Clair Pur)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = theme.accentPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Apparence du Hub",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val modeSubtitle = when (hubState.selectedThemeId) {
                            HubRepository.THEME_AUTO ->
                                "Automatique : suit le téléphone (actuellement ${if (isSystemDark) "AMOLED Pur" else "Clair Pur"})"
                            GameThemes.PureLight.id -> "Clair Pur : fond blanc lumineux et contrasté"
                            else -> "AMOLED Pur : noir absolu minimaliste"
                        }
                        Text(
                            text = modeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HubThemeModeButton(
                                icon = Icons.Rounded.BrightnessAuto,
                                label = "Auto",
                                selected = hubState.selectedThemeId == HubRepository.THEME_AUTO,
                                accent = theme.accentPrimary,
                                theme = theme,
                                onClick = { onSelectHubTheme(HubRepository.THEME_AUTO) },
                                modifier = Modifier.weight(1f)
                            )
                            HubThemeModeButton(
                                icon = Icons.Rounded.DarkMode,
                                label = "AMOLED",
                                selected = hubState.selectedThemeId == GameThemes.AmoledPure.id,
                                accent = theme.accentSecondary,
                                theme = theme,
                                onClick = { onSelectHubTheme(GameThemes.AmoledPure.id) },
                                modifier = Modifier.weight(1f)
                            )
                            HubThemeModeButton(
                                icon = Icons.Rounded.LightMode,
                                label = "Clair",
                                selected = hubState.selectedThemeId == GameThemes.PureLight.id,
                                accent = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold,
                                theme = theme,
                                onClick = { onSelectHubTheme(GameThemes.PureLight.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Les thèmes des jeux se choisissent directement dans chaque jeu.",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary
                        )
                    }
                }

                // Audio & Volume Controls (shared across Hub & all games)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        HubSettingToggleRow(
                            title = "Musique d'ambiance Lo-Fi",
                            subtitle = "Partagée entre le Hub et tous vos jeux",
                            checked = hubState.musicEnabled,
                            accent = theme.accentSecondary,
                            theme = theme,
                            onCheckedChange = { onToggleMusic() },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (hubState.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = null,
                                    tint = if (hubState.musicEnabled) theme.accentSecondary else theme.textSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Volume musique", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                            Text("${(hubState.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = theme.accentSecondary)
                        }
                        Slider(
                            value = hubState.musicVolume,
                            onValueChange = onSetMusicVolume,
                            valueRange = 0f..1f,
                            enabled = hubState.musicEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = theme.accentSecondary,
                                activeTrackColor = theme.accentSecondary
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPreviousMusic,
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, theme.cardBorder)
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Précédente", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onNextMusic,
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.65f))
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = theme.accentSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Suivante", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        HorizontalDivider(
                            color = theme.cardBorder,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )

                        HubSettingToggleRow(
                            title = "Effets sonores synthétisés",
                            subtitle = "Bruitages locaux sans latence",
                            checked = hubState.soundEnabled,
                            accent = theme.accentPrimary,
                            theme = theme,
                            onCheckedChange = { onToggleSound() },
                            leadingIcon = {
                                SfxIcon(
                                    enabled = hubState.soundEnabled,
                                    tint = if (hubState.soundEnabled) theme.accentPrimary else theme.textSecondary,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Volume bruitages", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                            Text("${(hubState.soundVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = theme.accentPrimary)
                        }
                        Slider(
                            value = hubState.soundVolume,
                            onValueChange = onSetSoundVolume,
                            onValueChangeFinished = onPreviewSfxVolume,
                            valueRange = 0f..1f,
                            enabled = hubState.soundEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = theme.accentPrimary,
                                activeTrackColor = theme.accentPrimary
                            )
                        )
                        HorizontalDivider(
                            color = theme.cardBorder,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                        HubSettingToggleRow(
                            title = "Retours haptiques",
                            subtitle = "Vibrations subtiles aux impacts",
                            checked = hubState.hapticsEnabled,
                            accent = theme.accentPrimary,
                            theme = theme,
                            onCheckedChange = { onToggleHaptics() }
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        HubSettingToggleRow(
                            title = "Tremblements d'écran",
                            subtitle = "Micro-secousses lors des impacts puissants",
                            checked = hubState.screenShakeEnabled,
                            accent = theme.accentPrimary,
                            theme = theme,
                            onCheckedChange = { onToggleScreenShake() }
                        )
                    }
                }

                // Shared Open Lo-Fi Pack Manager (download once, shared across ALL games)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = theme.accentSecondary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Pack complet Open Lo-Fi",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        when (musicPackState) {
                            is MusicPackUiState.NotInstalled -> {
                                Text(
                                    text = "${musicPackState.bundledCount} pistes intégrées par défaut. Téléchargez le pack complet une seule fois (${musicPackState.extraAvailableCount} pistes, ~${musicPackState.estimatedSizeMb} Mo) pour tous vos jeux.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onDownloadMusicPack,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.accentSecondary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Télécharger le pack complet (${musicPackState.extraAvailableCount} pistes)")
                                }
                            }
                            is MusicPackUiState.Downloading -> {
                                val progress = musicPackState.progress
                                Text(musicPackState.phase, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                Spacer(modifier = Modifier.height(8.dp))
                                if (progress != null) {
                                    LinearProgressIndicator(
                                        progress = { progress.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                        color = theme.accentSecondary,
                                        trackColor = theme.cardBorder
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                        color = theme.accentSecondary,
                                        trackColor = theme.cardBorder
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onCancelMusicPackDownload,
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                                ) {
                                    Text("Annuler le téléchargement")
                                }
                            }
                            is MusicPackUiState.Installed -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = theme.positiveAccent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${musicPackState.bundledCount + musicPackState.extraCount} pistes actives (${String.format(Locale.getDefault(), "%.1f", musicPackState.diskSizeBytes / (1024f * 1024f))} Mo)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = theme.positiveAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { showDeletePackConfirm = true },
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Supprimer le pack (garder 15 pistes)")
                                }
                            }
                            is MusicPackUiState.Error -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(musicPackState.message, style = MaterialTheme.typography.bodyMedium, color = DangerRed)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onDownloadMusicPack,
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Réessayer")
                                }
                            }
                        }
                    }
                }

                // Full JSON Backup Card (Export / Import)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Sauvegarde globale (.json)",
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Exportez ou restaurez toute votre progression (Hub, AstraStack, PrismBreak, série et thèmes personnalisés).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { exportBackupLauncher.launch("ekho_gaming_backup.json") },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = theme.accentPrimary,
                                    contentColor = theme.onAccentPrimary
                                )
                            ) {
                                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Exporter", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.7f))
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Importer")
                            }
                        }
                    }
                }

                // Daily Streak Reminder Card (global Hub notification)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = theme.accentPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Rappel quotidien de série",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HubSettingToggleRow(
                            title = "Notification automatique",
                            subtitle = "Rappel local pour ne jamais casser votre série globale",
                            checked = hubState.streakReminderEnabled,
                            accent = theme.accentPrimary,
                            theme = theme,
                            onCheckedChange = { wantEnabled ->
                                onSetStreakReminderEnabled(wantEnabled)
                                if (wantEnabled &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !HubStreakReminderManager.hasNotificationPermission(context)
                                ) {
                                    pendingTestAfterGrant = false
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    permissionDeniedNote = false
                                }
                            }
                        )
                        if (hubState.streakReminderEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val formattedTime = String.format(
                                Locale.getDefault(),
                                "%02d:%02d",
                                hubState.streakReminderHour,
                                hubState.streakReminderMinute
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Heure du rappel", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                    Text("Chaque jour à $formattedTime", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                                }
                                Surface(
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m -> onSetStreakReminderTime(h, m) },
                                            hubState.streakReminderHour,
                                            hubState.streakReminderMinute,
                                            true
                                        ).show()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = theme.accentPrimary.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.7f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = theme.accentPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(formattedTime, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !HubStreakReminderManager.hasNotificationPermission(context)
                                    ) {
                                        pendingTestAfterGrant = true
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onTestStreakReminder()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.65f))
                            ) {
                                Text("Tester la notification")
                            }
                        }
                        if (permissionDeniedNote) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Permission notification refusée : activez-la dans les paramètres Android.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = DangerRed
                            )
                        }
                    }
                }

                // Keep Screen On + Unlock All Built-In Themes Toggles
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HubSettingToggleRow(
                            title = "Garder l'écran allumé",
                            subtitle = "Empêche la mise en veille dans le Hub et tous les jeux",
                            checked = hubState.keepScreenOn,
                            accent = theme.accentPrimary,
                            theme = theme,
                            onCheckedChange = onSetKeepScreenOn
                        )
                        HubSettingToggleRow(
                            title = "Débloquer tous les thèmes (Libre)",
                            subtitle = "Accès immédiat aux ${GameThemes.all.size} thèmes intégrés dans tous vos jeux",
                            checked = hubState.unlockAllThemes,
                            accent = theme.accentSecondary,
                            theme = theme,
                            onCheckedChange = onSetUnlockAllThemes
                        )
                    }
                }

                // Hub Update Check
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, theme.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Mises à jour EkHo Gaming", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                        Text(
                            text = "Version installée : v$appVersionName • Met à jour le Hub et tous les jeux",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onCheckUpdate,
                            enabled = !isCheckingUpdate,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hub_settings_update_btn"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.7f))
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = theme.accentPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isCheckingUpdate) "Vérification..." else "Vérifier les mises à jour")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))
            ErgonomicBottomBackBar(
                theme = theme,
                onBack = onBack,
                backTestTag = "hub_settings_back"
            )
        }

        if (showDeletePackConfirm) {
            AlertDialog(
                onDismissRequest = { showDeletePackConfirm = false },
                containerColor = theme.surfaceElevated,
                title = { Text("Supprimer le pack audio ?", color = theme.textPrimary) },
                text = {
                    Text(
                        "Les pistes téléchargées seront supprimées, mais vos 15 morceaux Lo-Fi intégrés resteront disponibles dans tous les jeux.",
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showDeletePackConfirm = false
                        onDeleteMusicPack()
                    }) {
                        Text("Supprimer", color = DangerRed)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeletePackConfirm = false }) {
                        Text("Annuler", color = theme.accentPrimary)
                    }
                }
            )
        }
    }
}

@Composable
private fun HubThemeModeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else theme.textPrimary.copy(alpha = 0.04f),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) accent else theme.cardBorder
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else theme.textSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) theme.textPrimary else theme.textSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun HubSettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    theme: GameTheme,
    onCheckedChange: (Boolean) -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = theme.onAccentPrimary,
                checkedTrackColor = accent
            )
        )
    }
}
