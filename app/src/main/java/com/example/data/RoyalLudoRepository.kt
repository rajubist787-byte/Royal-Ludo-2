package com.example.data

import android.content.Context
import com.example.R
import com.example.game.LudoGameState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class RoyalLudoRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isCurrentUserAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == BOOTSTRAP_ADMIN_EMAIL
    }

    // ---------- OBSERVATION FLOWS ----------

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, userId); throw error }
        )
    }

    fun observeTransactions(userId: String): Flow<List<CoinTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeMatches(userId: String): Flow<List<MatchRecord>> = flow {
        val path = "users/$userId/matches"
        emitAll(
            db.collection("users").document(userId).collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("leaderboard")
                .orderBy("rankingPoints", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "leaderboard", uid); throw error }
        )
    }

    fun observePublicWaitingRooms(): Flow<List<GameRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rooms")
                .whereEqualTo("publicRoom", true)
                .whereEqualTo("status", "WAITING")
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "rooms", uid); throw error }
        )
    }

    fun observeMyRooms(userId: String): Flow<List<GameRoom>> = flow {
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", userId)
                .limit(15)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "rooms", userId); throw error }
        )
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> = flow {
        val uid = requireUserId()
        val path = "rooms/$roomCode"
        emitAll(
            db.collection("rooms").document(roomCode)
                .snapshots()
                .map { snap ->
                    snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid); throw error }
        )
    }

    fun observeRoomMessages(roomCode: String, userId: String): Flow<List<ChatMessage>> = flow {
        val path = "rooms/$roomCode/messages"
        emitAll(
            db.collection("rooms").document(roomCode).collection("messages")
                .whereArrayContains("memberUids", userId)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeAdminUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.coins }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "users", uid); throw error }
        )
    }

    fun observeAdminReports(): Flow<List<AdminReport>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admin_reports")
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "admin_reports", uid); throw error }
        )
    }

    fun observeAllRoomsForAdmin(): Flow<List<GameRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rooms")
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "rooms", uid); throw error }
        )
    }

    fun observeMyWalletRequests(userId: String): Flow<List<WalletRequest>> = flow {
        val path = "wallet_requests"
        emitAll(
            db.collection("wallet_requests")
                .whereEqualTo("userId", userId)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeAllWalletRequestsForAdmin(): Flow<List<WalletRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallet_requests")
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<WalletRequest> { if (it.status == "PENDING") 0 else 1 }
                            .thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "wallet_requests", uid); throw error }
        )
    }

    fun observeAdminCommissions(): Flow<List<AdminCommission>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admin_commissions")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminCommission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "admin_commissions", uid); throw error }
        )
    }

    // ---------- PROFILE & WALLET MUTATIONS ----------

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                docRef.update(mapOf("online" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
                syncLeaderboardEntry(profile)
                Result.success(profile)
            } else {
                val cleanName = (user.displayName ?: "RoyalPlayer")
                    .trim()
                    .take(24)
                    .let { if (it.length < 2) "RoyalPlayer" else it }
                val playerCode = "RL${uid.takeLast(6).uppercase()}"
                val payload = mapOf(
                    "userId" to uid,
                    "username" to cleanName,
                    "email" to (user.email ?: ""),
                    "avatarId" to (uid.hashCode().let { if (it < 0) -it else it } % 8).toLong(),
                    "photoUrl" to (user.photoUrl?.toString()?.take(590) ?: ""),
                    "playerCode" to playerCode,
                    "coins" to 2500L,
                    "totalMatches" to 0L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "winRate" to 0.0,
                    "rankingPoints" to 1000L,
                    "dailyStreak" to 0L,
                    "lastDailyClaimDay" to 0L,
                    "role" to "player",
                    "country" to PaymentRegions.COUNTRY_NEPAL,
                    "online" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                logTransactionInternal(uid, "BONUS", 2500L, 2500L, "Welcome Royal Bonus")
                val created = UserProfile(
                    userId = uid,
                    username = cleanName,
                    email = user.email ?: "",
                    avatarId = (payload["avatarId"] as Long),
                    photoUrl = payload["photoUrl"] as String,
                    playerCode = playerCode,
                    coins = 2500L,
                    rankingPoints = 1000L,
                    country = PaymentRegions.COUNTRY_NEPAL
                )
                syncLeaderboardEntry(created)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(username: String, avatarId: Int): Result<Unit> {
        val cleaned = username.trim().take(24)
        if (cleaned.length < 2) return Result.failure(IllegalArgumentException("Username must be at least 2 characters."))
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "username" to cleaned,
                    "avatarId" to avatarId.coerceIn(0, 7).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "username" to cleaned,
                    "avatarId" to avatarId.coerceIn(0, 7).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserCountry(country: String): Result<Unit> {
        val norm = PaymentRegions.normalizeCountry(country)
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "country" to norm,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(profile: UserProfile, epochDay: Long): Result<Long> {
        if (profile.lastDailyClaimDay >= epochDay) {
            return Result.failure(IllegalStateException("Today's reward has already been claimed."))
        }
        val nextStreak = if (profile.lastDailyClaimDay == epochDay - 1L) {
            (profile.dailyStreak % 7L) + 1L
        } else 1L
        val rewardTable = listOf(150L, 250L, 350L, 500L, 650L, 850L, 1200L)
        val reward = rewardTable[(nextStreak - 1L).toInt().coerceIn(0, 6)]
        val newBalance = profile.coins + reward
        var path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newBalance,
                    "dailyStreak" to nextStreak,
                    "lastDailyClaimDay" to epochDay,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logTransactionInternal(uid, "DAILY", reward, newBalance, "Daily Reward • Day $nextStreak")
            syncLeaderboardEntry(profile.copy(coins = newBalance))
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun chargeEntryFee(
        profile: UserProfile,
        fee: Long,
        label: String,
        country: String = profile.country
    ): Result<Long> {
        if (fee <= 0L) return Result.success(profile.coins)
        val normCountry = PaymentRegions.normalizeCountry(country)
        val localFee = PaymentRegions.formatLocalFromCoins(normCountry, fee)
        val txDesc = "$label ($localFee • $fee coins)".take(120)
        var path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            val txRef = userRef.collection("transactions").document()
            var finalBalance = 0L

            db.runTransaction { tx ->
                // All reads MUST execute before any writes in Firestore transactions
                val userSnap = tx.get(userRef)
                val lbSnap = tx.get(lbRef)
                val currentCoins = (userSnap.get("coins") as? Number)?.toLong() ?: 0L
                if (currentCoins < fee) {
                    val curLocal = PaymentRegions.formatLocalFromCoins(normCountry, currentCoins)
                    throw IllegalStateException("Insufficient balance ($curLocal / $currentCoins coins). Need $localFee ($fee coins).")
                }
                finalBalance = currentCoins - fee
                tx.update(userRef, mapOf("coins" to finalBalance, "updatedAt" to FieldValue.serverTimestamp()))
                if (lbSnap.exists()) {
                    tx.update(lbRef, mapOf("coins" to finalBalance, "updatedAt" to FieldValue.serverTimestamp()))
                }
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "ENTRY_FEE",
                        "amount" to -fee,
                        "balanceAfter" to finalBalance,
                        "description" to txDesc,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(finalBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically and idempotently deducts a live multiplayer room's entry fee for the current user
     * (both host AND guests) using a deterministic transaction document ID: entry_<roomCode>.
     */
    suspend fun ensureRoomEntryCharged(
        roomCode: String,
        fee: Long,
        label: String,
        country: String = PaymentRegions.COUNTRY_NEPAL
    ): Result<Long> {
        if (fee <= 0L) return Result.success(0L)
        val normCountry = PaymentRegions.normalizeCountry(country)
        val localFee = PaymentRegions.formatLocalFromCoins(normCountry, fee)
        val txDesc = "$label ($localFee • $fee coins)".take(120)
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            val entryTxRef = userRef.collection("transactions").document("entry_$roomCode")
            var finalBalance = 0L

            db.runTransaction { tx ->
                // All reads MUST execute before any writes in Firestore transactions
                val userSnap = tx.get(userRef)
                val entryTxSnap = tx.get(entryTxRef)
                val lbSnap = tx.get(lbRef)
                val currentCoins = (userSnap.get("coins") as? Number)?.toLong() ?: 0L
                if (entryTxSnap.exists()) {
                    finalBalance = currentCoins
                    return@runTransaction
                }
                if (currentCoins < fee) {
                    val curLocal = PaymentRegions.formatLocalFromCoins(normCountry, currentCoins)
                    throw IllegalStateException("Insufficient balance ($curLocal / $currentCoins coins). Need $localFee ($fee coins) for room $roomCode.")
                }
                finalBalance = currentCoins - fee
                tx.update(userRef, mapOf("coins" to finalBalance, "updatedAt" to FieldValue.serverTimestamp()))
                if (lbSnap.exists()) {
                    tx.update(lbRef, mapOf("coins" to finalBalance, "updatedAt" to FieldValue.serverTimestamp()))
                }
                tx.set(
                    entryTxRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "ENTRY_FEE",
                        "amount" to -fee,
                        "balanceAfter" to finalBalance,
                        "description" to txDesc,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(finalBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically and idempotently settles a finished match for the current player:
     *  - Ensures the player's entry fee is deducted (so losers ALWAYS pay).
     *  - Automatically deducts 15% admin commission from paid match pots.
     *  - Credits the remaining 85% prize to the winner.
     *  - Records an immutable /admin_commissions entry once per paid match.
     * Returns true if newly settled (false if this match was already settled earlier).
     */
    suspend fun recordMatchOutcome(
        profile: UserProfile,
        mode: String,
        playerCount: Int,
        won: Boolean,
        rank: Int,
        prizeCoins: Long,
        entryFee: Long,
        potCoins: Long = 0L,
        commissionCoins: Long = 0L,
        winnerUid: String = "",
        winnerName: String = "",
        opponentSummary: String,
        roomCode: String?,
        durationSec: Int,
        matchSeed: String = "",
        country: String = profile.country
    ): Result<Boolean> {
        val normCountry = PaymentRegions.normalizeCountry(country)
        var path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            val cleanRoom = roomCode?.take(16)?.takeIf { it.isNotBlank() }
            val matchDocId = if (cleanRoom != null) "match_$cleanRoom" else "m_${matchSeed.ifBlank { System.currentTimeMillis().toString() }}"
            val matchRef = userRef.collection("matches").document(matchDocId)
            val entryTxRef = if (cleanRoom != null) userRef.collection("transactions").document("entry_$cleanRoom") else null
            val winTxRef = userRef.collection("transactions").document(if (cleanRoom != null) "win_$cleanRoom" else "w_${matchSeed.ifBlank { System.currentTimeMillis().toString() }}")
            val creditAmount = if (won) prizeCoins.coerceAtLeast(0L) else 0L
            var settledNow = false

            db.runTransaction { tx ->
                // All reads MUST execute before any writes in Firestore transactions
                val matchSnap = tx.get(matchRef)
                if (matchSnap.exists()) {
                    settledNow = false
                    return@runTransaction
                }

                val userSnap = tx.get(userRef)
                val lbSnap = tx.get(lbRef)
                val entryTxSnap = entryTxRef?.let { tx.get(it) }

                val currentCoins = (userSnap.get("coins") as? Number)?.toLong() ?: profile.coins
                val curMatches = (userSnap.get("totalMatches") as? Number)?.toLong() ?: profile.totalMatches
                val curWins = (userSnap.get("wins") as? Number)?.toLong() ?: profile.wins
                val curLosses = (userSnap.get("losses") as? Number)?.toLong() ?: profile.losses
                val curPoints = (userSnap.get("rankingPoints") as? Number)?.toLong() ?: profile.rankingPoints

                // Safety net: if a live multiplayer player somehow entered FINISHED before entry fee ran, deduct it now.
                var balanceAfterEntry = currentCoins
                val shouldDeductEntryNow = cleanRoom != null && entryFee > 0L && entryTxRef != null && entryTxSnap != null && !entryTxSnap.exists()
                if (shouldDeductEntryNow) {
                    val deducted = minOf(currentCoins, entryFee)
                    val localDeducted = PaymentRegions.formatLocalFromCoins(normCountry, deducted)
                    balanceAfterEntry = (currentCoins - deducted).coerceAtLeast(0L)
                    tx.set(
                        entryTxRef!!,
                        mapOf(
                            "userId" to uid,
                            "type" to "ENTRY_FEE",
                            "amount" to -deducted,
                            "balanceAfter" to balanceAfterEntry,
                            "description" to "Room $cleanRoom Entry ($localDeducted • $deducted coins)".take(120),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val newMatches = curMatches + 1L
                val newWins = curWins + if (won) 1L else 0L
                val newLosses = curLosses + if (won) 0L else 1L
                val newWinRate = if (newMatches > 0L) (newWins.toDouble() / newMatches.toDouble()) * 100.0 else 0.0
                val newPoints = (curPoints + if (won) 45L else -10L).coerceAtLeast(100L)
                val newBalance = balanceAfterEntry + creditAmount

                tx.update(
                    userRef,
                    mapOf(
                        "coins" to newBalance,
                        "totalMatches" to newMatches,
                        "wins" to newWins,
                        "losses" to newLosses,
                        "winRate" to newWinRate,
                        "rankingPoints" to newPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (lbSnap.exists()) {
                    tx.update(
                        lbRef,
                        mapOf(
                            "coins" to newBalance,
                            "totalMatches" to newMatches,
                            "wins" to newWins,
                            "winRate" to newWinRate,
                            "rankingPoints" to newPoints,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (won && creditAmount > 0L) {
                    val localPrize = PaymentRegions.formatLocalFromCoins(normCountry, creditAmount)
                    val localFee = PaymentRegions.formatLocalFromCoins(normCountry, commissionCoins)
                    val winDesc = if (commissionCoins > 0L) {
                        "Win Prize 85% ($localPrize • +$creditAmount coins) • Fee: $localFee"
                    } else {
                        "Victory Prize ($localPrize • +$creditAmount coins)"
                    }
                    tx.set(
                        winTxRef,
                        mapOf(
                            "userId" to uid,
                            "type" to "WIN",
                            "amount" to creditAmount,
                            "balanceAfter" to newBalance,
                            "description" to winDesc.take(120),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val matchPayload = mapOf(
                    "userId" to uid,
                    "mode" to mode,
                    "playerCount" to playerCount.coerceIn(2, 4).toLong(),
                    "result" to if (won) "WIN" else "LOSS",
                    "rank" to rank.coerceIn(1, 4).toLong(),
                    "coinsDelta" to (creditAmount - entryFee),
                    "opponentSummary" to opponentSummary.take(120).ifBlank { "Opponents" },
                    "roomCode" to cleanRoom,
                    "durationSec" to durationSec.coerceIn(0, 86400).toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                tx.set(matchRef, matchPayload)
                settledNow = true
            }.await()

            // Record immutable 15% Admin Commission once per paid match
            if (entryFee >= MatchEconomy.MIN_PAID_ENTRY_FEE && potCoins >= MatchEconomy.MIN_PAID_ENTRY_FEE && commissionCoins > 0L) {
                recordAdminCommissionOnce(
                    commissionDocId = if (cleanRoom != null) "room_$cleanRoom" else "m_${uid.take(10)}_${matchSeed.ifBlank { System.currentTimeMillis().toString() }}",
                    matchRef = cleanRoom ?: mode,
                    mode = mode,
                    winnerUid = winnerUid.ifBlank { if (won) uid else "" },
                    winnerName = winnerName.ifBlank { if (won) profile.username else "Winner" },
                    playerCount = playerCount,
                    entryFee = entryFee,
                    potCoins = potCoins
                )
            }

            Result.success(settledNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun recordAdminCommissionOnce(
        commissionDocId: String,
        matchRef: String,
        mode: String,
        winnerUid: String,
        winnerName: String,
        playerCount: Int,
        entryFee: Long,
        potCoins: Long
    ) {
        val safeDocId = commissionDocId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val commissionCoins = MatchEconomy.commissionFor(potCoins)
        val winnerPrize = MatchEconomy.winnerPrizeFor(potCoins)
        if (commissionCoins <= 0L) return
        val ref = db.collection("admin_commissions").document(safeDocId)
        runCatching {
            db.runTransaction { tx ->
                if (!tx.get(ref).exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "matchRef" to matchRef.take(32).ifBlank { mode },
                            "mode" to mode,
                            "winnerUid" to winnerUid.take(128),
                            "winnerName" to winnerName.take(32).ifBlank { "Winner" },
                            "playerCount" to playerCount.coerceIn(2, 4).toLong(),
                            "entryFee" to entryFee,
                            "potCoins" to potCoins,
                            "commissionRate" to MatchEconomy.ADMIN_COMMISSION_PERCENT,
                            "commissionCoins" to commissionCoins,
                            "winnerPrize" to winnerPrize,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
        }
    }

    // ---------- MULTIPLAYER ROOM MUTATIONS ----------

    suspend fun createRoom(
        profile: UserProfile,
        mode: String,
        maxPlayers: Int,
        entryFee: Long,
        publicRoom: Boolean
    ): Result<String> {
        var path = "rooms"
        val normCountry = PaymentRegions.normalizeCountry(profile.country)
        return try {
            val uid = requireUserId()
            val validFee = entryFee.coerceIn(MatchEconomy.MIN_PAID_ENTRY_FEE, 50000L)
            val liveCoins = (db.collection("users").document(uid).get().await().get("coins") as? Number)?.toLong() ?: 0L
            if (liveCoins < validFee) {
                val curLocal = PaymentRegions.formatLocalFromCoins(normCountry, liveCoins)
                val needLocal = PaymentRegions.formatLocalFromCoins(normCountry, validFee)
                return Result.failure(IllegalStateException("Insufficient balance ($curLocal / $liveCoins coins). Need $needLocal ($validFee coins)."))
            }
            var code = generateRoomCode()
            if (db.collection("rooms").document(code).get().await().exists()) {
                code = generateRoomCode()
            }
            path = "rooms/$code"
            val payload = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "mode" to if (mode == "ONLINE") "ONLINE" else "PRIVATE",
                "maxPlayers" to maxPlayers.coerceIn(2, 4).toLong(),
                "entryFee" to validFee,
                "potCoins" to validFee,
                "status" to "WAITING",
                "publicRoom" to publicRoom,
                "memberUids" to listOf(uid),
                "seatUids" to listOf(uid, "", "", ""),
                "seatNames" to listOf(profile.username.take(24), "Open", "Open", "Open"),
                "seatAvatars" to listOf(profile.avatarId, 1L, 2L, 3L),
                "seatReady" to listOf(true, false, false, false),
                "seatBots" to listOf(false, false, false, false),
                "seatActive" to listOf(true, false, false, false),
                "turnIndex" to 0L,
                "diceValue" to 0L,
                "diceRolled" to false,
                "consecutiveSixes" to 0L,
                "turnSeq" to 0L,
                "positions" to List(16) { -1L },
                "winnerSeat" to -1L,
                "lastAction" to "${profile.username} created the table",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(profile: UserProfile, rawCode: String): Result<GameRoom> {
        val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character room code."))
        }
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(code)
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Room $code was not found. Check the code and try again."))
            }
            val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Unable to read room data."))
            if (uid in room.memberUids) {
                return Result.success(room)
            }
            if (room.status != "WAITING") {
                return Result.failure(IllegalStateException("This match has already started."))
            }
            val liveCoins = (db.collection("users").document(uid).get().await().get("coins") as? Number)?.toLong() ?: 0L
            if (room.entryFee > 0L && liveCoins < room.entryFee) {
                val normCountry = PaymentRegions.normalizeCountry(profile.country)
                val curLocal = PaymentRegions.formatLocalFromCoins(normCountry, liveCoins)
                val needLocal = PaymentRegions.formatLocalFromCoins(normCountry, room.entryFee)
                return Result.failure(IllegalStateException("Insufficient balance ($curLocal / $liveCoins coins). Need $needLocal (${room.entryFee} coins) to join room $code."))
            }
            val openSeat = (0..3).firstOrNull { idx ->
                !room.seatActive.getOrElse(idx) { false } && (idx < room.maxPlayers.toInt() || room.maxPlayers == 2L && idx == 2)
            } ?: return Result.failure(IllegalStateException("Room $code is already full."))

            val seatUids = room.seatUids.toMutableList()
            val seatNames = room.seatNames.toMutableList()
            val seatAvatars = room.seatAvatars.toMutableList()
            val seatReady = room.seatReady.toMutableList()
            val seatActive = room.seatActive.toMutableList()

            seatUids[openSeat] = uid
            seatNames[openSeat] = profile.username.take(24)
            seatAvatars[openSeat] = profile.avatarId
            seatReady[openSeat] = false
            seatActive[openSeat] = true

            val members = (room.memberUids + uid).distinct().take(4)
            val pot = room.entryFee * members.size

            ref.update(
                mapOf(
                    "memberUids" to members,
                    "seatUids" to seatUids,
                    "seatNames" to seatNames,
                    "seatAvatars" to seatAvatars,
                    "seatReady" to seatReady,
                    "seatActive" to seatActive,
                    "potCoins" to pot,
                    "lastAction" to "${profile.username} joined the room",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(room.copy(memberUids = members, seatUids = seatUids, seatNames = seatNames, seatAvatars = seatAvatars, seatReady = seatReady, seatActive = seatActive, potCoins = pot))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReady(room: GameRoom, seatIndex: Int): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            requireUserId()
            val ready = room.seatReady.toMutableList()
            ready[seatIndex] = !ready.getOrElse(seatIndex) { false }
            db.collection("rooms").document(room.roomCode).update(
                mapOf(
                    "seatReady" to ready,
                    "lastAction" to "${room.seatNames.getOrElse(seatIndex) { "Player" }} is ${if (ready[seatIndex]) "Ready" else "Not Ready"}",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun fillSeatWithBot(room: GameRoom): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            requireUserId()
            if (room.memberUids.size < 2) {
                return Result.failure(IllegalStateException("Wait for at least 2 real players to join before filling extra seats."))
            }
            val openSeat = (0..3).firstOrNull { !room.seatActive.getOrElse(it) { false } }
                ?: return Result.failure(IllegalStateException("All seats are filled."))
            val botNames = listOf("Aria Bot", "Rohan AI", "Vikram AI", "Zoya Bot")
            val seatUids = room.seatUids.toMutableList()
            val seatNames = room.seatNames.toMutableList()
            val seatAvatars = room.seatAvatars.toMutableList()
            val seatReady = room.seatReady.toMutableList()
            val seatBots = room.seatBots.toMutableList()
            val seatActive = room.seatActive.toMutableList()

            seatUids[openSeat] = "bot_$openSeat"
            seatNames[openSeat] = botNames[openSeat]
            seatAvatars[openSeat] = ((openSeat + 3) % 8).toLong()
            seatReady[openSeat] = true
            seatBots[openSeat] = true
            seatActive[openSeat] = true

            db.collection("rooms").document(room.roomCode).update(
                mapOf(
                    "seatUids" to seatUids,
                    "seatNames" to seatNames,
                    "seatAvatars" to seatAvatars,
                    "seatReady" to seatReady,
                    "seatBots" to seatBots,
                    "seatActive" to seatActive,
                    "potCoins" to room.entryFee * seatActive.count { it },
                    "lastAction" to "${botNames[openSeat]} joined seat ${openSeat + 1}",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startRoomMatch(room: GameRoom): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            requireUserId()
            if (room.memberUids.size < 2) {
                return Result.failure(IllegalStateException("Both players must join the room before the live match can start."))
            }
            val activeIndices = (0..3).filter { room.seatActive.getOrElse(it) { false } }
            if (activeIndices.size < 2) {
                return Result.failure(IllegalStateException("At least 2 players are required."))
            }
            val allReady = activeIndices.all { room.seatReady.getOrElse(it) { false } }
            if (!allReady) {
                return Result.failure(IllegalStateException("All joined players must tap Ready before starting."))
            }
            val firstTurn = activeIndices.firstOrNull() ?: 0
            db.collection("rooms").document(room.roomCode).update(
                mapOf(
                    "status" to "PLAYING",
                    "turnIndex" to firstTurn.toLong(),
                    "lastAction" to "Match started! Roll the die!",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncRoomState(roomCode: String, state: LudoGameState): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to if (state.isFinished) "FINISHED" else "PLAYING",
                    "turnIndex" to state.turnIndex.toLong(),
                    "diceValue" to state.diceValue.toLong(),
                    "diceRolled" to state.diceRolled,
                    "consecutiveSixes" to state.consecutiveSixes.toLong(),
                    "turnSeq" to state.turnSeq,
                    "positions" to state.positions.map { it.toLong() },
                    "winnerSeat" to state.winnerSeat.toLong(),
                    "lastAction" to state.lastAction.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(room: GameRoom, profile: UserProfile, text: String, kind: String): Result<Unit> {
        val clean = text.trim().take(240)
        if (clean.isEmpty()) return Result.success(Unit)
        val path = "rooms/${room.roomCode}/messages"
        return try {
            val uid = requireUserId()
            db.collection("rooms").document(room.roomCode).collection("messages").add(
                mapOf(
                    "roomCode" to room.roomCode,
                    "senderUid" to uid,
                    "senderName" to profile.username.take(32),
                    "text" to clean,
                    "kind" to if (kind == "EMOJI") "EMOJI" else "CHAT",
                    "memberUids" to room.memberUids.ifEmpty { listOf(uid) },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---------- ADMIN ACTIONS ----------

    suspend fun adminAdjustCoins(targetUser: UserProfile, delta: Long, reason: String): Result<Unit> {
        val newBalance = (targetUser.coins + delta).coerceAtLeast(0L)
        val path = "users/${targetUser.userId}"
        return try {
            requireUserId()
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "coins" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logTransactionInternal(targetUser.userId, "ADMIN_ADJUST", delta, newBalance, reason.take(120))
            db.collection("leaderboard").document(targetUser.userId).update(
                mapOf(
                    "coins" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(profile: UserProfile, category: String, message: String): Result<Unit> {
        val clean = message.trim().take(500)
        if (clean.length < 3) return Result.failure(IllegalArgumentException("Please enter at least 3 characters."))
        return try {
            val uid = requireUserId()
            db.collection("admin_reports").add(
                mapOf(
                    "reporterUid" to uid,
                    "reporterName" to profile.username.take(32),
                    "category" to category,
                    "message" to clean,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "admin_reports")
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String): Result<Unit> {
        val path = "admin_reports/$reportId"
        return try {
            requireUserId()
            db.collection("admin_reports").document(reportId).update(
                mapOf("status" to "RESOLVED")
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---------- NEPAL & INDIA DEPOSIT / WITHDRAW REQUESTS ----------

    suspend fun submitWalletRequest(
        profile: UserProfile,
        kind: String,
        country: String,
        method: String,
        amountLocal: Long,
        accountDetail: String,
        referenceId: String
    ): Result<Unit> {
        val normalizedKind = if (kind == "WITHDRAW") "WITHDRAW" else "DEPOSIT"
        val normalizedCountry = if (country == PaymentRegions.COUNTRY_INDIA) PaymentRegions.COUNTRY_INDIA else PaymentRegions.COUNTRY_NEPAL
        val currency = PaymentRegions.currencyFor(normalizedCountry)
        val minAmount = if (normalizedKind == "DEPOSIT") {
            PaymentRegions.minDeposit(normalizedCountry)
        } else {
            PaymentRegions.minWithdraw(normalizedCountry)
        }
        val sym = PaymentRegions.symbolFor(normalizedCountry)
        if (amountLocal < minAmount || amountLocal > 500_000L) {
            return Result.failure(IllegalArgumentException("Enter amount between $sym $minAmount and $sym 500,000."))
        }
        val cleanAccount = accountDetail.trim().take(120)
        if (cleanAccount.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a valid mobile number, UPI ID, or bank account."))
        }
        val cleanRef = referenceId.trim().take(64)
        if (normalizedKind == "DEPOSIT" && cleanRef.length < 4) {
            return Result.failure(IllegalArgumentException("Enter the transaction / UTR reference ID (min 4 chars)."))
        }
        val amountCoins = PaymentRegions.localToCoins(normalizedCountry, amountLocal).coerceIn(50L, 1_000_000L)
        if (normalizedKind == "WITHDRAW" && profile.coins < amountCoins) {
            return Result.failure(IllegalArgumentException("Insufficient coins. You need $amountCoins coins for $sym $amountLocal."))
        }

        val path = "wallet_requests"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "username" to profile.username.take(32).ifBlank { "Player" },
                "playerCode" to profile.playerCode.take(16).ifBlank { "RL0000" },
                "kind" to normalizedKind,
                "country" to normalizedCountry,
                "currency" to currency,
                "method" to method,
                "amountLocal" to amountLocal,
                "amountCoins" to amountCoins,
                "accountDetail" to cleanAccount,
                "referenceId" to if (normalizedKind == "DEPOSIT") cleanRef else "",
                "note" to "",
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("wallet_requests").add(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically reviews a PENDING deposit or withdrawal request (Admin-only via Firestore rules).
     * Rejects double-review and checks sufficient balance before approving a withdrawal.
     */
    suspend fun reviewWalletRequest(
        request: WalletRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val reqRef = db.collection("wallet_requests").document(request.id)
        val userRef = db.collection("users").document(request.userId)
        val lbRef = db.collection("leaderboard").document(request.userId)
        val cleanNote = adminNote.trim().take(200)
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        val sym = PaymentRegions.symbolFor(request.country)

        return try {
            requireUserId()
            var txDescription = ""
            var coinDelta = 0L
            var updatedBalance = 0L

            db.runTransaction { tx ->
                // All reads MUST execute before any writes in Firestore transactions
                val reqSnap = tx.get(reqRef)
                val currentStatus = reqSnap.getString("status") ?: "UNKNOWN"
                if (currentStatus != "PENDING") {
                    throw IllegalStateException("This request has already been $currentStatus.")
                }

                val userSnap = if (approve) tx.get(userRef) else null
                val lbSnap = if (approve) tx.get(lbRef) else null

                if (approve && userSnap != null) {
                    val currentCoins = (userSnap.get("coins") as? Number)?.toLong() ?: 0L
                    coinDelta = if (request.kind == "DEPOSIT") request.amountCoins else -request.amountCoins
                    if (request.kind == "WITHDRAW" && currentCoins < request.amountCoins) {
                        throw IllegalStateException("User only has $currentCoins coins (needs ${request.amountCoins}).")
                    }
                    updatedBalance = (currentCoins + coinDelta).coerceAtLeast(0L)
                    tx.update(userRef, mapOf(
                        "coins" to updatedBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                    if (lbSnap != null && lbSnap.exists()) {
                        tx.update(lbRef, mapOf(
                            "coins" to updatedBalance,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ))
                    }
                    txDescription = "${if (request.kind == "DEPOSIT") "Deposit" else "Withdraw"} Approved • ${PaymentRegions.methodLabel(request.method)} ($sym ${request.amountLocal})"
                }

                tx.update(reqRef, mapOf(
                    "status" to newStatus,
                    "note" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }.await()

            if (approve && coinDelta != 0L) {
                logTransactionInternal(request.userId, "ADMIN_ADJUST", coinDelta, updatedBalance, txDescription)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "wallet_requests/${request.id}")
            Result.failure(e)
        }
    }

    // ---------- HELPERS ----------

    private suspend fun logTransactionInternal(
        userId: String,
        type: String,
        amount: Long,
        balanceAfter: Long,
        description: String
    ) {
        db.collection("users").document(userId).collection("transactions").add(
            mapOf(
                "userId" to userId,
                "type" to type,
                "amount" to amount,
                "balanceAfter" to balanceAfter,
                "description" to description.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun syncLeaderboardEntry(profile: UserProfile) {
        val uid = profile.userId.ifBlank { return }
        val ref = db.collection("leaderboard").document(uid)
        val data = mapOf(
            "userId" to uid,
            "username" to profile.username.take(24).ifBlank { "Player" },
            "avatarId" to profile.avatarId.coerceIn(0L, 7L),
            "playerCode" to profile.playerCode.take(16).ifBlank { "RL0000" },
            "wins" to profile.wins,
            "totalMatches" to profile.totalMatches,
            "winRate" to profile.winRate,
            "rankingPoints" to profile.rankingPoints,
            "coins" to profile.coins,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        runCatching { ref.set(data).await() }
    }

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: (error as? Exception)
        if (root != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(root, op, path)
        }
    }

    suspend fun adminRefundRoom(roomCode: String): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomCode)
        return try {
            requireUserId()
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                if (!roomSnap.exists()) {
                    throw IllegalStateException("Room $roomCode not found.")
                }
                val entryFee = (roomSnap.get("entryFee") as? Number)?.toLong() ?: 0L
                val memberUids = (roomSnap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val status = roomSnap.getString("status") ?: ""
                if (status == "REFUNDED") {
                    throw IllegalStateException("Room already refunded.")
                }
                if (entryFee <= 0L) {
                    throw IllegalStateException("Free match (0 entry fee) cannot be refunded.")
                }
                if (memberUids.isEmpty()) {
                    throw IllegalStateException("No members in room $roomCode.")
                }

                for (uid in memberUids) {
                    if (uid.isNotBlank()) {
                        val userRef = db.collection("users").document(uid)
                        val lbRef = db.collection("leaderboard").document(uid)
                        val userSnap = tx.get(userRef)
                        val lbSnap = tx.get(lbRef)
                        if (userSnap.exists()) {
                            val cur = (userSnap.get("coins") as? Number)?.toLong() ?: 0L
                            val updated = cur + entryFee
                            tx.update(userRef, mapOf(
                                "coins" to updated,
                                "updatedAt" to FieldValue.serverTimestamp()
                            ))
                            if (lbSnap.exists()) {
                                tx.update(lbRef, mapOf(
                                    "coins" to updated,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                ))
                            }
                        }
                    }
                }

                tx.update(roomRef, mapOf(
                    "status" to "REFUNDED",
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
            Result.failure(e)
        }
    }

    suspend fun adjustUserCoins(userId: String, delta: Long, description: String): Result<Unit> {
        val userRef = db.collection("users").document(userId)
        val lbRef = db.collection("leaderboard").document(userId)
        return try {
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val lbSnap = tx.get(lbRef)
                val cur = (userSnap.get("coins") as? Number)?.toLong() ?: 0L
                val updated = (cur + delta).coerceAtLeast(0L)
                tx.update(userRef, mapOf("coins" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                if (lbSnap.exists()) {
                    tx.update(lbRef, mapOf("coins" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                }
                val txRef = userRef.collection("transactions").document()
                tx.set(txRef, mapOf(
                    "userId" to userId,
                    "type" to if (delta >= 0) "CREDIT" else "DEBIT",
                    "amount" to delta,
                    "balanceAfter" to updated,
                    "description" to description.take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                ))
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "bistharish8848@gmail.com"
    }
}
