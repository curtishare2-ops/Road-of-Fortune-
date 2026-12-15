package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CarColor
import com.example.model.GameMap
import com.example.model.GameRoom
import com.example.model.PlayerState
import com.example.model.RoomStatus
import com.example.model.UserStats
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(chars[Random.nextInt(chars.length)])
            }
        }
    }

    fun observeUserStats(userId: String): Flow<UserStats?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyRooms(userId: String): Flow<List<GameRoom>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        GameRoom.fromSnapshotData(
                            roomCode = doc.id,
                            data = data,
                            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        )
                    }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> = flow {
        val uid = requireUserId()
        val normalized = roomCode.trim().uppercase()
        require(normalized.matches(Regex("^[A-Z0-9]{6}$"))) { "Invalid room code" }
        val path = "rooms/$normalized"
        emitAll(
            db.collection("rooms").document(normalized)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else {
                        val data = doc.data ?: return@map null
                        GameRoom.fromSnapshotData(
                            roomCode = doc.id,
                            data = data,
                            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        hostPlayer: PlayerState,
        selectedMap: GameMap = GameMap.HAMILTON_OH
    ): Result<String> {
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            val code = generateRoomCode()
            docPath = "rooms/$code"
            val seatedHost = hostPlayer.copy(id = uid, bot = false, seatIndex = 0)
            val payload = mapOf(
                "roomCode" to code,
                "hostId" to uid,
                "status" to RoomStatus.WAITING.name,
                "selectedMap" to selectedMap.name,
                "memberUids" to listOf(uid),
                "players" to listOf(seatedHost.toFirestoreMap()),
                "currentTurnIndex" to 0L,
                "turnNumber" to 1L,
                "lastSpin" to 0L,
                "lastActionBanner" to "${seatedHost.name} opened room $code (${selectedMap.displayName})!",
                "logs" to listOf("${seatedHost.name} created room $code on ${selectedMap.displayName}"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLobbyMap(
        roomCode: String,
        selectedMap: GameMap,
        banner: String
    ): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "selectedMap" to selectedMap.name,
                    "lastActionBanner" to banner.take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawRoomCode: String, player: PlayerState): Result<String> {
        val code = rawRoomCode.trim().uppercase()
        val docPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            require(code.matches(Regex("^[A-Z0-9]{6}$"))) { "Room code must be 6 letters or numbers." }
            val docRef = db.collection("rooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Room $code was not found."))
            }
            val data = snap.data ?: return Result.failure(IllegalStateException("Room $code is empty."))
            val room = GameRoom.fromSnapshotData(code, data, null, null)

            if (uid in room.memberUids) {
                return Result.success(code)
            }
            if (room.statusEnum != RoomStatus.WAITING) {
                return Result.failure(IllegalStateException("Match $code has already started."))
            }
            if (room.players.size >= 4) {
                return Result.failure(IllegalStateException("Room $code is full (4/4 players)."))
            }

            // Pick a non-conflicting car color if requested color is taken
            val takenColors = room.players.map { it.carColorEnum }.toSet()
            val chosenColor = if (player.carColorEnum !in takenColors) {
                player.carColorEnum
            } else {
                CarColor.entries.firstOrNull { it !in takenColors } ?: CarColor.BLUE
            }

            val joinedPlayer = player.copy(
                id = uid,
                bot = false,
                carColor = chosenColor.name,
                seatIndex = room.players.size
            )
            val updatedMembers = room.memberUids + uid
            val updatedPlayers = (room.players + joinedPlayer).map { it.toFirestoreMap() }
            val updatedLogs = (room.logs + "${joinedPlayer.name} joined room $code").takeLast(30)

            docRef.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "players" to updatedPlayers,
                    "logs" to updatedLogs,
                    "lastActionBanner" to "${joinedPlayer.name} joined the lobby!",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLobbyPlayers(
        roomCode: String,
        players: List<PlayerState>,
        banner: String,
        logs: List<String>,
        status: RoomStatus = RoomStatus.WAITING
    ): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "players" to players.map { it.toFirestoreMap() },
                "lastActionBanner" to banner.take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (status == RoomStatus.PLAYING) {
                payload["status"] = RoomStatus.PLAYING.name
                payload["currentTurnIndex"] = 0L
                payload["turnNumber"] = 1L
                payload["lastSpin"] = 0L
                payload["logs"] = logs.takeLast(30)
            }
            db.collection("rooms").document(roomCode).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOwnLobbyToken(
        roomCode: String,
        updatedPlayers: List<PlayerState>,
        banner: String
    ): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "players" to updatedPlayers.map { it.toFirestoreMap() },
                    "lastActionBanner" to banner.take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveWaitingRoom(room: GameRoom): Result<Unit> {
        val docPath = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            if (uid == room.hostId) {
                db.collection("rooms").document(room.roomCode).delete().await()
            } else {
                val leavingName = room.players.firstOrNull { it.id == uid }?.name ?: "Player"
                val newMembers = room.memberUids.filter { it != uid }
                val newPlayers = room.players.filter { it.id != uid }
                    .mapIndexed { idx, p -> p.copy(seatIndex = idx).toFirestoreMap() }
                val newLogs = (room.logs + "$leavingName left the lobby").takeLast(30)
                db.collection("rooms").document(room.roomCode).update(
                    mapOf(
                        "memberUids" to newMembers,
                        "players" to newPlayers,
                        "logs" to newLogs,
                        "lastActionBanner" to "$leavingName left the lobby",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun commitTurnState(
        roomCode: String,
        players: List<PlayerState>,
        currentTurnIndex: Int,
        turnNumber: Int,
        lastSpin: Int,
        banner: String,
        logs: List<String>,
        status: RoomStatus
    ): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "players" to players.map { it.toFirestoreMap() },
                    "currentTurnIndex" to currentTurnIndex.toLong(),
                    "turnNumber" to turnNumber.toLong(),
                    "lastSpin" to lastSpin.toLong(),
                    "lastActionBanner" to banner.take(240),
                    "logs" to logs.takeLast(35),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordCompletedMatch(
        displayName: String,
        netWorth: Int,
        isWinner: Boolean
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Player" }.take(50)
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "gamesPlayed" to 1L,
                        "wins" to if (isWinner) 1L else 0L,
                        "highestNetWorth" to netWorth.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val prevGames = snap.getLong("gamesPlayed") ?: 0L
                val prevWins = snap.getLong("wins") ?: 0L
                val prevBest = snap.getLong("highestNetWorth") ?: 0L
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "gamesPlayed" to (prevGames + 1L),
                        "wins" to (prevWins + if (isWinner) 1L else 0L),
                        "highestNetWorth" to maxOf(prevBest, netWorth.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
