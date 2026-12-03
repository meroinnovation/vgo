package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppNotification
import com.example.model.AuditLog
import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.CouponCode
import com.example.model.DeviceRecord
import com.example.model.EpisodeItem
import com.example.model.EpgProgram
import com.example.model.FavoriteItem
import com.example.model.HomepageSection
import com.example.model.M3uPlaylist
import com.example.model.MediaServer
import com.example.model.ResellerCustomer
import com.example.model.SubscriptionPackage
import com.example.model.SubscriptionRecord
import com.example.model.SupportTicket
import com.example.model.UserAccount
import com.example.model.UserProfile
import com.example.model.VodItem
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.util.UUID

class VgoRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun userDoc(uid: String) = db.collection("users").document(uid)
  private fun subCol(uid: String, name: String) = userDoc(uid).collection(name)

  private fun requireUserId(): String =
    auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

  private fun <T> observeCollection(
    uid: String,
    collectionName: String,
    clazz: Class<T>,
  ): Flow<List<T>> = flow {
    if (uid.isBlank() || auth.currentUser?.uid != uid) {
      emit(emptyList())
      return@flow
    }
    val path = "users/$uid/$collectionName"
    emitAll(
      subCol(uid, collectionName)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  fun observeUserAccount(uid: String): Flow<UserAccount?> = flow {
    if (uid.isBlank() || auth.currentUser?.uid != uid) {
      emit(null)
      return@flow
    }
    val path = "users/$uid"
    emitAll(
      userDoc(uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  fun observeChannels(uid: String): Flow<List<Channel>> =
    observeCollection(uid, "channels", Channel::class.java)

  fun observeCategories(uid: String): Flow<List<ChannelCategory>> =
    observeCollection(uid, "categories", ChannelCategory::class.java)

  fun observePlaylists(uid: String): Flow<List<M3uPlaylist>> =
    observeCollection(uid, "playlists", M3uPlaylist::class.java)

  fun observeVod(uid: String): Flow<List<VodItem>> =
    observeCollection(uid, "vod", VodItem::class.java)

  fun observeEpisodes(uid: String): Flow<List<EpisodeItem>> =
    observeCollection(uid, "episodes", EpisodeItem::class.java)

  fun observeEpg(uid: String): Flow<List<EpgProgram>> =
    observeCollection(uid, "epg", EpgProgram::class.java)

  fun observeProfiles(uid: String): Flow<List<UserProfile>> =
    observeCollection(uid, "profiles", UserProfile::class.java)

  fun observeDevices(uid: String): Flow<List<DeviceRecord>> =
    observeCollection(uid, "devices", DeviceRecord::class.java)

  fun observeWatchHistory(uid: String): Flow<List<WatchHistoryItem>> =
    observeCollection(uid, "watch_history", WatchHistoryItem::class.java)

  fun observeFavorites(uid: String): Flow<List<FavoriteItem>> =
    observeCollection(uid, "favorites", FavoriteItem::class.java)

  fun observeServers(uid: String): Flow<List<MediaServer>> =
    observeCollection(uid, "servers", MediaServer::class.java)

  fun observeHomepageSections(uid: String): Flow<List<HomepageSection>> =
    observeCollection(uid, "homepage_sections", HomepageSection::class.java)

  fun observePackages(uid: String): Flow<List<SubscriptionPackage>> =
    observeCollection(uid, "packages", SubscriptionPackage::class.java)

  fun observeSubscriptions(uid: String): Flow<List<SubscriptionRecord>> =
    observeCollection(uid, "subscriptions", SubscriptionRecord::class.java)

  fun observeCoupons(uid: String): Flow<List<CouponCode>> =
    observeCollection(uid, "coupons", CouponCode::class.java)

  fun observeResellerCustomers(uid: String): Flow<List<ResellerCustomer>> =
    observeCollection(uid, "reseller_customers", ResellerCustomer::class.java)

  fun observeNotifications(uid: String): Flow<List<AppNotification>> =
    observeCollection(uid, "notifications", AppNotification::class.java)

  fun observeTickets(uid: String): Flow<List<SupportTicket>> =
    observeCollection(uid, "support_tickets", SupportTicket::class.java)

  fun observeAuditLogs(uid: String): Flow<List<AuditLog>> =
    observeCollection(uid, "audit_logs", AuditLog::class.java)

  suspend fun ensureUserAndSeedWorkspace(uid: String): Result<Unit> {
    val path = "users/$uid"
    return try {
      val currentUser = auth.currentUser ?: throw IllegalStateException("Not signed in")
      check(currentUser.uid == uid) { "Session mismatch" }
      val snap = userDoc(uid).get().await()
      val isBootstrappedAdmin = currentUser.email.equals("meroinnovation@gmail.com", ignoreCase = true) && currentUser.isEmailVerified
      if (!snap.exists()) {
        val accountPayload = mapOf(
          "userId" to uid,
          "displayName" to (currentUser.displayName?.take(120)?.ifBlank { "VGO Viewer" } ?: "VGO Viewer"),
          "email" to (currentUser.email?.take(200) ?: "viewer@vgo.ott"),
          "role" to if (isBootstrappedAdmin) "SUPER_ADMIN" else "SUBSCRIBER",
          "subscriptionTier" to "7-Day Free Trial",
          "subscriptionStatus" to "ACTIVE",
          "subscriptionExpiresAtMs" to (System.currentTimeMillis() + 7L * 86400_000L),
          "maxDevices" to 4,
          "concurrentLimit" to 2,
          "parentalPinHash" to "1234",
          "preferredLanguage" to "en",
          "blocked" to false,
          "backendApiUrl" to "",
          "whiteLabelAppName" to "VGO",
          "whiteLabelAccentHex" to "#F25430",
          "maintenanceMode" to false,
          "seeded" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        userDoc(uid).set(accountPayload).await()
        seedWorkspaceCollections(uid)
      } else {
        val alreadySeeded = snap.getBoolean("seeded") == true
        if (!alreadySeeded) {
          seedWorkspaceCollections(uid)
          userDoc(uid).update(
            mapOf("seeded" to true, "updatedAt" to FieldValue.serverTimestamp())
          ).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  private suspend fun seedWorkspaceCollections(uid: String) {
    val batch = db.batch()
    fun putDoc(col: String, id: String, data: Map<String, Any?>) {
      val clean = data.filterValues { it != null }.toMutableMap()
      clean["createdAt"] = FieldValue.serverTimestamp()
      clean["updatedAt"] = FieldValue.serverTimestamp()
      batch.set(subCol(uid, col).document(id), clean)
    }

    VgoSeedData.categories().forEach { (id, c) ->
      putDoc("categories", id, mapOf(
        "name" to c.name, "type" to c.type, "sortOrder" to c.sortOrder,
        "enabled" to c.enabled, "locked" to c.locked, "iconName" to c.iconName,
      ))
    }
    VgoSeedData.servers().forEach { (id, s) ->
      putDoc("servers", id, mapOf(
        "name" to s.name, "baseUrl" to s.baseUrl, "region" to s.region, "priority" to s.priority,
        "backupServerId" to s.backupServerId, "status" to s.status, "maintenance" to s.maintenance,
        "latencyMs" to s.latencyMs, "uptimePercent" to s.uptimePercent,
        "storageUsedGb" to s.storageUsedGb, "storageTotalGb" to s.storageTotalGb,
        "activeStreams" to s.activeStreams, "maxStreams" to s.maxStreams,
      ))
    }
    VgoSeedData.channels().forEach { (id, ch) ->
      putDoc("channels", id, channelToMap(ch))
    }
    VgoSeedData.vodItems().forEach { (id, v) ->
      putDoc("vod", id, vodToMap(v))
    }
    VgoSeedData.episodes().forEach { (id, ep) ->
      putDoc("episodes", id, mapOf(
        "seriesId" to ep.seriesId, "seasonNumber" to ep.seasonNumber,
        "episodeNumber" to ep.episodeNumber, "title" to ep.title,
        "description" to ep.description, "thumbnailUrl" to ep.thumbnailUrl,
        "streamUrl" to ep.streamUrl, "durationMinutes" to ep.durationMinutes,
        "audioLanguage" to ep.audioLanguage, "subtitleUrl" to ep.subtitleUrl,
      ))
    }
    VgoSeedData.epgPrograms().forEach { (id, p) ->
      putDoc("epg", id, mapOf(
        "channelEpgId" to p.channelEpgId, "channelName" to p.channelName,
        "title" to p.title, "description" to p.description, "category" to p.category,
        "startTimeMs" to p.startTimeMs, "endTimeMs" to p.endTimeMs,
        "catchUpAvailable" to p.catchUpAvailable, "timezoneOffset" to p.timezoneOffset,
        "sourceName" to p.sourceName,
      ))
    }
    VgoSeedData.profiles().forEach { (id, p) ->
      putDoc("profiles", id, mapOf(
        "name" to p.name, "avatarColorHex" to p.avatarColorHex,
        "kidsProfile" to p.kidsProfile, "maxAgeRating" to p.maxAgeRating,
        "pinProtected" to p.pinProtected, "preferredLanguage" to p.preferredLanguage,
      ))
    }
    VgoSeedData.homepageSections().forEach { (id, sec) ->
      putDoc("homepage_sections", id, mapOf(
        "title" to sec.title, "sectionType" to sec.sectionType,
        "categoryFilter" to sec.categoryFilter, "sortOrder" to sec.sortOrder,
        "enabled" to sec.enabled, "backgroundHex" to sec.backgroundHex,
        "bannerImageUrl" to sec.bannerImageUrl, "campaignSchedule" to sec.campaignSchedule,
      ))
    }
    VgoSeedData.packages().forEach { (id, pkg) ->
      putDoc("packages", id, mapOf(
        "name" to pkg.name, "durationDays" to pkg.durationDays, "planCode" to pkg.planCode,
        "priceUsd" to pkg.priceUsd, "maxDevices" to pkg.maxDevices,
        "concurrentStreams" to pkg.concurrentStreams, "includesVod" to pkg.includesVod,
        "includes4k" to pkg.includes4k, "includesCatchUp" to pkg.includesCatchUp,
        "active" to pkg.active, "description" to pkg.description,
      ))
    }
    VgoSeedData.coupons().forEach { (id, c) ->
      putDoc("coupons", id, mapOf(
        "code" to c.code, "discountType" to c.discountType, "discountValue" to c.discountValue,
        "maxUses" to c.maxUses, "usedCount" to c.usedCount, "active" to c.active,
        "expiresAtMs" to c.expiresAtMs, "campaignName" to c.campaignName,
      ))
    }
    VgoSeedData.playlists().forEach { (id, pl) ->
      putDoc("playlists", id, mapOf(
        "name" to pl.name, "sourceType" to pl.sourceType, "sourceUrl" to pl.sourceUrl,
        "channelCount" to pl.channelCount, "duplicateCount" to pl.duplicateCount,
        "autoSync" to pl.autoSync, "syncIntervalHours" to pl.syncIntervalHours,
        "status" to pl.status, "lastError" to pl.lastError, "lastSyncedAtMs" to pl.lastSyncedAtMs,
      ))
    }
    VgoSeedData.resellerCustomers().forEach { (id, rc) ->
      putDoc("reseller_customers", id, mapOf(
        "fullName" to rc.fullName, "email" to rc.email, "phone" to rc.phone,
        "packageName" to rc.packageName, "status" to rc.status,
        "commissionUsd" to rc.commissionUsd, "saleAmountUsd" to rc.saleAmountUsd,
        "expiresAtMs" to rc.expiresAtMs, "maxDevices" to rc.maxDevices,
      ))
    }
    VgoSeedData.notifications().forEach { (id, n) ->
      putDoc("notifications", id, mapOf(
        "title" to n.title, "body" to n.body, "type" to n.type,
        "targetGroup" to n.targetGroup, "scheduledAtMs" to n.scheduledAtMs, "read" to n.read,
      ))
    }
    VgoSeedData.tickets().forEach { (id, t) ->
      putDoc("support_tickets", id, mapOf(
        "subject" to t.subject, "category" to t.category, "priority" to t.priority,
        "status" to t.status, "message" to t.message, "adminReply" to t.adminReply,
      ))
    }
    putDoc("devices", "dev_primary_tv", mapOf(
      "deviceName" to "VGO Smart Display", "deviceType" to "ANDROID_TV",
      "activationCode" to "VGO884", "activated" to true,
      "ipAddress" to "10.0.2.15", "appVersion" to "1.0.0",
      "lastActiveAtMs" to System.currentTimeMillis(),
    ))
    batch.commit().await()
  }

  private fun channelToMap(ch: Channel): Map<String, Any?> = mapOf(
    "name" to ch.name.take(120),
    "channelNumber" to ch.channelNumber.coerceIn(0, 99999),
    "logoUrl" to ch.logoUrl.take(1000),
    "bannerUrl" to ch.bannerUrl.take(1000),
    "description" to ch.description.take(1000),
    "categoryId" to ch.categoryId.take(128),
    "categoryName" to ch.categoryName.ifBlank { "General" }.take(80),
    "m3uUrl" to ch.m3uUrl.take(1000),
    "m3u8Url" to ch.m3u8Url.take(1000),
    "backupUrls" to ch.backupUrls.take(10),
    "previousUrls" to ch.previousUrls.take(10),
    "epgId" to ch.epgId.take(128),
    "quality" to if (ch.quality in listOf("SD", "HD", "FHD", "4K")) ch.quality else "HD",
    "country" to ch.country.take(80),
    "language" to ch.language.take(60),
    "sortOrder" to ch.sortOrder,
    "enabled" to ch.enabled,
    "maintenance" to ch.maintenance,
    "visible" to ch.visible,
    "pinned" to ch.pinned,
    "featured" to ch.featured,
    "catchUpEnabled" to ch.catchUpEnabled,
    "catchUpHours" to ch.catchUpHours,
    "serverId" to ch.serverId.take(128),
    "packageTier" to ch.packageTier.ifBlank { "FREE" }.take(40),
    "ageRating" to ch.ageRating.ifBlank { "ALL" }.take(20),
    "locked" to ch.locked,
    "healthStatus" to if (ch.healthStatus in listOf("ONLINE", "DEGRADED", "OFFLINE", "UNKNOWN")) ch.healthStatus else "ONLINE",
    "lastLatencyMs" to ch.lastLatencyMs,
    "lastError" to ch.lastError.take(400),
    "viewCount" to ch.viewCount,
    "scheduledPublishAtMs" to ch.scheduledPublishAtMs,
    "expiresAtMs" to ch.expiresAtMs,
  )

  private fun vodToMap(v: VodItem): Map<String, Any?> = mapOf(
    "title" to v.title.take(160),
    "localizedTitle" to v.localizedTitle.take(160),
    "type" to if (v.type in listOf("MOVIE", "SERIES", "DOCUMENTARY", "SHOW")) v.type else "MOVIE",
    "posterUrl" to v.posterUrl.take(1000),
    "backdropUrl" to v.backdropUrl.take(1000),
    "description" to v.description.take(2000),
    "localizedDescription" to v.localizedDescription.take(2000),
    "genre" to v.genre.ifBlank { "Drama" }.take(80),
    "releaseYear" to v.releaseYear,
    "durationMinutes" to v.durationMinutes,
    "rating" to v.rating,
    "ageRating" to v.ageRating.ifBlank { "PG" }.take(20),
    "cast" to v.cast.take(500),
    "director" to v.director.take(160),
    "streamUrl" to v.streamUrl.take(1000),
    "backupStreamUrl" to v.backupStreamUrl.take(1000),
    "trailerUrl" to v.trailerUrl.take(1000),
    "qualityOptions" to v.qualityOptions.take(6),
    "audioLanguages" to v.audioLanguages.take(10),
    "subtitleLanguages" to v.subtitleLanguages.take(10),
    "subtitleUrl" to v.subtitleUrl.take(1000),
    "collectionName" to v.collectionName.take(120),
    "featured" to v.featured,
    "trending" to v.trending,
    "topTenRank" to v.topTenRank,
    "published" to v.published,
    "locked" to v.locked,
    "serverId" to v.serverId.take(128),
    "packageTier" to v.packageTier.ifBlank { "FREE" }.take(40),
    "seasonCount" to v.seasonCount,
    "scheduledPublishAtMs" to v.scheduledPublishAtMs,
    "expiresAtMs" to v.expiresAtMs,
    "viewCount" to v.viewCount,
  )

  private fun newDocId(prefix: String): String =
    "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

  suspend fun saveChannel(channel: Channel, previousPrimaryUrl: String? = null): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = channel.id.ifBlank { newDocId("ch") }
    val path = "users/$uid/channels/$docId"
    return try {
      require(channel.name.isNotBlank()) { "Channel name is required" }
      require(channel.m3u8Url.isNotBlank() || channel.m3uUrl.isNotBlank()) { "Stream URL is required" }
      val history = if (!previousPrimaryUrl.isNullOrBlank() && previousPrimaryUrl != channel.m3u8Url) {
        (listOf(previousPrimaryUrl) + channel.previousUrls).distinct().take(10)
      } else {
        channel.previousUrls
      }
      val updatedChannel = channel.copy(previousUrls = history)
      val payload = channelToMap(updatedChannel).filterValues { it != null }.toMutableMap()
      if (channel.id.isBlank()) {
        payload["createdAt"] = FieldValue.serverTimestamp()
        payload["updatedAt"] = FieldValue.serverTimestamp()
        subCol(uid, "channels").document(docId).set(payload).await()
        logAudit(uid, "CHANNEL_CREATE", "${channel.channelNumber} ${channel.name}")
      } else {
        payload["updatedAt"] = FieldValue.serverTimestamp()
        subCol(uid, "channels").document(docId).update(payload).await()
        logAudit(uid, "CHANNEL_UPDATE", "${channel.channelNumber} ${channel.name}")
      }
      Result.success(docId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteChannel(channelId: String, channelName: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val path = "users/$uid/channels/$channelId"
    return try {
      require(channelId.isNotBlank()) { "Invalid channel ID" }
      subCol(uid, "channels").document(channelId).delete().await()
      logAudit(uid, "CHANNEL_DELETE", channelName)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun bulkUpdateChannels(
    channelIds: List<String>,
    enabled: Boolean? = null,
    categoryName: String? = null,
    deleteAll: Boolean = false,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val path = "users/$uid/channels"
    return try {
      if (channelIds.isEmpty()) return Result.success(Unit)
      val batch = db.batch()
      channelIds.forEach { id ->
        val ref = subCol(uid, "channels").document(id)
        if (deleteAll) {
          batch.delete(ref)
        } else {
          val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
          if (enabled != null) updates["enabled"] = enabled
          if (!categoryName.isNullOrBlank()) updates["categoryName"] = categoryName
          batch.update(ref, updates)
        }
      }
      batch.commit().await()
      logAudit(uid, "CHANNEL_BULK", "Updated ${channelIds.size} channels")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun testStreamHealth(channel: Channel): Result<Pair<String, Int>> = withContext(Dispatchers.IO) {
    val uid = auth.currentUser?.uid ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
    val url = channel.m3u8Url.ifBlank { channel.m3uUrl }
    if (!url.startsWith("http://") && !url.startsWith("https://")) {
      return@withContext Result.failure(IllegalArgumentException("Stream URL must start with http:// or https://"))
    }
    val start = System.currentTimeMillis()
    var status = "OFFLINE"
    var errMsg = ""
    try {
      val req = Request.Builder().url(url).get().build()
      NestBackendClientFactory.httpClient.newCall(req).execute().use { resp ->
        status = when {
          resp.isSuccessful -> "ONLINE"
          resp.code in 300..399 -> "DEGRADED"
          else -> {
            errMsg = "HTTP ${resp.code}"
            "OFFLINE"
          }
        }
      }
    } catch (e: Exception) {
      errMsg = e.localizedMessage ?: "Timeout"
      status = "OFFLINE"
    }
    val latency = (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
    try {
      if (channel.id.isNotBlank()) {
        subCol(uid, "channels").document(channel.id).update(
          mapOf(
            "healthStatus" to status,
            "lastLatencyMs" to latency,
            "lastError" to errMsg.take(400),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
    } catch (_: Exception) {
    }
    Result.success(status to latency)
  }

  suspend fun importM3uPlaylist(
    playlistName: String,
    sourceType: String,
    sourceUrl: String,
    rawM3uContent: String,
    existingUrls: Set<String>,
  ): Result<Pair<Int, Int>> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val plId = newDocId("pl")
    val path = "users/$uid/playlists/$plId"
    return try {
      val content = if (rawM3uContent.isNotBlank()) {
        rawM3uContent
      } else if (sourceUrl.startsWith("http")) {
        withContext(Dispatchers.IO) {
          val req = Request.Builder().url(sourceUrl).get().build()
          NestBackendClientFactory.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} fetching M3U")
            resp.body?.string().orEmpty()
          }
        }
      } else {
        ""
      }
      val entries = M3uAndXmltvParser.parseM3u(content, existingUrls)
      val nonDups = entries.filter { !it.isDuplicate }
      val dupCount = entries.count { it.isDuplicate }
      val batch = db.batch()
      nonDups.take(40).forEachIndexed { idx, entry ->
        val chId = newDocId("ch")
        val ch = Channel(
          name = entry.name,
          channelNumber = entry.channelNumber,
          logoUrl = entry.logoUrl,
          categoryName = entry.groupTitle,
          m3uUrl = sourceUrl,
          m3u8Url = entry.streamUrl,
          epgId = entry.epgId,
          quality = entry.quality,
          sortOrder = 100 + idx,
          catchUpEnabled = entry.catchUpHours > 0,
          catchUpHours = entry.catchUpHours,
          healthStatus = "UNKNOWN",
        )
        val chMap = channelToMap(ch).filterValues { it != null }.toMutableMap()
        chMap["createdAt"] = FieldValue.serverTimestamp()
        chMap["updatedAt"] = FieldValue.serverTimestamp()
        batch.set(subCol(uid, "channels").document(chId), chMap)
      }
      val plMap = mapOf(
        "name" to playlistName.ifBlank { "Imported M3U" }.take(120),
        "sourceType" to sourceType,
        "sourceUrl" to sourceUrl.take(1000),
        "channelCount" to nonDups.size,
        "duplicateCount" to dupCount,
        "autoSync" to true,
        "syncIntervalHours" to 12,
        "status" to "SYNCED",
        "lastError" to "",
        "lastSyncedAtMs" to System.currentTimeMillis(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      batch.set(subCol(uid, "playlists").document(plId), plMap)
      batch.commit().await()
      logAudit(uid, "M3U_IMPORT", "Imported ${nonDups.size} channels ($dupCount duplicates skipped)")
      Result.success(nonDups.size to dupCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun saveCategory(category: ChannelCategory): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = category.id.ifBlank { newDocId("cat") }
    return try {
      require(category.name.isNotBlank()) { "Category name required" }
      val data = mutableMapOf<String, Any>(
        "name" to category.name.take(80),
        "type" to if (category.type in listOf("LIVE", "VOD", "EPG")) category.type else "LIVE",
        "sortOrder" to category.sortOrder,
        "enabled" to category.enabled,
        "locked" to category.locked,
        "iconName" to category.iconName.take(60),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (category.id.isBlank()) {
        data["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "categories").document(docId).set(data).await()
      } else {
        subCol(uid, "categories").document(docId).update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/categories/$docId")
      Result.failure(e)
    }
  }

  suspend fun deleteCategory(categoryId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return try {
      subCol(uid, "categories").document(categoryId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$uid/categories/$categoryId")
      Result.failure(e)
    }
  }

  suspend fun saveVod(vod: VodItem): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = vod.id.ifBlank { newDocId("vod") }
    return try {
      require(vod.title.isNotBlank()) { "Title is required" }
      val payload = vodToMap(vod).filterValues { it != null }.toMutableMap()
      payload["updatedAt"] = FieldValue.serverTimestamp()
      if (vod.id.isBlank()) {
        payload["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "vod").document(docId).set(payload).await()
        logAudit(uid, "VOD_CREATE", vod.title)
      } else {
        subCol(uid, "vod").document(docId).update(payload).await()
        logAudit(uid, "VOD_UPDATE", vod.title)
      }
      Result.success(docId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/vod/$docId")
      Result.failure(e)
    }
  }

  suspend fun deleteVod(vodId: String, title: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return try {
      subCol(uid, "vod").document(vodId).delete().await()
      logAudit(uid, "VOD_DELETE", title)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$uid/vod/$vodId")
      Result.failure(e)
    }
  }

  suspend fun saveEpisode(ep: EpisodeItem): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = ep.id.ifBlank { newDocId("ep") }
    return try {
      require(ep.seriesId.isNotBlank() && ep.title.isNotBlank() && ep.streamUrl.isNotBlank()) {
        "Series, title, and stream URL required"
      }
      val data = mutableMapOf<String, Any>(
        "seriesId" to ep.seriesId.take(128),
        "seasonNumber" to ep.seasonNumber.coerceAtLeast(1),
        "episodeNumber" to ep.episodeNumber.coerceAtLeast(1),
        "title" to ep.title.take(160),
        "description" to ep.description.take(1000),
        "thumbnailUrl" to ep.thumbnailUrl.take(1000),
        "streamUrl" to ep.streamUrl.take(1000),
        "durationMinutes" to ep.durationMinutes,
        "audioLanguage" to ep.audioLanguage.take(60),
        "subtitleUrl" to ep.subtitleUrl.take(1000),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (ep.id.isBlank()) {
        data["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "episodes").document(docId).set(data).await()
      } else {
        subCol(uid, "episodes").document(docId).update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/episodes/$docId")
      Result.failure(e)
    }
  }

  suspend fun importXmltvEpg(xmlContent: String): Result<Int> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return try {
      val parsed = M3uAndXmltvParser.parseXmltv(xmlContent)
      val batch = db.batch()
      parsed.take(40).forEach { p ->
        val id = newDocId("epg")
        batch.set(subCol(uid, "epg").document(id), mapOf(
          "channelEpgId" to p.channelEpgId.take(128),
          "channelName" to p.channelName.take(120),
          "title" to p.title.take(200),
          "description" to p.description.take(1000),
          "category" to p.category.take(80),
          "startTimeMs" to p.startTimeMs,
          "endTimeMs" to p.endTimeMs,
          "catchUpAvailable" to p.catchUpAvailable,
          "timezoneOffset" to p.timezoneOffset,
          "sourceName" to p.sourceName,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ))
      }
      batch.commit().await()
      Result.success(parsed.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/epg")
      Result.failure(e)
    }
  }

  suspend fun saveEpgProgram(p: EpgProgram): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = p.id.ifBlank { newDocId("epg") }
    return try {
      val data = mutableMapOf<String, Any>(
        "channelEpgId" to p.channelEpgId.take(128),
        "channelName" to p.channelName.take(120),
        "title" to p.title.take(200),
        "description" to p.description.take(1000),
        "category" to p.category.take(80),
        "startTimeMs" to p.startTimeMs,
        "endTimeMs" to p.endTimeMs,
        "catchUpAvailable" to p.catchUpAvailable,
        "timezoneOffset" to p.timezoneOffset,
        "sourceName" to p.sourceName,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (p.id.isBlank()) {
        data["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "epg").document(docId).set(data).await()
      } else {
        subCol(uid, "epg").document(docId).update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/epg/$docId")
      Result.failure(e)
    }
  }

  suspend fun recordWatchProgress(
    profileId: String,
    contentId: String,
    contentType: String,
    title: String,
    subtitle: String,
    posterUrl: String,
    streamUrl: String,
    positionMs: Long,
    durationMs: Long,
    channelNumber: Int = 0,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = "${profileId.ifBlank { "default" }}_${contentId}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    return try {
      val ref = subCol(uid, "watch_history").document(docId)
      val exists = ref.get().await().exists()
      val data = mutableMapOf<String, Any>(
        "profileId" to profileId.take(128),
        "contentId" to contentId.take(128),
        "contentType" to if (contentType in listOf("LIVE", "MOVIE", "EPISODE")) contentType else "MOVIE",
        "title" to title.take(200),
        "subtitle" to subtitle.take(200),
        "posterUrl" to posterUrl.take(1000),
        "streamUrl" to streamUrl.take(1000),
        "positionMs" to positionMs,
        "durationMs" to durationMs,
        "channelNumber" to channelNumber,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!exists) {
        data["createdAt"] = FieldValue.serverTimestamp()
        ref.set(data).await()
      } else {
        ref.update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/watch_history/$docId")
      Result.failure(e)
    }
  }

  suspend fun toggleFavorite(
    profileId: String,
    itemId: String,
    itemType: String,
    title: String,
    imageUrl: String,
    existingFavId: String?,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = existingFavId ?: "${profileId.ifBlank { "default" }}_$itemId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    return try {
      val ref = subCol(uid, "favorites").document(docId)
      if (existingFavId != null) {
        ref.delete().await()
      } else {
        ref.set(
          mapOf(
            "profileId" to profileId.take(128),
            "itemId" to itemId.take(128),
            "itemType" to if (itemType in listOf("LIVE", "MOVIE", "SERIES")) itemType else "LIVE",
            "title" to title.take(200),
            "imageUrl" to imageUrl.take(1000),
            "pinnedOrder" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/favorites/$docId")
      Result.failure(e)
    }
  }

  suspend fun saveProfile(profile: UserProfile): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = profile.id.ifBlank { newDocId("prof") }
    return try {
      val data = mutableMapOf<String, Any>(
        "name" to profile.name.take(60),
        "avatarColorHex" to profile.avatarColorHex.take(16),
        "kidsProfile" to profile.kidsProfile,
        "maxAgeRating" to profile.maxAgeRating.take(20),
        "pinProtected" to profile.pinProtected,
        "preferredLanguage" to profile.preferredLanguage.take(20),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (profile.id.isBlank()) {
        data["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "profiles").document(docId).set(data).await()
      } else {
        subCol(uid, "profiles").document(docId).update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/profiles/$docId")
      Result.failure(e)
    }
  }

  suspend fun registerOrActivateDevice(deviceName: String, deviceType: String, activationCode: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = newDocId("dev")
    return try {
      subCol(uid, "devices").document(docId).set(
        mapOf(
          "deviceName" to deviceName.take(120),
          "deviceType" to deviceType,
          "activationCode" to activationCode.take(24),
          "activated" to true,
          "ipAddress" to "192.168.1.40",
          "appVersion" to "1.0.0",
          "lastActiveAtMs" to System.currentTimeMillis(),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/$uid/devices/$docId")
      Result.failure(e)
    }
  }

  suspend fun removeDevice(deviceId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return try {
      subCol(uid, "devices").document(deviceId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$uid/devices/$deviceId")
      Result.failure(e)
    }
  }

  suspend fun saveServer(server: MediaServer): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = server.id.ifBlank { newDocId("srv") }
    return try {
      val data = mutableMapOf<String, Any>(
        "name" to server.name.take(100),
        "baseUrl" to server.baseUrl.take(500),
        "region" to server.region.take(80),
        "priority" to server.priority,
        "backupServerId" to server.backupServerId.take(128),
        "status" to server.status,
        "maintenance" to server.maintenance,
        "latencyMs" to server.latencyMs,
        "uptimePercent" to server.uptimePercent,
        "storageUsedGb" to server.storageUsedGb,
        "storageTotalGb" to server.storageTotalGb,
        "activeStreams" to server.activeStreams,
        "maxStreams" to server.maxStreams,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (server.id.isBlank()) {
        data["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "servers").document(docId).set(data).await()
      } else {
        subCol(uid, "servers").document(docId).update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/servers/$docId")
      Result.failure(e)
    }
  }

  suspend fun saveHomepageSection(section: HomepageSection): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = section.id.ifBlank { newDocId("sec") }
    return try {
      val data = mutableMapOf<String, Any>(
        "title" to section.title.take(100),
        "sectionType" to section.sectionType,
        "categoryFilter" to section.categoryFilter.take(80),
        "sortOrder" to section.sortOrder,
        "enabled" to section.enabled,
        "backgroundHex" to section.backgroundHex.take(16),
        "bannerImageUrl" to section.bannerImageUrl.take(1000),
        "campaignSchedule" to section.campaignSchedule.take(120),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (section.id.isBlank()) {
        data["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "homepage_sections").document(docId).set(data).await()
      } else {
        subCol(uid, "homepage_sections").document(docId).update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/homepage_sections/$docId")
      Result.failure(e)
    }
  }

  suspend fun subscribeToPackage(
    pkg: SubscriptionPackage,
    coupon: CouponCode?,
    paymentMethod: String,
  ): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val subId = newDocId("sub")
    return try {
      val discount = when {
        coupon == null || !coupon.active -> 0.0
        coupon.discountType == "PERCENT" -> (pkg.priceUsd * (coupon.discountValue / 100.0)).coerceAtMost(pkg.priceUsd)
        else -> coupon.discountValue.coerceAtMost(pkg.priceUsd)
      }
      val finalAmount = (pkg.priceUsd - discount).coerceAtLeast(0.0)
      val startsAt = System.currentTimeMillis()
      val expiresAt = startsAt + pkg.durationDays.toLong() * 86400_000L
      val invoice = "INV-${(100000..999999).random()}"
      val batch = db.batch()
      batch.set(subCol(uid, "subscriptions").document(subId), mapOf(
        "packageId" to pkg.id.ifBlank { pkg.planCode },
        "packageName" to pkg.name,
        "amountUsd" to finalAmount,
        "discountUsd" to discount,
        "couponCode" to (coupon?.code ?: ""),
        "paymentMethod" to paymentMethod,
        "paymentStatus" to "PAID",
        "invoiceNumber" to invoice,
        "startsAtMs" to startsAt,
        "expiresAtMs" to expiresAt,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ))
      batch.update(userDoc(uid), mapOf(
        "subscriptionTier" to pkg.name,
        "subscriptionStatus" to "ACTIVE",
        "subscriptionExpiresAtMs" to expiresAt,
        "maxDevices" to pkg.maxDevices,
        "concurrentLimit" to pkg.concurrentStreams,
        "updatedAt" to FieldValue.serverTimestamp(),
      ))
      if (coupon != null && coupon.id.isNotBlank()) {
        batch.update(subCol(uid, "coupons").document(coupon.id), mapOf(
          "usedCount" to FieldValue.increment(1),
          "updatedAt" to FieldValue.serverTimestamp(),
        ))
      }
      batch.commit().await()
      logAudit(uid, "SUBSCRIPTION_PURCHASE", "${pkg.name} ($invoice)")
      Result.success(invoice)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/subscriptions/$subId")
      Result.failure(e)
    }
  }

  suspend fun savePackage(pkg: SubscriptionPackage): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = pkg.id.ifBlank { newDocId("pkg") }
    return try {
      val data = mutableMapOf<String, Any>(
        "name" to pkg.name.take(100),
        "durationDays" to pkg.durationDays.coerceAtLeast(1),
        "planCode" to pkg.planCode,
        "priceUsd" to pkg.priceUsd.coerceAtLeast(0.0),
        "maxDevices" to pkg.maxDevices,
        "concurrentStreams" to pkg.concurrentStreams,
        "includesVod" to pkg.includesVod,
        "includes4k" to pkg.includes4k,
        "includesCatchUp" to pkg.includesCatchUp,
        "active" to pkg.active,
        "description" to pkg.description.take(400),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (pkg.id.isBlank()) {
        data["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "packages").document(docId).set(data).await()
      } else {
        subCol(uid, "packages").document(docId).update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/packages/$docId")
      Result.failure(e)
    }
  }

  suspend fun saveCoupon(coupon: CouponCode): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = coupon.id.ifBlank { newDocId("cpn") }
    return try {
      val data = mutableMapOf<String, Any>(
        "code" to coupon.code.uppercase().take(40),
        "discountType" to coupon.discountType,
        "discountValue" to coupon.discountValue,
        "maxUses" to coupon.maxUses,
        "usedCount" to coupon.usedCount,
        "active" to coupon.active,
        "expiresAtMs" to coupon.expiresAtMs,
        "campaignName" to coupon.campaignName.take(120),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (coupon.id.isBlank()) {
        data["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "coupons").document(docId).set(data).await()
      } else {
        subCol(uid, "coupons").document(docId).update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/coupons/$docId")
      Result.failure(e)
    }
  }

  suspend fun saveResellerCustomer(customer: ResellerCustomer): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = customer.id.ifBlank { newDocId("rc") }
    return try {
      val data = mutableMapOf<String, Any>(
        "fullName" to customer.fullName.take(120),
        "email" to customer.email.take(200),
        "phone" to customer.phone.take(40),
        "packageName" to customer.packageName.take(100),
        "status" to customer.status,
        "commissionUsd" to customer.commissionUsd,
        "saleAmountUsd" to customer.saleAmountUsd,
        "expiresAtMs" to customer.expiresAtMs,
        "maxDevices" to customer.maxDevices,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (customer.id.isBlank()) {
        data["createdAt"] = FieldValue.serverTimestamp()
        subCol(uid, "reseller_customers").document(docId).set(data).await()
      } else {
        subCol(uid, "reseller_customers").document(docId).update(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid/reseller_customers/$docId")
      Result.failure(e)
    }
  }

  suspend fun sendNotification(title: String, body: String, type: String, targetGroup: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = newDocId("notif")
    return try {
      subCol(uid, "notifications").document(docId).set(
        mapOf(
          "title" to title.take(140),
          "body" to body.take(500),
          "type" to type,
          "targetGroup" to targetGroup.take(60),
          "scheduledAtMs" to System.currentTimeMillis(),
          "read" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/$uid/notifications/$docId")
      Result.failure(e)
    }
  }

  suspend fun createSupportTicket(subject: String, category: String, priority: String, message: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = newDocId("tkt")
    return try {
      subCol(uid, "support_tickets").document(docId).set(
        mapOf(
          "subject" to subject.take(160),
          "category" to category.take(60),
          "priority" to priority,
          "status" to "OPEN",
          "message" to message.take(2000),
          "adminReply" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/$uid/support_tickets/$docId")
      Result.failure(e)
    }
  }

  suspend fun replyToTicket(ticketId: String, status: String, reply: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return try {
      subCol(uid, "support_tickets").document(ticketId).update(
        mapOf(
          "status" to status,
          "adminReply" to reply.take(2000),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$uid/support_tickets/$ticketId")
      Result.failure(e)
    }
  }

  suspend fun updateUserSettings(
    preferredLanguage: String? = null,
    parentalPinHash: String? = null,
    backendApiUrl: String? = null,
    whiteLabelAppName: String? = null,
    whiteLabelAccentHex: String? = null,
    maintenanceMode: Boolean? = null,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return try {
      val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
      if (preferredLanguage != null) updates["preferredLanguage"] = preferredLanguage.take(20)
      if (parentalPinHash != null) updates["parentalPinHash"] = parentalPinHash.take(128)
      if (backendApiUrl != null) updates["backendApiUrl"] = backendApiUrl.take(500)
      if (whiteLabelAppName != null) updates["whiteLabelAppName"] = whiteLabelAppName.take(60)
      if (whiteLabelAccentHex != null) updates["whiteLabelAccentHex"] = whiteLabelAccentHex.take(16)
      if (maintenanceMode != null) updates["maintenanceMode"] = maintenanceMode
      userDoc(uid).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
      Result.failure(e)
    }
  }

  suspend fun syncWithNestBackend(baseUrl: String): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return try {
      val service = NestBackendClientFactory.create(baseUrl)
      val health = service.health()
      val remoteChannels = service.getChannels()
      remoteChannels.take(25).forEach { rc ->
        saveChannel(
          Channel(
            name = rc.name,
            channelNumber = rc.channelNumber,
            categoryName = rc.categoryName,
            m3uUrl = rc.m3uUrl,
            m3u8Url = rc.m3u8Url,
            backupUrls = rc.backupUrls,
            epgId = rc.epgId,
            quality = rc.quality,
            country = rc.country,
            language = rc.language,
            enabled = rc.enabled,
          )
        )
      }
      logAudit(uid, "BACKEND_SYNC", "Synced ${remoteChannels.size} channels from $baseUrl (${health.status})")
      Result.success("Connected (${health.service}): synced ${remoteChannels.size} channels")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private suspend fun logAudit(uid: String, action: String, target: String, severity: String = "INFO") {
    try {
      val email = auth.currentUser?.email ?: "viewer@vgo.ott"
      val id = newDocId("log")
      subCol(uid, "audit_logs").document(id).set(
        mapOf(
          "actorEmail" to email.take(200),
          "actorRole" to "ADMIN",
          "action" to action.take(200),
          "target" to target.take(200),
          "severity" to severity,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    } catch (_: Exception) {
    }
  }
}
