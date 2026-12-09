package re.ekho.gaming.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.leaderboard.LeaderboardValidator
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.data.HubState

@Composable
fun HubAccountProfileCard(
    theme: GameTheme,
    hubState: HubState,
    isSavingPseudo: Boolean,
    pseudoError: String?,
    showAuthSupportContact: Boolean,
    onClearPseudoError: () -> Unit,
    onRegisterAccount: (String, String, () -> Unit) -> Unit,
    onLoginAccount: (String, String, () -> Unit) -> Unit,
    onRenamePseudo: (String, () -> Unit) -> Unit,
    onChangePassword: (String, String, String, () -> Unit) -> Unit,
    onDisableLeaderboard: (Boolean, () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 20
) {
    val context = LocalContext.current
    val lightBorder = if (theme.isLight) Color(0x3D0F172A) else theme.cardBorder

    var showAuthDialogTab by remember { mutableStateOf<AccountAuthTab?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showOfflineDialog by remember { mutableStateOf(false) }
    var pseudoDraft by remember { mutableStateOf("") }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius.dp),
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
