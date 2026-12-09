package re.ekho.gaming.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import re.ekho.gaming.core.leaderboard.LeaderboardValidator
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme

enum class AccountAuthTab {
    REGISTER,
    LOGIN
}

@Composable
fun HubAccountOnboardingDialog(
    theme: GameTheme,
    isBusy: Boolean,
    errorMessage: String?,
    showSupportContact: Boolean = false,
    onClearError: () -> Unit,
    onRegisterAccount: (String, String, () -> Unit) -> Unit,
    onLoginAccount: (String, String, () -> Unit) -> Unit,
    onPlayGuest: () -> Unit
) {
    var activeTab by remember { mutableStateOf<AccountAuthTab?>(null) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnClickOutside = false,
            dismissOnBackPress = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            shape = RoundedCornerShape(26.dp),
            color = theme.surfaceElevated,
            border = BorderStroke(1.5.dp, theme.accentPrimary.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (activeTab == null) {
                    val goldTint = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .background(theme.accentPrimary.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = goldTint,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "CLASSEMENT & SAUVEGARDE",
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accentPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Comment souhaitez-vous jouer ?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = theme.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Créez un compte pour participer aux classements et sauvegarder votre progression dans le Cloud, ou jouez à 100% hors-ligne en invité.",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = {
                            onClearError()
                            activeTab = AccountAuthTab.REGISTER
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("onboarding_register_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accentPrimary,
                            contentColor = theme.onAccentPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Créer un compte", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            onClearError()
                            activeTab = AccountAuthTab.LOGIN
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("onboarding_login_btn"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, theme.accentSecondary.copy(alpha = 0.75f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = null,
                            tint = theme.accentSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Se connecter", color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onPlayGuest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("onboarding_guest_btn"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, theme.cardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textSecondary)
                    ) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Jouer en invité (hors-ligne)")
                    }
                } else {
                    AccountAuthFormContent(
                        theme = theme,
                        tab = activeTab!!,
                        isBusy = isBusy,
                        errorMessage = errorMessage,
                        showSupportContact = showSupportContact,
                        onSelectTab = { newTab ->
                            onClearError()
                            activeTab = newTab
                        },
                        onClearError = onClearError,
                        onSubmitRegister = { pseudo, password ->
                            onRegisterAccount(pseudo, password) {}
                        },
                        onSubmitLogin = { pseudo, password ->
                            onLoginAccount(pseudo, password) {}
                        },
                        secondaryLabel = "Retour",
                        onSecondaryClick = {
                            onClearError()
                            activeTab = null
                        },
                        guestShortcutLabel = "Ou continuer en invité",
                        onGuestShortcutClick = onPlayGuest
                    )
                }
            }
        }
    }
}

@Composable
fun HubAccountAuthDialog(
    theme: GameTheme,
    initialTab: AccountAuthTab,
    isBusy: Boolean,
    errorMessage: String?,
    showSupportContact: Boolean = false,
    onClearError: () -> Unit,
    onRegisterAccount: (String, String, () -> Unit) -> Unit,
    onLoginAccount: (String, String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    Dialog(
        onDismissRequest = {
            if (!isBusy) {
                onClearError()
                onDismiss()
            }
        }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            shape = RoundedCornerShape(24.dp),
            color = theme.surfaceElevated,
            border = BorderStroke(1.4.dp, theme.accentPrimary.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                AccountAuthFormContent(
                    theme = theme,
                    tab = activeTab,
                    isBusy = isBusy,
                    errorMessage = errorMessage,
                    showSupportContact = showSupportContact,
                    onSelectTab = { newTab ->
                        onClearError()
                        activeTab = newTab
                    },
                    onClearError = onClearError,
                    onSubmitRegister = { pseudo, password ->
                        onRegisterAccount(pseudo, password, onDismiss)
                    },
                    onSubmitLogin = { pseudo, password ->
                        onLoginAccount(pseudo, password, onDismiss)
                    },
                    secondaryLabel = "Annuler",
                    onSecondaryClick = {
                        onClearError()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun AccountAuthFormContent(
    theme: GameTheme,
    tab: AccountAuthTab,
    isBusy: Boolean,
    errorMessage: String?,
    showSupportContact: Boolean = false,
    onSelectTab: (AccountAuthTab) -> Unit,
    onClearError: () -> Unit,
    onSubmitRegister: (String, String) -> Unit,
    onSubmitLogin: (String, String) -> Unit,
    secondaryLabel: String,
    onSecondaryClick: () -> Unit,
    guestShortcutLabel: String? = null,
    onGuestShortcutClick: (() -> Unit)? = null
) {
    var pseudoDraft by remember { mutableStateOf("") }
    var passwordDraft by remember { mutableStateOf("") }
    var confirmDraft by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val cleanedPseudo = LeaderboardValidator.sanitizePseudo(pseudoDraft)
    val pseudoValid = LeaderboardValidator.isValidPseudo(cleanedPseudo)
    val passwordValid = LeaderboardValidator.isValidPassword(passwordDraft)
    val passwordsMatch = tab == AccountAuthTab.LOGIN || passwordDraft == confirmDraft
    val canSubmit = !isBusy && pseudoValid && passwordValid && passwordsMatch
    val borderColor = if (theme.isLight) Color(0x3D0F172A) else theme.cardBorder

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AuthTabChip(
                label = "Créer un compte",
                selected = tab == AccountAuthTab.REGISTER,
                enabled = !isBusy,
                theme = theme,
                onClick = { onSelectTab(AccountAuthTab.REGISTER) },
                modifier = Modifier.weight(1f)
            )
            AuthTabChip(
                label = "Se connecter",
                selected = tab == AccountAuthTab.LOGIN,
                enabled = !isBusy,
                theme = theme,
                onClick = { onSelectTab(AccountAuthTab.LOGIN) },
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = if (tab == AccountAuthTab.REGISTER) {
                "Votre pseudo est unique et public. Votre mot de passe permet de récupérer vos scores et votre sauvegarde Cloud."
            } else {
                "Reconnectez-vous avec votre pseudo et votre mot de passe pour retrouver vos scores et restaurer votre sauvegarde."
            },
            style = MaterialTheme.typography.bodySmall,
            color = theme.textSecondary
        )

        OutlinedTextField(
            value = pseudoDraft,
            onValueChange = { raw ->
                if (raw.length <= LeaderboardValidator.MAX_PSEUDO_LENGTH + 4) {
                    pseudoDraft = raw
                    if (errorMessage != null) onClearError()
                }
            },
            singleLine = true,
            enabled = !isBusy,
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
            label = { Text("Pseudo") },
            supportingText = {
                Text(
                    text = "${cleanedPseudo.length}/${LeaderboardValidator.MAX_PSEUDO_LENGTH} • ${LeaderboardValidator.MIN_PSEUDO_LENGTH} caractères min.",
                    color = theme.textSecondary
                )
            },
            isError = errorMessage != null,
            colors = authTextFieldColors(theme, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_pseudo_input")
        )

        OutlinedTextField(
            value = passwordDraft,
            onValueChange = { raw ->
                if (raw.length <= LeaderboardValidator.MAX_PASSWORD_LENGTH) {
                    passwordDraft = raw
                    if (errorMessage != null) onClearError()
                }
            },
            singleLine = true,
            enabled = !isBusy,
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (passwordVisible) "Masquer" else "Afficher",
                        tint = theme.textSecondary
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            label = { Text("Mot de passe") },
            supportingText = {
                Text(
                    text = "Minimum ${LeaderboardValidator.MIN_PASSWORD_LENGTH} caractères (haché avant envoi)",
                    color = theme.textSecondary
                )
            },
            isError = errorMessage != null,
            colors = authTextFieldColors(theme, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_password_input")
        )

        if (tab == AccountAuthTab.REGISTER) {
            val showMismatch = confirmDraft.isNotEmpty() && passwordDraft != confirmDraft
            OutlinedTextField(
                value = confirmDraft,
                onValueChange = { raw ->
                    if (raw.length <= LeaderboardValidator.MAX_PASSWORD_LENGTH) {
                        confirmDraft = raw
                        if (errorMessage != null) onClearError()
                    }
                },
                singleLine = true,
                enabled = !isBusy,
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                label = { Text("Confirmer le mot de passe") },
                supportingText = if (showMismatch) {
                    { Text("Les mots de passe ne correspondent pas.", color = DangerRed) }
                } else null,
                isError = showMismatch || errorMessage != null,
                colors = authTextFieldColors(theme, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_password_confirm_input")
            )
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = DangerRed,
                fontWeight = FontWeight.SemiBold
            )
            if (tab == AccountAuthTab.LOGIN && showSupportContact) {
                val context = LocalContext.current
                val whatsappGreen = if (theme.isLight) Color(0xFF15803D) else Color(0xFF22C55E)
                val emailAccent = if (theme.isLight) Color(0xFF0284C7) else theme.accentPrimary
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_support_contact_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = theme.surfaceCard,
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Mot de passe oublié ou compte introuvable ? Contactez-moi :",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://wa.me/message/G5VZMORW65IQI1")
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("auth_support_whatsapp_btn"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                border = BorderStroke(1.1.dp, whatsappGreen.copy(alpha = 0.65f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = whatsappGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "WhatsApp",
                                    fontSize = 12.sp,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val subjectText = if (cleanedPseudo.isNotBlank()) {
                                        "EkHo Gaming - Aide connexion ($cleanedPseudo)"
                                    } else {
                                        "EkHo Gaming - Aide connexion"
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_SENDTO,
                                                Uri.parse("mailto:contact@ekho.re?subject=${Uri.encode(subjectText)}")
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("auth_support_email_btn"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                border = BorderStroke(1.1.dp, emailAccent.copy(alpha = 0.65f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    tint = emailAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "E-mail",
                                    fontSize = 12.sp,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isBusy) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = theme.accentPrimary)
                Text(
                    text = if (tab == AccountAuthTab.REGISTER) {
                        "Création du compte & sauvegarde..."
                    } else {
                        "Connexion & restauration..."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSecondaryClick,
                enabled = !isBusy,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, borderColor),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text(secondaryLabel, color = theme.textSecondary, fontSize = 13.sp, maxLines = 1)
            }
            Button(
                onClick = {
                    if (tab == AccountAuthTab.REGISTER) {
                        onSubmitRegister(pseudoDraft, passwordDraft)
                    } else {
                        onSubmitLogin(pseudoDraft, passwordDraft)
                    }
                },
                enabled = canSubmit,
                modifier = Modifier
                    .weight(1.4f)
                    .height(44.dp)
                    .testTag("auth_submit_btn"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accentPrimary,
                    contentColor = theme.onAccentPrimary
                )
            ) {
                Text(
                    text = if (tab == AccountAuthTab.REGISTER) "Créer" else "Connexion",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
        }

        if (!guestShortcutLabel.isNullOrBlank() && onGuestShortcutClick != null) {
            TextButton(
                onClick = onGuestShortcutClick,
                enabled = !isBusy,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = guestShortcutLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary
                )
            }
        }
    }
}

@Composable
private fun AuthTabChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(36.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) theme.accentPrimary.copy(alpha = 0.18f) else theme.surfaceCard,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) theme.accentPrimary else theme.cardBorder
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) theme.accentPrimary else theme.textSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun authTextFieldColors(theme: GameTheme, borderColor: Color) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = theme.textPrimary,
    unfocusedTextColor = theme.textPrimary,
    focusedBorderColor = theme.accentPrimary,
    unfocusedBorderColor = borderColor,
    focusedLabelColor = theme.accentPrimary,
    unfocusedLabelColor = theme.textSecondary,
    focusedLeadingIconColor = theme.accentPrimary,
    unfocusedLeadingIconColor = theme.textSecondary
)
