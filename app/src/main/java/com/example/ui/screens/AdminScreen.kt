package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
fun AdminScreen(
    isAdmin: Boolean,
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
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    LaunchedEffect(isAdmin) {
        if (isAdmin) onStartObservers()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var reviewingRequest by remember { mutableStateOf<Pair<WalletRequest, Boolean>?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("ADMIN DASHBOARD", style = MaterialTheme.typography.headlineLarge, color = RoyalGold400)
                    Text("Live users, rooms, coin control & reports", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (!isAdmin) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    RoyalCard(borderColor = RoyalGold400.copy(alpha = 0.4f)) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = RoyalGold400, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("Admin Access Required", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Sign in with the verified administrator account to manage users, coin balances, and reports.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Stats") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Users") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Pay ($pendingPayments)") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("15% Fee") })
                Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("Reports") })
                Tab(selected = selectedTab == 5, onClick = { selectedTab = 5 }, text = { Text("Refund") })
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatBadge("Total Users", "${users.size}", RoyalGold400, Modifier.weight(1f))
                                StatBadge("Online", "$onlineUsers", SuccessEmerald, Modifier.weight(1f))
                                StatBadge("Active Games", "$activeMatches", LudoBlue, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatBadge("15% Fees", formatCoins(totalCommissionEarned), SuccessEmerald, Modifier.weight(1f))
                                StatBadge("Economy", formatCoins(totalCoins), LudoGreen, Modifier.weight(1f))
                                StatBadge("Open Reports", "${reports.count { it.status == "OPEN" }}", DangerCrimson, Modifier.weight(1f))
                            }
                        }
                        item {
                            RoyalCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    SectionHeader(title = "Platform Snapshot", subtitle = "Real-time counts from Firestore")
                                    AdminBarChart(
                                        bars = listOf(
                                            Triple("Users", users.size.toFloat(), RoyalGold400),
                                            Triple("Online", onlineUsers.toFloat(), SuccessEmerald),
                                            Triple("Rooms", rooms.size.toFloat(), LudoBlue),
                                            Triple("Live", activeMatches.toFloat(), LudoGreen),
                                            Triple("Reports", reports.size.toFloat(), DangerCrimson)
                                        )
                                    )
                                }
                            }
                        }
                        item { SectionHeader(title = "Recent Match Rooms") }
                        items(rooms.take(10), key = { it.roomCode }) { room ->
                            RoyalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${room.roomCode} • ${room.mode}", style = MaterialTheme.typography.titleSmall, color = RoyalGold400)
                                        Text("${room.memberUids.size}/${room.maxPlayers} players • Pot ${room.potCoins}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                        Text(room.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(users, key = { it.userId }) { user ->
                            RoyalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RoyalAvatar(avatarId = user.avatarId.toInt(), size = 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.username, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${user.playerCode} • ${formatCoins(user.coins)} coins", style = MaterialTheme.typography.bodySmall, color = RoyalGold400)
                                    }
                                    IconButton(onClick = { onAdjustCoins(user, -500L) }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Deduct 500 coins", tint = DangerCrimson)
                                    }
                                    IconButton(onClick = { onAdjustCoins(user, 500L) }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Grant 500 coins", tint = SuccessEmerald)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (walletRequests.isEmpty()) {
                            item {
                                RoyalCard {
                                    Text(
                                        "No Nepal/India deposit or withdraw requests yet.",
                                        modifier = Modifier.padding(20.dp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "$flag ${req.kind} • ${PaymentRegions.methodLabel(req.method)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = RoyalGold400
                                        )
                                        Surface(shape = RoundedCornerShape(50), color = statusColor.copy(alpha = 0.16f)) {
                                            Text(
                                                text = req.status,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${req.username} (${req.playerCode})  •  $sym ${formatCoins(req.amountLocal)} (${formatCoins(req.amountCoins)} coins)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Account: ${req.accountDetail}" + if (req.referenceId.isNotBlank()) "  •  Ref: ${req.referenceId}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (req.note.isNotBlank()) {
                                        Text("Note: ${req.note}", style = MaterialTheme.typography.labelSmall, color = RoyalGold400)
                                    }
                                    if (req.status == "PENDING") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { reviewingRequest = req to false },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = null, tint = DangerCrimson, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Reject", color = DangerCrimson)
                                            }
                                            Button(
                                                onClick = { reviewingRequest = req to true },
                                                colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = RoyalNavy950),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Approve", fontWeight = FontWeight.Bold)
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
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            RoyalCard(borderColor = SuccessEmerald.copy(alpha = 0.6f)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("AUTOMATIC 15% ADMIN COMMISSION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = RoyalGold400)
                                    Text(
                                        text = "+${formatCoins(totalCommissionEarned)} Coins",
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = SuccessEmerald
                                    )
                                    Text(
                                        text = "Collected automatically from ${commissions.size} finished paid matches (winner gets 85%).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (commissions.isEmpty()) {
                            item {
                                RoyalCard {
                                    Text("No paid match commissions recorded yet.", modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = RoyalGold400
                                        )
                                        Text(
                                            text = "Winner: ${fee.winnerName}  •  Pot: ${fee.potCoins}  •  Paid 85%: ${fee.winnerPrize}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(shape = RoundedCornerShape(50), color = SuccessEmerald.copy(alpha = 0.16f)) {
                                        Text(
                                            text = "+${fee.commissionCoins}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = SuccessEmerald,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (reports.isEmpty()) {
                            item {
                                RoyalCard {
                                    Text("No player reports in queue.", modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        items(reports, key = { it.id.ifBlank { "${it.reporterUid}_${it.message}" } }) { report ->
                            RoyalCard(borderColor = if (report.status == "OPEN") RoyalGold400.copy(alpha = 0.55f) else SuccessEmerald.copy(alpha = 0.4f)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${report.category} • ${report.reporterName}", style = MaterialTheme.typography.titleSmall, color = RoyalGold400)
                                        if (report.status == "OPEN") {
                                            TextButton(onClick = { onResolveReport(report.id) }) {
                                                Text("Resolve")
                                            }
                                        } else {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Resolved", tint = SuccessEmerald, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(report.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                5 -> {
                    var refundCode by remember { mutableStateOf("") }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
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
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${room.roomCode} • Fee: ${room.entryFee}", style = MaterialTheme.typography.titleSmall, color = RoyalGold400)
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

@Composable
private fun AdminBarChart(bars: List<Triple<String, Float, Color>>) {
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val slotW = size.width / bars.size
            val barW = slotW * 0.55f
            bars.forEachIndexed { idx, (_, value, color) ->
                val heightRatio = (value / maxVal).coerceIn(0.06f, 1f)
                val barH = size.height * heightRatio
                val x = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            bars.forEach { (label, value, _) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${value.toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
