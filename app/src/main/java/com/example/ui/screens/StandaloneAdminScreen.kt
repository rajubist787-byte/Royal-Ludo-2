package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminCommission
import com.example.data.AdminReport
import com.example.data.GameRoom
import com.example.data.PaymentRegions
import com.example.data.UserProfile
import com.example.data.WalletRequest
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.RoyalCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBadge
import com.example.ui.components.formatCoins
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalNavy950
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun StandaloneAdminScreen(
    isAdmin: Boolean,
    currentUserEmail: String,
    users: List<UserProfile>,
    rooms: List<GameRoom>,
    reports: List<AdminReport>,
    walletRequests: List<WalletRequest>,
    commissions: List<AdminCommission>,
    onStartObservers: () -> Unit,
    onAdjustCoins: (UserProfile, Long) -> Unit,
    onResolveReport: (String) -> Unit,
    onReviewWalletRequest: (WalletRequest, Boolean, String) -> Unit,
    onRefundRoom: (String) -> Unit,
    onSwitchToPlayerApp: () -> Unit
) {
    LaunchedEffect(isAdmin) {
        if (isAdmin) onStartObservers()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var reviewingRequest by remember { mutableStateOf<Pair<WalletRequest, Boolean>?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalNavy950),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Standalone Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoyalGold400,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = RoyalNavy950, modifier = Modifier.size(26.dp))
                        }
                    }
                    Column {
                        Text("ROYAL LUDO ADMIN PORTAL", style = MaterialTheme.typography.headlineMedium, color = RoyalGold400)
                        Text("Standalone Control Center • $currentUserEmail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedButton(
                    onClick = onSwitchToPlayerApp,
                    border = BorderStroke(1.dp, RoyalGold400)
                ) {
                    Text("🎮 Play Game", color = RoyalGold400)
                }
            }

            if (!isAdmin) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    RoyalCard(borderColor = RoyalGold400.copy(alpha = 0.5f)) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = RoyalGold400, modifier = Modifier.size(56.dp))
                            Text("Administrator Access Required", style = MaterialTheme.typography.headlineSmall, color = RoyalGold400)
                            Text(
                                "You are signed in as $currentUserEmail. To access this standalone admin panel, please sign in with the authorized admin email (bistharish8848@gmail.com).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = onSwitchToPlayerApp) {
                                Text("Switch to Player App / Sign In", color = RoyalGold400)
                            }
                        }
                    }
                }
                return@Column
            }

            val onlineUsers = users.count { it.online }
            val activeMatches = rooms.count { it.status == "PLAYING" }
            val totalCoins = users.sumOf { it.coins }
            val totalCommissionEarned = commissions.sumOf { it.commissionCoins }
            val pendingPayments = walletRequests.count { it.status == "PENDING" }

            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = RoyalGold400
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Overview") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Users") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Requests ($pendingPayments)") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("15% Fees") })
                Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("Reports") })
                Tab(selected = selectedTab == 5, onClick = { selectedTab = 5 }, text = { Text("Refund Room") })
            }

            Spacer(Modifier.height(10.dp))

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatBadge("Total Users", "${users.size}", RoyalGold400, Modifier.weight(1f))
                                StatBadge("Online Now", "$onlineUsers", SuccessEmerald, Modifier.weight(1f))
                                StatBadge("Active Tables", "$activeMatches", LudoBlue, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatBadge("15% Admin Fees", formatCoins(totalCommissionEarned), SuccessEmerald, Modifier.weight(1f))
                                StatBadge("Total Economy", formatCoins(totalCoins), LudoGreen, Modifier.weight(1f))
                                StatBadge("Pending Pay", "$pendingPayments", WarningAmber, Modifier.weight(1f))
                            }
                        }
                        item { SectionHeader(title = "Recent Live Match Rooms", subtitle = "Real-time multiplayer and private tables") }
                        items(rooms.take(12), key = { it.roomCode }) { room ->
                            RoyalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${room.roomCode} • ${room.mode}", style = MaterialTheme.typography.titleMedium, color = RoyalGold400)
                                        Text("${room.memberUids.size}/${room.maxPlayers} players joined • Pot: ${room.potCoins} coins", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                        Text(
                                            text = room.status,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (room.status == "PLAYING") SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { SectionHeader(title = "Manage User Profiles & Coin Balances", subtitle = "Grant bonus coins or adjust balances instantly") }
                        items(users, key = { it.userId }) { user ->
                            RoyalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RoyalAvatar(avatarId = user.avatarId.toInt(), size = 44.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.username, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${user.playerCode}  •  ${formatCoins(user.coins)} Coins  •  Wins: ${user.wins}", style = MaterialTheme.typography.bodySmall, color = RoyalGold400)
                                    }
                                    OutlinedButton(
                                        onClick = { onAdjustCoins(user, -500L) },
                                        border = BorderStroke(1.dp, DangerCrimson)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = null, tint = DangerCrimson, modifier = Modifier.size(16.dp))
                                        Text("-500", color = DangerCrimson)
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Button(
                                        onClick = { onAdjustCoins(user, 500L) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = RoyalNavy950)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("+500", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { SectionHeader(title = "Nepal & India Deposit / Withdraw Requests", subtitle = "Approve pending payments so player balances update") }
                        if (walletRequests.isEmpty()) {
                            item {
                                RoyalCard {
                                    Text("No deposit or withdrawal requests found.", modifier = Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        items(walletRequests, key = { it.id.ifBlank { "${it.userId}_${it.referenceId}_${it.amountLocal}" } }) { req ->
                            val sym = PaymentRegions.symbolFor(req.country)
                            val flag = if (req.country == PaymentRegions.COUNTRY_INDIA) "🇮🇳" else "🇳🇵"
                            val statusColor = when (req.status) {
                                "APPROVED" -> SuccessEmerald
                                "REJECTED" -> DangerCrimson
                                else -> WarningAmber
                            }
                            RoyalCard(borderColor = statusColor.copy(alpha = 0.5f)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "$flag ${req.kind} • ${PaymentRegions.methodLabel(req.method)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = RoyalGold400
                                        )
                                        Surface(shape = RoundedCornerShape(50), color = statusColor.copy(alpha = 0.16f)) {
                                            Text(
                                                text = req.status,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${req.username} (${req.playerCode})  •  $sym ${formatCoins(req.amountLocal)} (${formatCoins(req.amountCoins)} coins)",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Account Details: ${req.accountDetail}" + if (req.referenceId.isNotBlank()) "  •  Ref: ${req.referenceId}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (req.status == "PENDING") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { reviewingRequest = req to false },
                                                border = BorderStroke(1.dp, DangerCrimson),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = null, tint = DangerCrimson, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Reject", color = DangerCrimson)
                                            }
                                            Button(
                                                onClick = { reviewingRequest = req to true },
                                                colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = RoyalNavy950),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Approve & Pay", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            RoyalCard(borderColor = SuccessEmerald.copy(alpha = 0.6f)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("AUTOMATIC 15% ADMIN COMMISSION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = RoyalGold400)
                                    Text(
                                        text = "+${formatCoins(totalCommissionEarned)} Coins",
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = SuccessEmerald
                                    )
                                    Text(
                                        text = "Collected automatically from ${commissions.size} finished paid matches (winner receives 85%).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        items(commissions, key = { it.id.ifBlank { "${it.matchRef}_${it.potCoins}_${it.winnerUid}" } }) { fee ->
                            RoyalCard(borderColor = RoyalGold400.copy(alpha = 0.4f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${fee.matchRef} • ${fee.mode} (${fee.playerCount}P)",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = RoyalGold400
                                        )
                                        Text(
                                            text = "Winner: ${fee.winnerName}  •  Pot: ${fee.potCoins}  •  Paid Prize: ${fee.winnerPrize}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(shape = RoundedCornerShape(50), color = SuccessEmerald.copy(alpha = 0.16f)) {
                                        Text(
                                            text = "+${fee.commissionCoins} 🪙",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = SuccessEmerald,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { SectionHeader(title = "Player Reports & Support", subtitle = "Resolve feedback, bugs, and coin inquiries") }
                        if (reports.isEmpty()) {
                            item {
                                RoyalCard {
                                    Text("No player reports in queue.", modifier = Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        items(reports, key = { it.id.ifBlank { "${it.reporterUid}_${it.message}" } }) { report ->
                            RoyalCard(borderColor = if (report.status == "OPEN") RoyalGold400.copy(alpha = 0.55f) else SuccessEmerald.copy(alpha = 0.4f)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${report.category} • ${report.reporterName}", style = MaterialTheme.typography.titleMedium, color = RoyalGold400)
                                        if (report.status == "OPEN") {
                                            TextButton(onClick = { onResolveReport(report.id) }) {
                                                Text("Mark Resolved", color = SuccessEmerald)
                                            }
                                        } else {
                                            Surface(shape = RoundedCornerShape(50), color = SuccessEmerald.copy(alpha = 0.16f)) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(14.dp))
                                                    Text("RESOLVED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SuccessEmerald)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(report.message, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
                5 -> {
                    var refundCode by remember { mutableStateOf("") }
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            SectionHeader(title = "Refund Cancelled Game (Zero Commission)", subtitle = "Enter Game ID / Room Code to return full entry fee to players")
                        }
                        item {
                            RoyalCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = refundCode,
                                        onValueChange = { refundCode = it.trim().take(32) },
                                        label = { Text("Game ID / Room Code") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            if (refundCode.isNotBlank()) {
                                                onRefundRoom(refundCode)
                                                refundCode = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = RoyalNavy950),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Refund Full Entry Fee (No Commission)", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        item { SectionHeader(title = "Recent Rooms") }
                        items(rooms, key = { it.roomCode }) { room ->
                            RoyalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${room.roomCode} • Fee: ${room.entryFee}", style = MaterialTheme.typography.titleMedium, color = RoyalGold400)
                                        Text("Status: ${room.status} • Members: ${room.memberUids.size}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(
                                        onClick = { onRefundRoom(room.roomCode) },
                                        border = BorderStroke(1.dp, WarningAmber)
                                    ) {
                                        Text("Refund", color = WarningAmber)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reviewingRequest?.let { (req, approve) ->
        var adminNote by remember(req.id, approve) { mutableStateOf("") }
        val sym = PaymentRegions.symbolFor(req.country)
        AlertDialog(
            onDismissRequest = { reviewingRequest = null },
            title = { Text(if (approve) "Approve ${req.kind}?" else "Reject ${req.kind}?", color = if (approve) SuccessEmerald else DangerCrimson) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${req.username} • ${PaymentRegions.methodLabel(req.method)}\n$sym ${formatCoins(req.amountLocal)} (${formatCoins(req.amountCoins)} coins)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = adminNote,
                        onValueChange = { adminNote = it.take(180) },
                        label = { Text("Admin note (optional)") },
                        singleLine = false,
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    reviewingRequest = null
                    onReviewWalletRequest(req, approve, adminNote)
                }) {
                    Text(if (approve) "Confirm Approve" else "Confirm Reject", color = if (approve) SuccessEmerald else DangerCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewingRequest = null }) { Text("Cancel") }
            }
        )
    }
}
