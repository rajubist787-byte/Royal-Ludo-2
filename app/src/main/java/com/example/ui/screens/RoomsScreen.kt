package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameRoom
import com.example.data.LocalizedStrings
import com.example.data.MatchEconomy
import com.example.data.PaymentRegions
import com.example.data.UiState
import com.example.game.PlayerColor
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatCoins
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.RoyalGold200
import com.example.ui.theme.RoyalGold300
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.RoyalNavy950
import com.example.ui.theme.SuccessEmerald

private fun copyRoomCodeToClipboard(context: Context, code: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Royal Ludo Room Code", code))
}

private fun readRoomCodeFromClipboard(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val raw = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
    return raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomsScreen(
    strings: LocalizedStrings,
    currentCoins: Long,
    publicRoomsState: UiState<List<GameRoom>>,
    myRoomsState: UiState<List<GameRoom>>,
    isBusy: Boolean,
    onCreateRoom: (mode: String, maxPlayers: Int, entryFee: Long, publicRoom: Boolean) -> Unit,
    onJoinCode: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onQuickMatchmaking: (Long) -> Unit,
    onOpenWallet: () -> Unit,
    country: String = PaymentRegions.COUNTRY_NEPAL,
    onCountryChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val normCountry = PaymentRegions.normalizeCountry(country)
    val sym = PaymentRegions.symbolFor(normCountry)
    val currency = PaymentRegions.currencyFor(normCountry)
    val minLocal = PaymentRegions.minPaidLocal(normCountry)
    val maxLocal = PaymentRegions.maxPaidLocal(normCountry)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Create, 1 = Join, 2 = Open Tables
    var joinCode by remember { mutableStateOf("") }
    var maxPlayers by remember { mutableIntStateOf(2) }
    var entryFeeLocal by remember { mutableLongStateOf(20L) }
    var customFeeText by remember { mutableStateOf("20") }
    var publicRoom by remember { mutableStateOf(false) }

    val publicRooms = (publicRoomsState as? UiState.Success)?.data.orEmpty()
    val myRooms = (myRoomsState as? UiState.Success)?.data.orEmpty()
    val entryFeeCoins = PaymentRegions.localToCoins(normCountry, entryFeeLocal)
    val isValidFee = entryFeeCoins in MatchEconomy.MIN_PAID_ENTRY_FEE..MatchEconomy.MAX_PAID_ENTRY_FEE
    val canAffordSelected = isValidFee && currentCoins >= entryFeeCoins
    val projectedPot = if (isValidFee) entryFeeCoins * maxPlayers else 0L
    val projectedAdminFee = MatchEconomy.commissionFor(projectedPot)
    val projectedPrize = MatchEconomy.winnerPrizeFor(projectedPot)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "FRIENDS ROOM",
                    style = MaterialTheme.typography.headlineLarge,
                    color = RoyalGold400
                )
                Text(
                    text = "Create a room code to invite friends, or join with their 6-character code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = RoyalGold400
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Create Code") },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("rooms_tab_create")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Join Code") },
                    icon = { Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("rooms_tab_join")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Public (${publicRooms.size})") },
                    icon = { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("rooms_tab_public")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        // CREATE ROOM CODE
                        item {
                            RoyalCard(borderColor = RoyalGold400.copy(alpha = 0.55f)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    SectionHeader(
                                        title = strings.createRoom,
                                        subtitle = "A unique 6-character room code will be generated"
                                    )

                                    Text("Players", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(2, 3, 4).forEach { count ->
                                            FilterChip(
                                                selected = maxPlayers == count,
                                                onClick = { maxPlayers = count },
                                                label = { Text("${count}P") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = RoyalGold400,
                                                    selectedLabelColor = RoyalNavy950
                                                ),
                                                modifier = Modifier.testTag("create_players_$count")
                                            )
                                        }
                                    }

                                    Text("Visibility", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = !publicRoom,
                                            onClick = { publicRoom = false },
                                            label = { Text("Private (Code Only)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RoyalGold400,
                                                selectedLabelColor = RoyalNavy950
                                            )
                                        )
                                        FilterChip(
                                            selected = publicRoom,
                                            onClick = { publicRoom = true },
                                            label = { Text("Public (Anyone)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RoyalGold400,
                                                selectedLabelColor = RoyalNavy950
                                            )
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        FilterChip(
                                            selected = normCountry == PaymentRegions.COUNTRY_NEPAL,
                                            onClick = { onCountryChange(PaymentRegions.COUNTRY_NEPAL) },
                                            label = { Text("🇳🇵 Nepal (NPR)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RoyalGold400,
                                                selectedLabelColor = RoyalNavy950
                                            ),
                                            modifier = Modifier.weight(1f).testTag("rooms_country_nepal")
                                        )
                                        FilterChip(
                                            selected = normCountry == PaymentRegions.COUNTRY_INDIA,
                                            onClick = { onCountryChange(PaymentRegions.COUNTRY_INDIA) },
                                            label = { Text("🇮🇳 India (INR)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RoyalGold400,
                                                selectedLabelColor = RoyalNavy950
                                            ),
                                            modifier = Modifier.weight(1f).testTag("rooms_country_india")
                                        )
                                    }

                                    Text(
                                        text = "Entry Fee ($sym$minLocal–$sym${formatCoins(maxLocal)} $currency • Bal: ${PaymentRegions.formatLocalFromCoins(normCountry, currentCoins)})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        PaymentRegions.paidFeeOptionsFor(normCountry).forEach { feeLocal ->
                                            val feeCoins = PaymentRegions.localToCoins(normCountry, feeLocal)
                                            FilterChip(
                                                selected = entryFeeLocal == feeLocal,
                                                onClick = {
                                                    entryFeeLocal = feeLocal
                                                    customFeeText = feeLocal.toString()
                                                },
                                                enabled = feeCoins <= currentCoins,
                                                label = { Text("$sym$feeLocal") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = RoyalGold400,
                                                    selectedLabelColor = RoyalNavy950
                                                ),
                                                modifier = Modifier.testTag("rooms_fee_chip_$feeLocal")
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = customFeeText,
                                        onValueChange = { raw ->
                                            val digits = raw.filter { it.isDigit() }.take(6)
                                            customFeeText = digits
                                            entryFeeLocal = digits.toLongOrNull() ?: 0L
                                        },
                                        label = { Text("Custom amount ($currency, min $sym$minLocal)") },
                                        placeholder = { Text("e.g. 20, 100, 500") },
                                        prefix = { Text("$sym ") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        isError = !isValidFee,
                                        supportingText = {
                                            if (!isValidFee) {
                                                Text("Enter between $sym$minLocal and $sym${formatCoins(maxLocal)}", color = DangerCrimson)
                                            } else if (normCountry == PaymentRegions.COUNTRY_INDIA) {
                                                Text("Deducts $entryFeeCoins Coins (₹1 INR = 1.6 Coins)", color = RoyalGold200)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("rooms_custom_fee_input")
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = RoyalNavy950.copy(alpha = 0.75f),
                                        border = BorderStroke(1.dp, RoyalGold400.copy(alpha = 0.4f))
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            if (isValidFee) {
                                                Text(
                                                    "Deducted per player: ${PaymentRegions.formatLocalFromCoins(normCountry, entryFeeCoins)} ($entryFeeCoins Coins)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color.White
                                                )
                                                Text(
                                                    "Total Pot ($maxPlayers×): ${PaymentRegions.formatLocalFromCoins(normCountry, projectedPot)} ($projectedPot Coins)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RoyalGold200
                                                )
                                                Text(
                                                    "Admin Commission (15%): -${PaymentRegions.formatLocalFromCoins(normCountry, projectedAdminFee)} (-$projectedAdminFee Coins)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DangerCrimson
                                                )
                                                Text(
                                                    "Winner Receives (85%): +${PaymentRegions.formatLocalFromCoins(normCountry, projectedPrize)} (+$projectedPrize Coins)",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = SuccessEmerald
                                                )
                                            } else {
                                                Text("Minimum room entry fee is $sym$minLocal $currency (20 Coins).", style = MaterialTheme.typography.labelSmall, color = DangerCrimson)
                                            }
                                        }
                                    }

                                    if (!isValidFee) {
                                        RoyalGoldButton(
                                            text = "Enter $sym$minLocal–$sym${formatCoins(maxLocal)}",
                                            enabled = false,
                                            onClick = {},
                                            modifier = Modifier.fillMaxWidth().testTag("create_room_button")
                                        )
                                    } else if (!canAffordSelected) {
                                        Text(
                                            text = "Insufficient balance! Need ${PaymentRegions.formatLocalFromCoins(normCountry, entryFeeCoins)} ($entryFeeCoins Coins).",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = DangerCrimson
                                        )
                                        RoyalGoldButton(
                                            text = "Deposit $currency in Wallet",
                                            onClick = onOpenWallet,
                                            modifier = Modifier.fillMaxWidth().testTag("rooms_deposit_button")
                                        )
                                    } else {
                                        RoyalGoldButton(
                                            text = if (isBusy) "Creating Room..." else if (publicRoom) "Create Public Room ($sym$entryFeeLocal)" else "Create Room ($sym$entryFeeLocal)",
                                            icon = Icons.Rounded.Add,
                                            shimmer = !isBusy,
                                            enabled = !isBusy,
                                            onClick = {
                                                onCreateRoom(if (publicRoom) "ONLINE" else "PRIVATE", maxPlayers, entryFeeCoins, publicRoom)
                                            },
                                            modifier = Modifier.fillMaxWidth().testTag("create_room_button")
                                        )
                                    }
                                }
                            }
                        }

                        if (myRooms.isNotEmpty()) {
                            item { SectionHeader(title = "Your Created & Joined Rooms", subtitle = "Tap to re-open waiting room or live match") }
                            items(myRooms, key = { "my0_${it.roomCode}" }) { room ->
                                RoomListRow(
                                    room = room,
                                    country = normCountry,
                                    actionLabel = when (room.status) {
                                        "PLAYING" -> "Resume"
                                        "FINISHED" -> "View"
                                        else -> "Open"
                                    },
                                    onClick = { onOpenRoom(room.roomCode) }
                                )
                            }
                        }
                    }

                    1 -> {
                        // JOIN BY ROOM CODE
                        item {
                            RoyalCard(borderColor = RoyalGold400.copy(alpha = 0.55f)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    SectionHeader(
                                        title = strings.joinRoom,
                                        subtitle = "Enter or paste a friend's 6-character code"
                                    )

                                    OutlinedTextField(
                                        value = joinCode,
                                        onValueChange = { joinCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
                                        placeholder = { Text("e.g. RL8K2P") },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                                            letterSpacing = 6.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center
                                        ),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    val pasted = readRoomCodeFromClipboard(context)
                                                    if (pasted.isNotEmpty()) joinCode = pasted
                                                },
                                                modifier = Modifier.testTag("paste_room_code_button")
                                            ) {
                                                Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste room code", tint = RoyalGold400)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("join_code_input")
                                    )

                                    Text(
                                        text = "${joinCode.length}/6 characters",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (joinCode.length == 6) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    RoyalGoldButton(
                                        text = if (isBusy) "Joining..." else "JOIN ROOM",
                                        icon = Icons.Rounded.PlayArrow,
                                        shimmer = joinCode.length == 6 && !isBusy,
                                        enabled = joinCode.length == 6 && !isBusy,
                                        onClick = { onJoinCode(joinCode) },
                                        modifier = Modifier.fillMaxWidth().testTag("join_room_button")
                                    )
                                }
                            }
                        }

                        if (myRooms.isNotEmpty()) {
                            item { SectionHeader(title = "Your Recent Rooms", subtitle = "Tap to jump back in") }
                            items(myRooms, key = { "my1_${it.roomCode}" }) { room ->
                                RoomListRow(
                                    room = room,
                                    country = normCountry,
                                    actionLabel = if (room.status == "PLAYING") "Resume" else "Open",
                                    onClick = { onOpenRoom(room.roomCode) }
                                )
                            }
                        }
                    }

                    2 -> {
                        // PUBLIC LOBBIES & RANDOM MATCHMAKING
                        item {
                            RoyalGoldButton(
                                text = "RANDOM MATCH (${PaymentRegions.formatLocalFromCoins(normCountry, MatchEconomy.MIN_PAID_ENTRY_FEE)})",
                                icon = Icons.Rounded.Public,
                                shimmer = !isBusy,
                                enabled = !isBusy,
                                onClick = { onQuickMatchmaking(MatchEconomy.MIN_PAID_ENTRY_FEE) },
                                modifier = Modifier.fillMaxWidth().testTag("quick_matchmaking_button")
                            )
                        }

                        if (publicRooms.isEmpty()) {
                            item {
                                RoyalCard {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = RoyalGold400, modifier = Modifier.size(36.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text("No open public rooms right now.", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Create a room code or tap Random Matchmaking above!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            items(publicRooms, key = { "pub_${it.roomCode}" }) { room ->
                                val canJoin = currentCoins >= room.entryFee
                                val entryTxt = PaymentRegions.formatLocalFromCoins(normCountry, room.entryFee)
                                RoomListRow(
                                    room = room,
                                    country = normCountry,
                                    actionLabel = if (canJoin) "Join ($entryTxt)" else "Low Bal",
                                    enabled = canJoin,
                                    onClick = { if (canJoin) onJoinCode(room.roomCode) else onOpenWallet() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomListRow(
    room: GameRoom,
    country: String = PaymentRegions.COUNTRY_NEPAL,
    actionLabel: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val expectedPot = room.entryFee * room.maxPlayers
    val prize = MatchEconomy.winnerPrizeFor(expectedPot)
    val localEntry = PaymentRegions.formatLocalFromCoins(country, room.entryFee)
    val localPrize = PaymentRegions.formatLocalFromCoins(country, prize)
    RoyalCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.5.sp),
                        color = RoyalGold400
                    )
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(
                            text = room.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (room.status == "PLAYING") SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${room.memberUids.size}/${room.maxPlayers}P • Entry $localEntry • Win $localPrize",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onClick,
                border = BorderStroke(1.dp, if (enabled) RoyalGold400 else DangerCrimson)
            ) {
                Text(actionLabel, color = if (enabled) RoyalGold400 else DangerCrimson)
            }
        }
    }
}

@Composable
fun WaitingRoomScreen(
    room: GameRoom,
    currentUserId: String,
    country: String = PaymentRegions.COUNTRY_NEPAL,
    onToggleReady: () -> Unit,
    onAddBot: () -> Unit,
    onStartMatch: () -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val isHost = room.hostUid == currentUserId
    val humanCount = room.memberUids.size
    val activeIndices = (0..3).filter { room.seatActive.getOrElse(it) { false } }
    val activeCount = activeIndices.size
    val allReady = activeIndices.isNotEmpty() && activeIndices.all { room.seatReady.getOrElse(it) { false } }
    val canStart = humanCount >= 2 && allReady
    val mySeat = room.seatUids.indexOf(currentUserId)
    val amIReady = if (mySeat >= 0) room.seatReady.getOrElse(mySeat) { false } else false
    var codeCopied by remember { mutableStateOf(false) }
    BackHandler { onExit() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onExit) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave room")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("WAITING ROOM", style = MaterialTheme.typography.titleLarge, color = RoyalGold400)
                    Text(
                        text = if (room.publicRoom) "Public Table" else "Private Room (Code Only)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Join my Royal Ludo match! Room code: ${room.roomCode}")
                    }
                    context.startActivity(Intent.createChooser(share, "Invite Friends"))
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Invite friends", tint = RoyalGold400)
                }
            }

            // Live Player Gate Banner (clearly explains why match cannot start until both players arrive & confirm)
            val bannerColor = when {
                canStart -> SuccessEmerald
                humanCount >= 2 -> RoyalGold400
                else -> Color(0xFFF59E0B)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bannerColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().testTag("waiting_status_banner")
            ) {
                Text(
                    text = when {
                        humanCount < 2 -> "Waiting for opponent to join ($humanCount/2 joined)... Match will NOT start until both players are in the game."
                        !allReady -> "$humanCount players joined! Waiting for everyone to tap Ready..."
                        else -> "All $humanCount players are in & Ready! Start the match now."
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = bannerColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            // Highlighted Room Code Card with Copy + Share buttons
            RoyalCard(borderColor = RoyalGold400.copy(alpha = 0.7f)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("SHARE THIS ROOM CODE", style = MaterialTheme.typography.labelSmall, color = RoyalGold200)
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 7.sp, fontWeight = FontWeight.ExtraBold),
                        color = RoyalGold400
                    )
                    val waitAdminCut = MatchEconomy.commissionFor(room.potCoins)
                    val waitPrize = MatchEconomy.winnerPrizeFor(room.potCoins)
                    val localPot = PaymentRegions.formatLocalFromCoins(country, room.potCoins)
                    val localAdmin = PaymentRegions.formatLocalFromCoins(country, waitAdminCut)
                    val localPrize = PaymentRegions.formatLocalFromCoins(country, waitPrize)
                    val localEntry = PaymentRegions.formatLocalFromCoins(country, room.entryFee)
                    Text(
                        text = "Pot: $localPot • 15% Fee: $localAdmin • Win (85%): $localPrize",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SuccessEmerald,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Entry: $localEntry (${room.entryFee} Coins)/player • $humanCount/${room.maxPlayers} joined",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                copyRoomCodeToClipboard(context, room.roomCode)
                                codeCopied = true
                            },
                            border = BorderStroke(1.dp, if (codeCopied) SuccessEmerald else RoyalGold400),
                            modifier = Modifier.testTag("copy_room_code_button")
                        ) {
                            Icon(
                                if (codeCopied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy room code",
                                tint = if (codeCopied) SuccessEmerald else RoyalGold400,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (codeCopied) "Copied!" else "Copy Code",
                                color = if (codeCopied) SuccessEmerald else RoyalGold300
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Join my Royal Ludo match! Room code: ${room.roomCode}")
                                }
                                context.startActivity(Intent.createChooser(share, "Share Room Code"))
                            },
                            border = BorderStroke(1.dp, RoyalGold400),
                            modifier = Modifier.testTag("share_room_code_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share room code", tint = RoyalGold400, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", color = RoyalGold300)
                        }
                    }
                }
            }

            // 4 Seat cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in 0..3) {
                    val pc = PlayerColor.fromSeat(i)
                    val active = room.seatActive.getOrElse(i) { false }
                    val ready = room.seatReady.getOrElse(i) { false }
                    val bot = room.seatBots.getOrElse(i) { false }
                    RoyalCard(borderColor = if (active) pc.color.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(pc.color))
                                Spacer(Modifier.width(10.dp))
                                RoyalAvatar(avatarId = room.seatAvatars.getOrElse(i) { i.toLong() }.toInt(), size = 40.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (active) room.seatNames.getOrElse(i) { "Player" } else "Empty ${pc.label} Seat",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = when {
                                            bot -> "Smart AI Bot"
                                            active && room.seatUids.getOrElse(i) { "" } == room.hostUid -> "Table Host"
                                            active -> "Human Player"
                                            else -> "Waiting for player..."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (active) {
                                if (ready) {
                                    Surface(shape = RoundedCornerShape(50), color = SuccessEmerald.copy(alpha = 0.16f)) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Ready", tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                                            Text("READY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SuccessEmerald)
                                        }
                                    }
                                } else {
                                    Surface(shape = RoundedCornerShape(50), color = Color(0xFFF59E0B).copy(alpha = 0.16f)) {
                                        Text(
                                            "NOT READY",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFF59E0B),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onToggleReady,
                    modifier = Modifier.weight(1f).testTag("toggle_ready_button"),
                    border = BorderStroke(1.5.dp, if (amIReady) SuccessEmerald else RoyalGold400),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (amIReady) SuccessEmerald else RoyalGold400)
                ) {
                    Text(if (amIReady) "Ready ✓ (Tap to Unready)" else "I'm Ready!")
                }
                if (isHost && humanCount >= 2 && activeCount < room.maxPlayers.toInt()) {
                    OutlinedButton(
                        onClick = onAddBot,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, SuccessEmerald),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SuccessEmerald)
                    ) {
                        Icon(Icons.Rounded.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fill Bot")
                    }
                }
            }

            if (isHost) {
                RoyalGoldButton(
                    text = when {
                        humanCount < 2 -> "WAITING FOR 2 PLAYERS ($humanCount/2)"
                        !allReady -> "WAITING FOR ALL READY"
                        else -> "START MATCH ($activeCount PLAYERS)"
                    },
                    icon = Icons.Rounded.PlayArrow,
                    shimmer = canStart,
                    enabled = canStart,
                    onClick = onStartMatch,
                    modifier = Modifier.fillMaxWidth().testTag("start_room_match_button")
                )
            } else {
                Text(
                    text = when {
                        !amIReady -> "Tap 'I'm Ready!' above so the host can start the match."
                        !allReady -> "Waiting for all players to tap Ready..."
                        else -> "All ready! Waiting for the host to start the match..."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoyalGold400,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
