package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.AppStrings
import com.example.data.CoinTransaction
import com.example.data.LocalizedStrings
import com.example.data.PaymentRegions
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBadge
import com.example.ui.components.WhatsAppSupportCard
import com.example.ui.components.formatCoins
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalNavy950
import com.example.ui.theme.SuccessEmerald
import java.util.Locale

@Composable
fun ProfileScreen(
    profile: UserProfile,
    strings: LocalizedStrings,
    settings: AppSettings,
    transactionsState: UiState<List<CoinTransaction>>,
    isAdmin: Boolean,
    canClaimDaily: Boolean,
    onUpdateProfile: (String, Int) -> Unit,
    onClaimDaily: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSubmitReport: (String, String) -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenWallet: () -> Unit,
    onSignOut: () -> Unit,
    country: String = PaymentRegions.COUNTRY_NEPAL,
    onCountryChange: (String) -> Unit = {}
) {
    val normCountry = PaymentRegions.normalizeCountry(country)
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Player Profile Header Card
            item {
                RoyalCard(borderColor = RoyalGold400.copy(alpha = 0.55f)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Add me on Royal Ludo! My Player ID: ${profile.playerCode}")
                                }
                                context.startActivity(Intent.createChooser(share, "Share Player ID"))
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share player ID", tint = RoyalGold400)
                            }
                            IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = RoyalGold400)
                            }
                        }
                        RoyalAvatar(avatarId = profile.avatarId.toInt(), size = 86.dp, borderWidth = 3.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(profile.username, style = MaterialTheme.typography.headlineLarge, color = RoyalGold400)
                        Text(
                            text = "Player ID: ${profile.playerCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(shape = RoundedCornerShape(50), color = RoyalGold400.copy(alpha = 0.18f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = RoyalGold400, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${PaymentRegions.formatLocalFromCoins(normCountry, profile.coins)} ${PaymentRegions.currencyFor(normCountry)} (${formatCoins(profile.coins)} Coins)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RoyalGold400
                                )
                            }
                        }
                    }
                }
            }

            // Stats Grid (2 rows of 3)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatBadge("Matches", "${profile.totalMatches}", RoyalGold400, Modifier.weight(1f))
                        StatBadge("Wins", "${profile.wins}", SuccessEmerald, Modifier.weight(1f))
                        StatBadge("Losses", "${profile.losses}", DangerCrimson, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatBadge("Win Rate", "${String.format(Locale.US, "%.0f", profile.winRate)}%", RoyalGold400, Modifier.weight(1f))
                        StatBadge("Rank Pts", "${profile.rankingPoints}", RoyalGold400, Modifier.weight(1f))
                        StatBadge("Streak", "Day ${profile.dailyStreak}", SuccessEmerald, Modifier.weight(1f))
                    }
                }
            }

            // Daily Rewards strip
            item {
                RoyalGoldButton(
                    text = if (canClaimDaily) "CLAIM DAILY ROYAL CHEST" else "DAILY REWARD CLAIMED",
                    icon = Icons.Rounded.CardGiftcard,
                    enabled = canClaimDaily,
                    shimmer = canClaimDaily,
                    onClick = onClaimDaily,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Nepal & India Deposit / Withdraw Wallet button
            item {
                OutlinedButton(
                    onClick = onOpenWallet,
                    border = BorderStroke(1.5.dp, SuccessEmerald.copy(alpha = 0.85f)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_wallet_button")
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = SuccessEmerald)
                    Spacer(Modifier.width(8.dp))
                    Text("Deposit / Withdraw (Nepal & India)", color = SuccessEmerald, fontWeight = FontWeight.Bold)
                }
            }

            // Admin Dashboard Shortcut
            if (isAdmin) {
                item {
                    OutlinedButton(
                        onClick = onOpenAdmin,
                        border = BorderStroke(1.5.dp, RoyalGold400),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_admin_button")
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = RoyalGold400)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Admin Dashboard", color = RoyalGold400, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Settings Card
            item {
                RoyalCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = strings.settings, subtitle = "Theme, audio, notifications & language")
                        SettingsToggleRow(Icons.Rounded.DarkMode, "Dark Royal Theme", settings.darkTheme, onToggleDarkTheme)
                        SettingsToggleRow(Icons.Rounded.VolumeUp, "Sound Effects", settings.soundEnabled, onToggleSound)
                        SettingsToggleRow(Icons.Rounded.MusicNote, "Background Music", settings.musicEnabled, onToggleMusic)
                        SettingsToggleRow(Icons.Rounded.Notifications, "Notifications", settings.notificationsEnabled, onToggleNotifications)

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = RoyalGold400, modifier = Modifier.size(20.dp))
                            Text("Language", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppStrings.supported.forEach { code ->
                                val label = AppStrings.forLang(code).label
                                FilterChip(
                                    selected = settings.language == code,
                                    onClick = { onSetLanguage(code) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Text("Game Currency / Region (${PaymentRegions.rateLabel(normCountry)})", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = normCountry == PaymentRegions.COUNTRY_NEPAL,
                                onClick = { onCountryChange(PaymentRegions.COUNTRY_NEPAL) },
                                label = { Text("🇳🇵 Nepal (NPR)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold400,
                                    selectedLabelColor = RoyalNavy950
                                ),
                                modifier = Modifier.weight(1f).testTag("profile_country_nepal")
                            )
                            FilterChip(
                                selected = normCountry == PaymentRegions.COUNTRY_INDIA,
                                onClick = { onCountryChange(PaymentRegions.COUNTRY_INDIA) },
                                label = { Text("🇮🇳 India (INR)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold400,
                                    selectedLabelColor = RoyalNavy950
                                ),
                                modifier = Modifier.weight(1f).testTag("profile_country_india")
                            )
                        }
                    }
                }
            }

            // Coin Transaction History
            item {
                SectionHeader(title = strings.walletHistory, subtitle = "Recent rewards, entry fees & adjustments")
            }
            if (transactions.isEmpty()) {
                item {
                    RoyalCard {
                        Text(
                            text = "No coin transactions recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(transactions.take(12), key = { it.id.ifBlank { "${it.type}_${it.balanceAfter}_${it.description}" } }) { tx ->
                    RoyalCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Balance: ${PaymentRegions.formatLocalFromCoins(normCountry, tx.balanceAfter)} (${formatCoins(tx.balanceAfter)} coins)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = PaymentRegions.formatSignedLocalFromCoins(normCountry, tx.amount),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (tx.amount >= 0) SuccessEmerald else DangerCrimson
                                )
                                Text(
                                    text = "${if (tx.amount >= 0) "+" else ""}${tx.amount} coins",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // WhatsApp Customer Support (+977 9767301333)
            item {
                WhatsAppSupportCard(contextTag = "profile")
            }

            // Support report + Sign out
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Report")
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = DangerCrimson, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out", color = DangerCrimson)
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = profile.username,
            initialAvatar = profile.avatarId.toInt(),
            onDismiss = { showEditDialog = false },
            onSave = { name, avatar ->
                showEditDialog = false
                onUpdateProfile(name, avatar)
            }
        )
    }

    if (showReportDialog) {
        SubmitReportDialog(
            onDismiss = { showReportDialog = false },
            onSubmit = { cat, msg ->
                showReportDialog = false
                onSubmitReport(cat, msg)
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = RoyalGold400, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = RoyalNavy950,
                checkedTrackColor = RoyalGold400
            )
        )
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialAvatar: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var avatar by remember { mutableIntStateOf(initialAvatar) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile", color = RoyalGold400) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    label = { Text("Username") },
                    singleLine = true
                )
                Text("Select Royal Emblem", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 0..3) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(if (avatar == i) 3.dp else 0.dp, if (avatar == i) RoyalGold400 else Color.Transparent, CircleShape)
                                .clickable { avatar = i }
                                .padding(2.dp)
                        ) { RoyalAvatar(avatarId = i, size = 44.dp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 4..7) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(if (avatar == i) 3.dp else 0.dp, if (avatar == i) RoyalGold400 else Color.Transparent, CircleShape)
                                .clickable { avatar = i }
                                .padding(2.dp)
                        ) { RoyalAvatar(avatarId = i, size = 44.dp) }
                    }
                }
            }
        },
        confirmButton = {
            RoyalGoldButton(text = "Save", onClick = { onSave(name, avatar) })
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SubmitReportDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var category by remember { mutableStateOf("SUGGESTION") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send Feedback / Report", color = RoyalGold400) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BUG", "FAIRPLAY", "SUGGESTION").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(400) },
                    label = { Text("Describe the issue or idea") },
                    minLines = 3
                )
            }
        },
        confirmButton = {
            RoyalGoldButton(text = "Submit", enabled = message.trim().length >= 3, onClick = { onSubmit(category, message) })
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
