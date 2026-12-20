package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LeaderboardEntry
import com.example.data.LocalizedStrings
import com.example.data.MatchRecord
import com.example.data.PaymentRegions
import com.example.data.UiState
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.RoyalCard
import com.example.ui.components.formatCoins
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.RoyalGold400
import com.example.ui.theme.SuccessEmerald
import java.util.Locale

@Composable
fun RanksScreen(
    strings: LocalizedStrings,
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    matchesState: UiState<List<MatchRecord>>,
    country: String = PaymentRegions.COUNTRY_NEPAL
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = strings.leaderboard.uppercase(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = RoyalGold400
                )
                Text(
                    text = "Global standings & your completed match ledger",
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
                    text = { Text(strings.leaderboard) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.matchHistory) }
                )
            }

            if (selectedTab == 0) {
                when (leaderboardState) {
                    is UiState.Loading -> LoadingBox()
                    is UiState.Error -> EmptyNotice(Icons.Rounded.EmojiEvents, leaderboardState.message)
                    is UiState.Success -> {
                        val entries = leaderboardState.data
                        if (entries.isEmpty()) {
                            EmptyNotice(Icons.Rounded.EmojiEvents, "No ranked matches yet. Play a game to claim #1!")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (entries.size >= 1) {
                                    item { PodiumRow(entries.take(3)) }
                                }
                                itemsIndexed(entries, key = { _, e -> e.userId }) { index, entry ->
                                    val isMe = entry.userId == currentUserId
                                    RoyalCard(
                                        borderColor = if (isMe) RoyalGold400 else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RankBadge(index + 1)
                                            Spacer(Modifier.width(12.dp))
                                            RoyalAvatar(avatarId = entry.avatarId.toInt(), size = 40.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isMe) "${entry.username} (You)" else entry.username,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isMe) RoyalGold400 else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${entry.wins}W / ${entry.totalMatches}M • ${String.format(Locale.US, "%.0f", entry.winRate)}% WR",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "${entry.rankingPoints} pts",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = RoyalGold400
                                                )
                                                Text(
                                                    text = PaymentRegions.formatLocalFromCoins(country, entry.coins),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                when (matchesState) {
                    is UiState.Loading -> LoadingBox()
                    is UiState.Error -> EmptyNotice(Icons.Rounded.History, matchesState.message)
                    is UiState.Success -> {
                        val records = matchesState.data
                        if (records.isEmpty()) {
                            EmptyNotice(Icons.Rounded.History, "Finish your first Royal Ludo match to record history here.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(records, key = { idx, m -> m.id.ifBlank { "m_$idx" } }) { _, match ->
                                    val won = match.result == "WIN"
                                    RoyalCard(borderColor = (if (won) SuccessEmerald else DangerCrimson).copy(alpha = 0.45f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = (if (won) SuccessEmerald else DangerCrimson).copy(alpha = 0.2f)
                                                    ) {
                                                        Text(
                                                            text = if (won) "VICTORY #1" else "RANK #${match.rank}",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = if (won) SuccessEmerald else DangerCrimson,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Text(match.mode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = "vs ${match.opponentSummary}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${match.playerCount} players • ${match.durationSec}s",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = PaymentRegions.formatSignedLocalFromCoins(country, match.coinsDelta),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = if (match.coinsDelta >= 0) RoyalGold400 else DangerCrimson
                                                )
                                                Text(
                                                    text = "${if (match.coinsDelta >= 0) "+" else ""}${match.coinsDelta} coins",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumRow(top: List<LeaderboardEntry>) {
    RoyalCard(borderColor = RoyalGold400.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            if (top.size >= 2) PodiumSlot(top[1], 2, Color(0xFFC0C7D6), 50.dp)
            PodiumSlot(top[0], 1, RoyalGold400, 64.dp)
            if (top.size >= 3) PodiumSlot(top[2], 3, Color(0xFFD98B5F), 48.dp)
        }
    }
}

@Composable
private fun PodiumSlot(entry: LeaderboardEntry, rank: Int, color: Color, avatarSize: androidx.compose.ui.unit.Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(96.dp)) {
        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Rank $rank", tint = color, modifier = Modifier.size(if (rank == 1) 26.dp else 20.dp))
        Spacer(Modifier.height(4.dp))
        RoyalAvatar(avatarId = entry.avatarId.toInt(), size = avatarSize)
        Spacer(Modifier.height(6.dp))
        Text(entry.username, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${entry.rankingPoints} pts", style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun RankBadge(rank: Int) {
    val bg = when (rank) {
        1 -> RoyalGold400
        2 -> Color(0xFFC0C7D6)
        3 -> Color(0xFFD98B5F)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = if (rank <= 3) Color(0xFF0A1226) else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier.size(30.dp).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text("$rank", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = fg)
    }
}

@Composable
private fun LoadingBox() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = RoyalGold400)
    }
}

@Composable
private fun EmptyNotice(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = RoyalGold400, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(10.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
