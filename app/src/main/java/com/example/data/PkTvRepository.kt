package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CatalogItem
import com.example.model.CreatorEarning
import com.example.model.DownloadRecord
import com.example.model.Episode
import com.example.model.FavoriteItem
import com.example.model.LiveChannel
import com.example.model.MediaType
import com.example.model.MonetizationConfig
import com.example.model.SubscriptionTier
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VideoQuality
import com.example.model.WatchHistoryItem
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PkTvRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing PK TV data.")

    fun observePublishedCatalog(): Flow<List<CatalogItem>> =
        db.collection("catalog")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(CatalogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.popularityScore }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "catalog") }

    fun observeAllCatalogForAdmin(): Flow<List<CatalogItem>> =
        db.collection("catalog")
            .snapshots()
            .map { snap ->
                snap.toObjects(CatalogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.popularityScore }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "catalog") }

    fun observeEpisodes(mediaId: String): Flow<List<Episode>> =
        db.collection("catalog").document(mediaId).collection("episodes")
            .snapshots()
            .map { snap ->
                snap.toObjects(Episode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "catalog/$mediaId/episodes") }

    fun observeActiveLiveChannels(): Flow<List<LiveChannel>> =
        db.collection("live_channels")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.channelNumber }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "live_channels") }

    fun observeAllLiveChannelsForAdmin(): Flow<List<LiveChannel>> =
        db.collection("live_channels")
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.channelNumber }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "live_channels") }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error -> logFlowError(error, OperationType.GET, "users/$userId") }

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> =
        db.collection("users").document(userId).collection("favorites")
            .snapshots()
            .map { snap ->
                snap.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "users/$userId/favorites") }

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryItem>> =
        db.collection("users").document(userId).collection("watch_history")
            .snapshots()
            .map { snap ->
                snap.toObjects(WatchHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "users/$userId/watch_history") }

    fun observeDownloadRecords(userId: String): Flow<List<DownloadRecord>> =
        db.collection("users").document(userId).collection("download_records")
            .snapshots()
            .map { snap ->
                snap.toObjects(DownloadRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "users/$userId/download_records") }

    fun observeMonetizationConfig(): Flow<MonetizationConfig> =
        db.collection("monetization_config").document("global")
            .snapshots()
            .map { snap ->
                snap.toObject(MonetizationConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: MonetizationConfig()
            }
            .catch { error -> logFlowError(error, OperationType.GET, "monetization_config/global") }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "users") }

    fun observeCreatorEarnings(userId: String, isAdmin: Boolean): Flow<List<CreatorEarning>> =
        (if (isAdmin) {
            db.collection("creator_earnings")
        } else {
            db.collection("creator_earnings").whereEqualTo("creatorId", userId)
        })
            .snapshots()
            .map { snap ->
                snap.toObjects(CreatorEarning::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "creator_earnings") }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "users/$userId") {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val isBootstrapAdmin = email.equals(SampleCatalogSeed.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to displayName.ifBlank { "PK Viewer" }.take(80),
                "email" to email.take(200),
                "role" to (if (isBootstrapAdmin) UserRole.ADMIN.name else UserRole.VIEWER.name),
                "subscriptionTier" to SubscriptionTier.FREE.name,
                "subscriptionActive" to false,
                "creatorEarningsUsd" to 0.0,
                "rewardPoints" to 0L,
                "accountSuspended" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
        }
    }

    suspend fun toggleFavorite(userId: String, item: CatalogItem, isCurrentlyFavorite: Boolean): Result<Unit> {
        val path = "users/$userId/favorites/${item.id}"
        return runMutation(if (isCurrentlyFavorite) OperationType.DELETE else OperationType.CREATE, path) {
            val uid = requireUserId()
            check(uid == userId)
            require(item.id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("favorites").document(item.id)
            if (isCurrentlyFavorite) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "mediaId" to item.id,
                    "title" to item.title.take(160),
                    "posterKey" to item.posterKey.take(500),
                    "mediaType" to MediaType.fromRaw(item.mediaType).name,
                    "rating" to item.rating.coerceIn(0.0, 10.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
        }
    }

    suspend fun recordWatchProgress(
        userId: String,
        mediaId: String,
        title: String,
        posterKey: String,
        mediaType: String,
        positionMs: Long,
        durationMs: Long,
        episodeId: String = "",
        episodeTitle: String = "",
    ): Result<Unit> = runMutation(OperationType.WRITE, "users/$userId/watch_history/$mediaId") {
        val uid = requireUserId()
        check(uid == userId)
        require(mediaId.isNotBlank())
        val docRef = db.collection("users").document(uid).collection("watch_history").document(mediaId)
        val snap = docRef.get().await()
        val safeType = if (mediaType == "LIVE") "LIVE" else MediaType.fromRaw(mediaType).name
        val deviceLabel = android.os.Build.MODEL.orEmpty().ifBlank { "Android Device" }.take(80)
        if (snap.exists()) {
            val updates = mutableMapOf<String, Any>(
                "title" to title.take(160),
                "posterKey" to posterKey.take(500),
                "mediaType" to safeType,
                "positionMs" to positionMs.coerceAtLeast(0L),
                "durationMs" to durationMs.coerceAtLeast(0L),
                "deviceName" to deviceLabel,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (episodeId.isNotBlank()) {
                updates["episodeId"] = episodeId.take(128)
            }
            if (episodeTitle.isNotBlank()) {
                updates["episodeTitle"] = episodeTitle.take(160)
            }
            docRef.update(updates).await()
        } else {
            val payload = mutableMapOf<String, Any>(
                "mediaId" to mediaId.take(128),
                "title" to title.take(160),
                "posterKey" to posterKey.take(500),
                "mediaType" to safeType,
                "positionMs" to positionMs.coerceAtLeast(0L),
                "durationMs" to durationMs.coerceAtLeast(0L),
                "deviceName" to deviceLabel,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (episodeId.isNotBlank()) {
                payload["episodeId"] = episodeId.take(128)
            }
            if (episodeTitle.isNotBlank()) {
                payload["episodeTitle"] = episodeTitle.take(160)
            }
            docRef.set(payload).await()
        }
    }

    suspend fun saveDownloadRecord(
        userId: String,
        mediaId: String,
        title: String,
        quality: VideoQuality,
        streamUrl: String,
        posterKey: String,
    ): Result<Unit> = runMutation(OperationType.WRITE, "users/$userId/download_records/$mediaId") {
        val uid = requireUserId()
        check(uid == userId)
        val docRef = db.collection("users").document(uid).collection("download_records").document(mediaId)
        val snap = docRef.get().await()
        if (snap.exists()) {
            docRef.update(
                mapOf(
                    "title" to title.take(160),
                    "qualityLabel" to quality.label,
                    "streamUrl" to streamUrl.take(1000),
                    "posterKey" to posterKey.take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "mediaId" to mediaId.take(128),
                    "title" to title.take(160),
                    "qualityLabel" to quality.label,
                    "streamUrl" to streamUrl.take(1000),
                    "posterKey" to posterKey.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun deleteDownloadRecord(userId: String, mediaId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/$userId/download_records/$mediaId") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("download_records").document(mediaId)
                .delete().await()
        }

    suspend fun updateSubscriptionPlan(userId: String, tier: SubscriptionTier): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$userId") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "subscriptionTier" to tier.name,
                    "subscriptionActive" to (tier != SubscriptionTier.FREE),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun addRewardPoints(userId: String, deltaPoints: Long): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$userId") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "rewardPoints" to FieldValue.increment(deltaPoints.coerceAtLeast(1L)),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- Admin & Creator Management ---

    suspend fun saveCatalogItem(item: CatalogItem, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || item.id.isBlank()) {
            db.collection("catalog").document().id
        } else {
            item.id
        }
        return runMutation(
            if (isNew) OperationType.CREATE else OperationType.UPDATE,
            "catalog/$docId",
        ) {
            val uid = requireUserId()
            val ref = db.collection("catalog").document(docId)
            if (isNew) {
                val prepared = item.copy(creatorId = item.creatorId.ifBlank { uid })
                ref.set(prepared.toCreateMap()).await()
            } else {
                ref.update(item.toAdminUpdateMap()).await()
            }
        }
    }

    suspend fun deleteCatalogItem(mediaId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "catalog/$mediaId") {
            requireUserId()
            db.collection("catalog").document(mediaId).delete().await()
        }

    suspend fun saveLiveChannel(channel: LiveChannel, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || channel.id.isBlank()) {
            db.collection("live_channels").document().id
        } else {
            channel.id
        }
        return runMutation(
            if (isNew) OperationType.CREATE else OperationType.UPDATE,
            "live_channels/$docId",
        ) {
            requireUserId()
            val ref = db.collection("live_channels").document(docId)
            if (isNew) {
                ref.set(channel.toCreateMap()).await()
            } else {
                ref.update(channel.toUpdateMap()).await()
            }
        }
    }

    suspend fun deleteLiveChannel(channelId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "live_channels/$channelId") {
            requireUserId()
            db.collection("live_channels").document(channelId).delete().await()
        }

    suspend fun saveMonetizationConfig(config: MonetizationConfig): Result<Unit> =
        runMutation(OperationType.WRITE, "monetization_config/global") {
            requireUserId()
            val ref = db.collection("monetization_config").document("global")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(config.toWriteMap()).await()
            } else {
                ref.set(config.toWriteMap()).await()
            }
        }

    suspend fun adminUpdateUser(
        targetUserId: String,
        role: UserRole,
        tier: SubscriptionTier,
        suspended: Boolean,
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/$targetUserId") {
        requireUserId()
        db.collection("users").document(targetUserId).update(
            mapOf(
                "role" to role.name,
                "subscriptionTier" to tier.name,
                "subscriptionActive" to (tier != SubscriptionTier.FREE),
                "accountSuspended" to suspended,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun seedInitialDataForAdmin(): Result<Unit> =
        runMutation(OperationType.WRITE, "catalog") {
            val uid = requireUserId()
            val batch = db.batch()
            SampleCatalogSeed.initialCatalog(uid).forEach { item ->
                val ref = db.collection("catalog").document(item.id)
                batch.set(ref, item.toCreateMap())
                SampleCatalogSeed.episodesFor(item.id).forEach { ep ->
                    val epRef = ref.collection("episodes").document(ep.id)
                    batch.set(epRef, ep.toCreateMap())
                }
            }
            SampleCatalogSeed.initialLiveChannels().forEach { channel ->
                batch.set(db.collection("live_channels").document(channel.id), channel.toCreateMap())
            }
            batch.set(
                db.collection("monetization_config").document("global"),
                MonetizationConfig().toWriteMap(),
            )
            SampleCatalogSeed.initialCreatorEarnings(uid).forEach { earning ->
                batch.set(
                    db.collection("creator_earnings").document(earning.id),
                    mapOf(
                        "creatorId" to earning.creatorId,
                        "creatorName" to earning.creatorName,
                        "mediaId" to earning.mediaId,
                        "mediaTitle" to earning.mediaTitle,
                        "adRevenueUsd" to earning.adRevenueUsd,
                        "subscriptionShareUsd" to earning.subscriptionShareUsd,
                        "impressions" to earning.impressions,
                        "watchHours" to earning.watchHours,
                        "payoutStatus" to earning.payoutStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
        }

    private suspend inline fun runMutation(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> Unit,
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (auth.currentUser != null) {
            handleFirestoreError(firestoreError ?: error, op, path)
        }
        throw error
    }
}
