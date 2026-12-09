package re.ekho.gaming.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.leaderboard.LeaderboardEntry
import re.ekho.gaming.core.leaderboard.LeaderboardLoadState
import re.ekho.gaming.core.leaderboard.LeaderboardMode
import re.ekho.gaming.core.leaderboard.LeaderboardValidator
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.ErgonomicBottomBackBar
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.data.HubState
import re.ekho.gaming.ui.components.AccountAuthTab
import re.ekho.gaming.ui.components.HubAccountAuthDialog
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HubLeaderboardScreen(
    theme: GameTheme,
    hubState: HubState,
    selectedMode: LeaderboardMode,
    loadState: LeaderboardLoadState,
    isSyncing: Boolean,
    isRefreshing: Boolean = false,
    refreshNotice: String? = null,
    isSavingPseudo: Boolean,
    pseudoError: String?,
    showAuthSupportContact: Boolean = false,
    onSelectMode: (LeaderboardMode) -> Unit,
    onRefresh: () -> Unit,
    onClearPseudoError: () -> Unit,
    onRegisterAccount: (String, String, () -> Unit) -> Unit,
    onLoginAccount: (String, String, () -> Unit) -> Unit,
    onRenamePseudo: (String, () -> Unit) -> Unit,
    onChangePassword: (String, String, String, () -> Unit) -> Unit,
    onDisableLeaderboard: (Boolean, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var showAuthDialogTab by remember { mutableStateOf<AccountAuthTab?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showOfflineDialog by remember { mutableStateOf(false) }
    var pseudoDraft by remember { mutableStateOf("") }

    val globalAccent = remember(theme.accentPrimary, theme.isLight) {
        readableLeaderboardAccent(theme.accentPrimary, theme.isLight)
    }
    val goldTint = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold
    val lightBorder = if (theme.isLight) Color(0x3D0F172A) else theme.cardBorder
    val isBusy = isSyncing || isRefreshing || loadState is LeaderboardLoadState.Loading

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.statusBars))
                .navigationBarsPadding()
                .widthIn(max = 620.dp)
                .align(Alignment.Center)
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = goldTint,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CLASSEMENT",
                        style = MaterialTheme.typography.headlineMedium,
                        color = theme.textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Classement global • Tous les jeux",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isBusy,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("leaderboard_refresh_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp,
                            color = theme.accentPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Actualiser le classement",
                            tint = theme.accentPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Profile Card (Offline vs Online)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (hubState.leaderboardEnabled) {
                        theme.positiveAccent.copy(alpha = 0.65f)
                    } else {
                        lightBorder
                    }
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (!hubState.leaderboardEnabled || hubState.playerPseudo.isBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = theme.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Mode 100% hors-ligne",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Aucune donnée n'est envoyée sans votre accord. Créez un compte ou connectez-vous pour publier vos records et activer la sauvegarde Cloud.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onClearPseudoError()
                                    showAuthDialogTab = AccountAuthTab.REGISTER
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("leaderboard_register_btn"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = theme.accentPrimary,
                                    contentColor = theme.onAccentPrimary
                                )
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Créer un compte", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    onClearPseudoError()
                                    showAuthDialogTab = AccountAuthTab.LOGIN
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("leaderboard_login_btn"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.7f))
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Login,
                                    contentDescription = null,
                                    tint = theme.accentSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Se connecter", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary, maxLines = 1)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = theme.positiveAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = hubState.playerPseudo,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = theme.textPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = theme.positiveAccent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, theme.positiveAccent.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "En ligne",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = theme.positiveAccent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Scores & sauvegarde Cloud synchronisés automatiquement.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pseudoDraft = hubState.playerPseudo
                                    onClearPseudoError()
                                    showRenameDialog = true
                                },
                                modifier = Modifier.weight(1f).height(38.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, lightBorder)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Pseudo", fontSize = 12.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    onClearPseudoError()
                                    showPasswordDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("leaderboard_password_btn"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, lightBorder)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Mot de passe", fontSize = 12.sp, maxLines = 1)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { showOfflineDialog = true },
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                        ) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Passer hors-ligne", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode Toggle (Campagne vs Infini Global)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LeaderboardModeButton(
                    icon = Icons.Rounded.Star,
                    label = "Campagne",
                    selected = selectedMode == LeaderboardMode.CAMPAIGN,
                    accent = goldTint,
                    theme = theme,
                    onClick = { onSelectMode(LeaderboardMode.CAMPAIGN) },
                    modifier = Modifier.weight(1f)
                )
                LeaderboardModeButton(
                    icon = Icons.Rounded.AllInclusive,
                    label = "Infini",
                    selected = selectedMode == LeaderboardMode.ENDLESS,
                    accent = theme.accentSecondary,
                    theme = theme,
                    onClick = { onSelectMode(LeaderboardMode.ENDLESS) },
                    modifier = Modifier.weight(1f)
                )
            }

            // "Ma position" Summary Banner when Loaded & ranked
            val loadedData = (loadState as? LeaderboardLoadState.Loaded)?.data
            val myEntry = loadedData?.myEntry
            if (loadedData != null && myEntry != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = globalAccent.copy(alpha = if (theme.isLight) 0.12f else 0.18f),
                    border = BorderStroke(1.2.dp, globalAccent.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Votre rang : #${myEntry.rank} / ${loadedData.totalPlayers}",
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (selectedMode == LeaderboardMode.CAMPAIGN) {
                                "★ ${myEntry.primaryScore} • ${formatScore(myEntry.secondaryScore)} pts"
                            } else {
                                "${formatScore(myEntry.primaryScore)} pts • ${myEntry.secondaryScore} vagues"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = globalAccent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if ((isRefreshing || isSyncing) && loadState is LeaderboardLoadState.Loaded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50)),
                        color = globalAccent,
                        trackColor = globalAccent.copy(alpha = 0.20f)
                    )
                    Text(
                        text = "Mise à jour du classement en cours...",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (!refreshNotice.isNullOrBlank() && loadState is LeaderboardLoadState.Loaded) {
                Text(
                    text = refreshNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }

            // Ranked List / Status States
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp)
            ) {
                when (loadState) {
                    LeaderboardLoadState.Idle,
                    LeaderboardLoadState.Loading -> {
                        item {
                            LeaderboardStatusCard(theme = theme) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(34.dp),
                                    color = theme.accentPrimary,
                                    strokeWidth = 3.dp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Chargement du classement global (${selectedMode.label})...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    LeaderboardLoadState.NoInternet -> {
                        item {
                            LeaderboardStatusCard(theme = theme) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = DangerRed,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Connexion Internet requise",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Le reste d'EkHo Gaming fonctionne 100% hors-ligne.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(12.dp)) {
                                    Text("Réessayer")
                                }
                            }
                        }
                    }

                    LeaderboardLoadState.NotConfigured -> {
                        item {
                            LeaderboardStatusCard(theme = theme) {
                                Text(
                                    text = "Classement non configuré",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Aucune URL de serveur n'est configurée dans cette build.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    is LeaderboardLoadState.Error -> {
                        item {
                            LeaderboardStatusCard(theme = theme) {
                                Text(
                                    text = "Impossible de charger le classement",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = loadState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DangerRed,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(12.dp)) {
                                    Text("Réessayer")
                                }
                            }
                        }
                    }

                    is LeaderboardLoadState.Loaded -> {
                        if (loadState.data.entries.isEmpty()) {
                            item {
                                LeaderboardStatusCard(theme = theme) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = goldTint,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Aucun score publié pour l'instant",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = theme.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (hubState.leaderboardEnabled) {
                                            "Terminez une partie en mode ${selectedMode.label} sur l'un des jeux pour prendre la 1re place !"
                                        } else {
                                            "Créez un compte ou connectez-vous ci-dessus pour être le premier au classement global ${selectedMode.label} !"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            items(loadState.data.entries, key = { "${it.rank}_${it.pseudo}" }) { entry ->
                                LeaderboardEntryRow(
                                    entry = entry,
                                    mode = selectedMode,
                                    gameAccent = globalAccent,
                                    goldTint = goldTint,
                                    theme = theme
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ErgonomicBottomBackBar(
                theme = theme,
                onBack = onBack,
                backTestTag = "leaderboard_back_btn"
            )
        }

        showAuthDialogTab?.let { initialTab ->
            HubAccountAuthDialog(
                theme = theme,
                initialTab = initialTab,
                isBusy = isSavingPseudo,
                errorMessage = pseudoError,
                showSupportContact = showAuthSupportContact,
                onClearError = onClearPseudoError,
                onRegisterAccount = onRegisterAccount,
                onLoginAccount = onLoginAccount,
                onDismiss = { showAuthDialogTab = null }
            )
        }

        if (showRenameDialog) {
            val sanitizedPreview = LeaderboardValidator.sanitizePseudo(pseudoDraft)
            val charCount = sanitizedPreview.length
            AlertDialog(
                onDismissRequest = {
                    if (!isSavingPseudo) {
                        onClearPseudoError()
                        showRenameDialog = false
                    }
                },
                containerColor = theme.surfaceElevated,
                title = {
                    Text(
                        text = "Modifier votre pseudo",
                        color = theme.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Votre pseudo est unique et visible dans le classement public (${LeaderboardValidator.MIN_PSEUDO_LENGTH} à ${LeaderboardValidator.MAX_PSEUDO_LENGTH} caractères).",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                        OutlinedTextField(
                            value = pseudoDraft,
                            onValueChange = { raw ->
                                if (raw.length <= LeaderboardValidator.MAX_PSEUDO_LENGTH + 4) {
                                    pseudoDraft = raw
                                    if (pseudoError != null) onClearPseudoError()
                                }
                            },
                            singleLine = true,
                            enabled = !isSavingPseudo,
                            label = { Text("Pseudo") },
                            supportingText = {
                                Text(
                                    text = "$charCount/${LeaderboardValidator.MAX_PSEUDO_LENGTH} • Lettres, chiffres, espaces, _, -, .",
                                    color = theme.textSecondary
                                )
                            },
                            isError = pseudoError != null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = theme.textPrimary,
                                unfocusedTextColor = theme.textPrimary,
                                focusedBorderColor = theme.accentPrimary,
                                unfocusedBorderColor = lightBorder,
                                focusedLabelColor = theme.accentPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("leaderboard_pseudo_input")
                        )
                        if (!pseudoError.isNullOrBlank()) {
                            Text(
                                text = pseudoError,
                                style = MaterialTheme.typography.bodySmall,
                                color = DangerRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isSavingPseudo) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Vérification de la disponibilité...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onRenamePseudo(pseudoDraft) {
                                showRenameDialog = false
                            }
                        },
                        enabled = !isSavingPseudo && LeaderboardValidator.isValidPseudo(pseudoDraft),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accentPrimary,
                            contentColor = theme.onAccentPrimary
                        )
                    ) {
                        Text("Enregistrer", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            onClearPseudoError()
                            showRenameDialog = false
                        },
                        enabled = !isSavingPseudo
                    ) {
                        Text("Annuler", color = theme.textSecondary)
                    }
                }
            )
        }

        if (showPasswordDialog) {
            var currentPw by remember { mutableStateOf("") }
            var newPw by remember { mutableStateOf("") }
            var confirmPw by remember { mutableStateOf("") }
            var pwVisible by remember { mutableStateOf(false) }

            val newValid = LeaderboardValidator.isValidPassword(newPw)
            val matchValid = newPw == confirmPw
            val canSavePw = !isSavingPseudo &&
                LeaderboardValidator.isValidPassword(currentPw) &&
                newValid &&
                matchValid &&
                newPw != currentPw

            AlertDialog(
                onDismissRequest = {
                    if (!isSavingPseudo) {
                        onClearPseudoError()
                        showPasswordDialog = false
                    }
                },
                containerColor = theme.surfaceElevated,
                title = {
                    Text(
                        text = "Modifier le mot de passe",
                        color = theme.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Votre mot de passe reste chiffré avant l'envoi (6 caractères minimum).",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                        val visual = if (pwVisible) VisualTransformation.None else PasswordVisualTransformation()
                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = theme.textPrimary,
                            unfocusedTextColor = theme.textPrimary,
                            focusedBorderColor = theme.accentPrimary,
                            unfocusedBorderColor = lightBorder,
                            focusedLabelColor = theme.accentPrimary
                        )
                        OutlinedTextField(
                            value = currentPw,
                            onValueChange = {
                                if (it.length <= LeaderboardValidator.MAX_PASSWORD_LENGTH) {
                                    currentPw = it
                                    if (pseudoError != null) onClearPseudoError()
                                }
                            },
                            singleLine = true,
                            enabled = !isSavingPseudo,
                            visualTransformation = visual,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            label = { Text("Mot de passe actuel") },
                            trailingIcon = {
                                IconButton(onClick = { pwVisible = !pwVisible }) {
                                    Icon(
                                        imageVector = if (pwVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = theme.textSecondary
                                    )
                                }
                            },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("leaderboard_current_pw_input")
                        )
                        OutlinedTextField(
                            value = newPw,
                            onValueChange = {
                                if (it.length <= LeaderboardValidator.MAX_PASSWORD_LENGTH) {
                                    newPw = it
                                    if (pseudoError != null) onClearPseudoError()
                                }
                            },
                            singleLine = true,
                            enabled = !isSavingPseudo,
                            visualTransformation = visual,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            label = { Text("Nouveau mot de passe") },
                            supportingText = {
                                val msg = when {
                                    newPw.isNotEmpty() && newPw == currentPw -> "Doit être différent de l'actuel"
                                    newPw.isNotEmpty() && !newValid -> "Minimum ${LeaderboardValidator.MIN_PASSWORD_LENGTH} caractères"
                                    else -> "6 caractères minimum"
                                }
                                Text(msg, color = theme.textSecondary)
                            },
                            isError = newPw.isNotEmpty() && (!newValid || newPw == currentPw),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("leaderboard_new_pw_input")
                        )
                        OutlinedTextField(
                            value = confirmPw,
                            onValueChange = {
                                if (it.length <= LeaderboardValidator.MAX_PASSWORD_LENGTH) {
                                    confirmPw = it
                                    if (pseudoError != null) onClearPseudoError()
                                }
                            },
                            singleLine = true,
                            enabled = !isSavingPseudo,
                            visualTransformation = visual,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            label = { Text("Confirmer le nouveau") },
                            isError = confirmPw.isNotEmpty() && !matchValid,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("leaderboard_confirm_pw_input")
                        )

                        if (!pseudoError.isNullOrBlank()) {
                            Text(
                                text = pseudoError,
                                style = MaterialTheme.typography.bodySmall,
                                color = DangerRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (showAuthSupportContact && !pseudoError.isNullOrBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = theme.surfaceCard,
                                border = BorderStroke(1.dp, lightBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Mot de passe oublié ? Contactez le support :",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.textSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/message/G5VZMORW65IQI1")))
                                                }
                                            },
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Text("WhatsApp", fontSize = 11.sp, color = Color(0xFF10B981), fontWeight = FontWeight.SemiBold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val subj = Uri.encode("EkHo Gaming - Mot de passe oublié (${hubState.playerPseudo})")
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:contact@ekho.re?subject=$subj")))
                                                }
                                            },
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(14.dp), tint = theme.accentPrimary)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("E-mail", fontSize = 11.sp, color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                        if (isSavingPseudo) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Mise à jour sécurisée...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onChangePassword(currentPw, newPw, confirmPw) {
                                showPasswordDialog = false
                            }
                        },
                        enabled = canSavePw,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accentPrimary,
                            contentColor = theme.onAccentPrimary
                        )
                    ) {
                        Text("Enregistrer", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            onClearPseudoError()
                            showPasswordDialog = false
                        },
                        enabled = !isSavingPseudo
                    ) {
                        Text("Annuler", color = theme.textSecondary)
                    }
                }
            )
        }

        if (showOfflineDialog) {
            AlertDialog(
                onDismissRequest = { if (!isSavingPseudo) showOfflineDialog = false },
                containerColor = theme.surfaceElevated,
                title = { Text("Repasser en mode hors-ligne ?", color = theme.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Vous pouvez soit vous déconnecter en gardant votre compte, vos scores et votre sauvegarde Cloud pour vous reconnecter plus tard, soit tout supprimer en ligne.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                        OutlinedButton(
                            onClick = {
                                onDisableLeaderboard(false) { showOfflineDialog = false }
                            },
                            enabled = !isSavingPseudo,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.7f))
                        ) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Se déconnecter (garder compte)", color = theme.textPrimary)
                        }
                        OutlinedButton(
                            onClick = {
                                onDisableLeaderboard(true) { showOfflineDialog = false }
                            },
                            enabled = !isSavingPseudo,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Supprimer mon compte en ligne")
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(
                        onClick = { showOfflineDialog = false },
                        enabled = !isSavingPseudo
                    ) {
                        Text("Annuler", color = theme.textSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun LeaderboardEntryRow(
    entry: LeaderboardEntry,
    mode: LeaderboardMode,
    gameAccent: Color,
    goldTint: Color,
    theme: GameTheme
) {
    val rankColor = when (entry.rank) {
        1 -> goldTint
        2 -> if (theme.isLight) Color(0xFF64748B) else Color(0xFFCBD5E1)
        3 -> if (theme.isLight) Color(0xFFB45309) else Color(0xFFF59E0B)
        else -> theme.textSecondary
    }
    val borderStroke = when {
        entry.isMe -> BorderStroke(1.6.dp, gameAccent)
        entry.rank in 1..3 -> BorderStroke(1.1.dp, rankColor.copy(alpha = 0.55f))
        else -> BorderStroke(1.dp, if (theme.isLight) Color(0x330F172A) else theme.cardBorder)
    }
    val rowBg = if (entry.isMe) {
        if (theme.isLight) gameAccent.copy(alpha = 0.08f) else gameAccent.copy(alpha = 0.14f)
    } else {
        theme.surfaceCard
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = rowBg,
        border = borderStroke
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
                color = rankColor.copy(alpha = if (entry.rank <= 3) 0.18f else 0.10f),
                border = BorderStroke(1.dp, rankColor.copy(alpha = if (entry.rank <= 3) 0.7f else 0.35f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#${entry.rank}",
                        style = MaterialTheme.typography.labelMedium,
                        color = rankColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.pseudo,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = theme.textPrimary,
                        fontWeight = if (entry.isMe) FontWeight.ExtraBold else FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.isMe) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = gameAccent
                        ) {
                            Text(
                                text = "Vous",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (theme.isLight) Color.White else Color(0xFF060913),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (mode == LeaderboardMode.CAMPAIGN) {
                        val gamesLabel = if (entry.gamesCount > 1) "jeux" else "jeu"
                        "${entry.gamesCount} $gamesLabel • ${entry.badges} badges"
                    } else {
                        val wavesLabel = if (entry.secondaryScore > 1) "vagues" else "vague"
                        val gamesLabel = if (entry.gamesCount > 1) "jeux" else "jeu"
                        "${entry.secondaryScore} $wavesLabel • ${entry.gamesCount} $gamesLabel"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                if (mode == LeaderboardMode.CAMPAIGN) {
                    Text(
                        text = "★ ${entry.primaryScore}",
                        style = MaterialTheme.typography.titleMedium,
                        color = goldTint,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${formatScore(entry.secondaryScore)} pts",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = formatScore(entry.primaryScore),
                        style = MaterialTheme.typography.titleMedium,
                        color = gameAccent,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "points",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaderboardModeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        theme.isLight && selected -> accent
        theme.isLight -> Color.White
        selected -> accent.copy(alpha = 0.2f)
        else -> theme.surfaceCard
    }
    val borderColor = when {
        selected -> accent
        theme.isLight -> Color(0x470F172A)
        else -> theme.cardBorder
    }
    val contentTint = when {
        theme.isLight && selected -> Color.White
        selected -> accent
        else -> theme.textSecondary
    }
    val labelColor = when {
        theme.isLight && selected -> Color.White
        theme.isLight -> Color(0xFF334155)
        selected -> theme.textPrimary
        else -> theme.textSecondary
    }
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = contentTint, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = labelColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LeaderboardStatusCard(
    theme: GameTheme,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = theme.surfaceCard,
        border = BorderStroke(1.dp, if (theme.isLight) Color(0x330F172A) else theme.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

private fun readableLeaderboardAccent(rawAccent: Color, isLightTheme: Boolean): Color {
    if (!isLightTheme) return rawAccent
    val luminance = 0.2126f * rawAccent.red + 0.7152f * rawAccent.green + 0.0722f * rawAccent.blue
    if (luminance <= 0.46f) return rawAccent
    val factor = 0.50f
    return Color(
        red = (rawAccent.red * factor).coerceIn(0f, 1f),
        green = (rawAccent.green * factor).coerceIn(0f, 1f),
        blue = (rawAccent.blue * factor).coerceIn(0f, 1f),
        alpha = rawAccent.alpha
    )
}

private fun formatScore(value: Int): String =
    NumberFormat.getIntegerInstance(Locale.FRANCE).format(value)
