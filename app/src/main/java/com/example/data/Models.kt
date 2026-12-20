package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val username: String = "Player",
    val email: String = "",
    val avatarId: Long = 0L,
    val photoUrl: String = "",
    val playerCode: String = "RL000000",
    val coins: Long = 2500L,
    val totalMatches: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val winRate: Double = 0.0,
    val rankingPoints: Long = 1000L,
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: Long = 0L,
    val role: String = "player",
    val country: String = PaymentRegions.COUNTRY_NEPAL,
    val online: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "BONUS",
    val amount: Long = 0L,
    val balanceAfter: Long = 0L,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "COMPUTER",
    val playerCount: Long = 4L,
    val result: String = "WIN",
    val rank: Long = 1L,
    val coinsDelta: Long = 0L,
    val opponentSummary: String = "",
    val roomCode: String = "",
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    val userId: String = "",
    val username: String = "Player",
    val avatarId: Long = 0L,
    val playerCode: String = "RL000000",
    val wins: Long = 0L,
    val totalMatches: Long = 0L,
    val winRate: Double = 0.0,
    val rankingPoints: Long = 1000L,
    val coins: Long = 2500L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    val roomCode: String = "",
    val hostUid: String = "",
    val mode: String = "PRIVATE",
    val maxPlayers: Long = 4L,
    val entryFee: Long = 100L,
    val potCoins: Long = 100L,
    val status: String = "WAITING",
    val publicRoom: Boolean = false,
    val memberUids: List<String> = emptyList(),
    val seatUids: List<String> = listOf("", "", "", ""),
    val seatNames: List<String> = listOf("Open", "Open", "Open", "Open"),
    val seatAvatars: List<Long> = listOf(0L, 1L, 2L, 3L),
    val seatReady: List<Boolean> = listOf(false, false, false, false),
    val seatBots: List<Boolean> = listOf(false, false, false, false),
    val seatActive: List<Boolean> = listOf(false, false, false, false),
    val turnIndex: Long = 0L,
    val diceValue: Long = 0L,
    val diceRolled: Boolean = false,
    val consecutiveSixes: Long = 0L,
    val turnSeq: Long = 0L,
    val positions: List<Long> = List(16) { -1L },
    val winnerSeat: Long = -1L,
    val lastAction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val kind: String = "CHAT",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val category: String = "SUGGESTION",
    val message: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val playerCode: String = "",
    val kind: String = "DEPOSIT", // DEPOSIT | WITHDRAW
    val country: String = "NP",   // NP | IN
    val currency: String = "NPR", // NPR | INR
    val method: String = "ESEWA",
    val amountLocal: Long = 0L,
    val amountCoins: Long = 0L,
    val accountDetail: String = "",
    val referenceId: String = "",
    val note: String = "",
    val status: String = "PENDING", // PENDING | APPROVED | REJECTED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PaymentMethodInfo(
    val code: String,
    val label: String,
    val accountHint: String,
    val receiverPlaceholder: String,
    val receiverName: String = "",
    val receiverId: String = ""
)

object PaymentRegions {
    const val COUNTRY_NEPAL = "NP"
    const val COUNTRY_INDIA = "IN"

    val nepalMethods = listOf(
        PaymentMethodInfo(
            code = "ESEWA",
            label = "eSewa",
            accountHint = "eSewa Mobile / ID (e.g. 98xxxxxxxx)",
            receiverPlaceholder = "Scan eSewa QR or send to 9748253225 (Harish Bist)",
            receiverName = "Harish Bist",
            receiverId = "9748253225"
        ),
        PaymentMethodInfo(
            code = "KHALTI",
            label = "Khalti",
            accountHint = "Khalti Mobile Number",
            receiverPlaceholder = "Scan Khalti QR or send to 9748253225 (Harish Bist)",
            receiverName = "Harish Bist",
            receiverId = "9748253225"
        ),
        PaymentMethodInfo("IMEPAY", "IME Pay", "IME Pay Wallet Number", "Set official IME Pay ID in Admin"),
        PaymentMethodInfo("BANK", "Bank Transfer", "Bank Name & Account No.", "Set official Nepal Bank A/C in Admin")
    )

    val indiaMethods = listOf(
        PaymentMethodInfo("UPI", "UPI", "UPI ID (e.g. name@upi)", "Set official UPI ID in Admin"),
        PaymentMethodInfo("PHONEPE", "PhonePe", "PhonePe Mobile / UPI ID", "Set official PhonePe UPI in Admin"),
        PaymentMethodInfo("GPAY", "Google Pay", "GPay Mobile / UPI ID", "Set official GPay UPI in Admin"),
        PaymentMethodInfo("PAYTM", "Paytm", "Paytm Number / UPI ID", "Set official Paytm UPI in Admin"),
        PaymentMethodInfo("BANK", "Bank / IMPS", "Bank Name, A/C No. & IFSC", "Set official India Bank A/C in Admin")
    )

    fun normalizeCountry(country: String?): String =
        if (country == COUNTRY_INDIA) COUNTRY_INDIA else COUNTRY_NEPAL

    fun flagFor(country: String): String =
        if (normalizeCountry(country) == COUNTRY_INDIA) "🇮🇳" else "🇳🇵"

    fun countryLabel(country: String): String =
        if (normalizeCountry(country) == COUNTRY_INDIA) "India (INR)" else "Nepal (NPR)"

    fun methodsFor(country: String): List<PaymentMethodInfo> =
        if (normalizeCountry(country) == COUNTRY_INDIA) indiaMethods else nepalMethods

    fun currencyFor(country: String): String =
        if (normalizeCountry(country) == COUNTRY_INDIA) "INR" else "NPR"

    fun symbolFor(country: String): String =
        if (normalizeCountry(country) == COUNTRY_INDIA) "₹" else "Rs."

    /**
     * Conversion parity:
     *  - Nepal: 1 NPR = 1 Coin
     *  - India: 1 INR = 1.6 Coins (aligned with ~1.6 NPR = 1 INR)
     */
    fun localToCoins(country: String, amountLocal: Long): Long =
        if (normalizeCountry(country) == COUNTRY_INDIA) ((amountLocal * 16L) / 10L) else amountLocal

    fun coinsToLocal(country: String, coins: Long): Long =
        if (normalizeCountry(country) == COUNTRY_INDIA) ((coins * 10L) / 16L) else coins

    fun minPaidLocal(country: String): Long =
        if (normalizeCountry(country) == COUNTRY_INDIA) 13L else MatchEconomy.MIN_PAID_ENTRY_FEE

    fun maxPaidLocal(country: String): Long =
        if (normalizeCountry(country) == COUNTRY_INDIA) 31_250L else MatchEconomy.MAX_PAID_ENTRY_FEE

    fun paidFeeOptionsFor(country: String): List<Long> =
        MatchEconomy.ENTRY_FEE_OPTIONS

    /**
     * Exact human-readable currency amount converted from canonical ledger Coins (1 Coin = 1 NPR).
     *  - NP: "Rs. 160"
     *  - IN: "₹100" when exact whole rupee, "₹12.50" when fractional
     */
    fun formatLocalFromCoins(country: String, coins: Long): String {
        val norm = normalizeCountry(country)
        val absCoins = kotlin.math.abs(coins)
        val prefix = if (coins < 0L) "-" else ""
        if (norm == COUNTRY_NEPAL) {
            val formatted = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(absCoins)
            return "${prefix}Rs. $formatted"
        }
        val num = absCoins * 10L
        return if (num % 16L == 0L) {
            val whole = num / 16L
            val formatted = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(whole)
            "${prefix}₹$formatted"
        } else {
            val exact = num.toDouble() / 16.0
            "${prefix}₹${String.format(java.util.Locale.US, "%,.2f", exact)}"
        }
    }

    fun formatSignedLocalFromCoins(country: String, coins: Long): String {
        return when {
            coins > 0L -> "+${formatLocalFromCoins(country, coins)}"
            else -> formatLocalFromCoins(country, coins)
        }
    }

    fun formatLocalAmount(country: String, amountLocal: Long): String {
        val norm = normalizeCountry(country)
        val formatted = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(kotlin.math.abs(amountLocal))
        val prefix = if (amountLocal < 0L) "-" else ""
        return if (norm == COUNTRY_INDIA) "${prefix}₹$formatted" else "${prefix}Rs. $formatted"
    }

    fun rateLabel(country: String): String =
        if (normalizeCountry(country) == COUNTRY_INDIA) "₹1 INR = 1.6 Coins" else "Rs. 1 NPR = 1 Coin"

    fun minDeposit(country: String): Long = if (normalizeCountry(country) == COUNTRY_INDIA) 100L else 100L
    fun minWithdraw(country: String): Long = if (normalizeCountry(country) == COUNTRY_INDIA) 150L else 200L

    fun methodLabel(code: String): String =
        (nepalMethods + indiaMethods).firstOrNull { it.code == code }?.label ?: code
}

@Keep
@IgnoreExtraProperties
data class AdminCommission(
    @DocumentId val id: String = "",
    val matchRef: String = "",
    val mode: String = "PRIVATE",
    val winnerUid: String = "",
    val winnerName: String = "",
    val playerCount: Long = 2L,
    val entryFee: Long = 100L,
    val potCoins: Long = 200L,
    val commissionRate: Long = MatchEconomy.ADMIN_COMMISSION_PERCENT,
    val commissionCoins: Long = 30L,
    val winnerPrize: Long = 170L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Shared economy formulas for paid matches:
 *  - vs Computer mode supports FREE (0 coin) play anytime.
 *  - Paid matches start from 20 coins up to 50,000 coins (quick chips + custom input).
 *  - Players cannot create or join a paid match without sufficient coin balance.
 *  - 15% admin commission is automatically deducted from the total paid pot.
 *  - Winner receives the remaining 85% of the pot; losers forfeit their entry fee.
 */
object MatchEconomy {
    const val ADMIN_COMMISSION_PERCENT = 15L
    const val MIN_PAID_ENTRY_FEE = 20L
    const val MAX_PAID_ENTRY_FEE = 50_000L
    val ENTRY_FEE_OPTIONS = listOf(20L, 30L, 50L, 80L, 100L, 200L, 300L, 500L)

    fun commissionFor(potCoins: Long): Long =
        if (potCoins > 0L) (potCoins * ADMIN_COMMISSION_PERCENT) / 100L else 0L

    fun winnerPrizeFor(potCoins: Long): Long =
        if (potCoins > 0L) (potCoins - commissionFor(potCoins)).coerceAtLeast(0L) else 0L
}

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val unread: Boolean = true,
    val timestampLabel: String = "Just now"
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

