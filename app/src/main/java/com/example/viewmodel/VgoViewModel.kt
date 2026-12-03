package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.M3uAndXmltvParser
import com.example.data.VgoRepository
import com.example.model.AppLanguage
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
import com.example.model.PlayerTarget
import com.example.model.ResellerCustomer
import com.example.model.SubscriptionPackage
import com.example.model.SubscriptionRecord
import com.example.model.SupportTicket
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.model.UserProfile
import com.example.model.VodItem
import com.example.model.WatchHistoryItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VgoDashboardData(
  val account: UserAccount? = null,
  val channels: List<Channel> = emptyList(),
  val categories: List<ChannelCategory> = emptyList(),
  val playlists: List<M3uPlaylist> = emptyList(),
  val vodItems: List<VodItem> = emptyList(),
  val episodes: List<EpisodeItem> = emptyList(),
  val epgPrograms: List<EpgProgram> = emptyList(),
  val profiles: List<UserProfile> = emptyList(),
  val devices: List<DeviceRecord> = emptyList(),
  val watchHistory: List<WatchHistoryItem> = emptyList(),
  val favorites: List<FavoriteItem> = emptyList(),
  val servers: List<MediaServer> = emptyList(),
  val homepageSections: List<HomepageSection> = emptyList(),
  val packages: List<SubscriptionPackage> = emptyList(),
  val subscriptions: List<SubscriptionRecord> = emptyList(),
  val coupons: List<CouponCode> = emptyList(),
  val resellerCustomers: List<ResellerCustomer> = emptyList(),
  val notifications: List<AppNotification> = emptyList(),
  val tickets: List<SupportTicket> = emptyList(),
  val auditLogs: List<AuditLog> = emptyList(),
)

data class LocalizedLabels(
  val welcome: String,
  val liveTv: String,
  val movies: String,
  val tvShows: String,
  val epgGuide: String,
  val search: String,
  val account: String,
  val adminConsole: String,
  val watchNow: String,
  val continueWatching: String,
)

class VgoViewModel(
  private val repository: VgoRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _activeProfileId = MutableStateFlow("prof_main")
  val activeProfileId: StateFlow<String> = _activeProfileId.asStateFlow()

  private val _pinUnlocked = MutableStateFlow(false)
  val pinUnlocked: StateFlow<Boolean> = _pinUnlocked.asStateFlow()

  private val _activePlayerTarget = MutableStateFlow<PlayerTarget?>(null)
  val activePlayerTarget: StateFlow<PlayerTarget?> = _activePlayerTarget.asStateFlow()

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  private val _recentSearches = MutableStateFlow<List<String>>(listOf("Sports", "Chiso", "Nepali", "4K"))
  val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserAndSeedWorkspace(currentUserId)
        .onFailure { err ->
          _statusMessage.value = err.localizedMessage ?: "Failed to initialize workspace"
        }
    }
  }

  private fun <T> Flow<T>.unwrapFirestoreErrors(): Flow<T> = catch { error ->
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val rootError = firestoreError ?: error
    Log.w(TAG, "Stream error in VGO dashboard", rootError)
    throw rootError
  }

  private val coreCatalogFlow = combine(
    repository.observeUserAccount(currentUserId).unwrapFirestoreErrors(),
    repository.observeChannels(currentUserId).unwrapFirestoreErrors(),
    repository.observeCategories(currentUserId).unwrapFirestoreErrors(),
    repository.observeVod(currentUserId).unwrapFirestoreErrors(),
    repository.observeEpisodes(currentUserId).unwrapFirestoreErrors(),
  ) { account, channels, categories, vod, episodes ->
    CoreCatalogBundle(account, channels, categories, vod, episodes)
  }

  private val guideAndPrefsFlow = combine(
    repository.observeEpg(currentUserId).unwrapFirestoreErrors(),
    repository.observeProfiles(currentUserId).unwrapFirestoreErrors(),
    repository.observeDevices(currentUserId).unwrapFirestoreErrors(),
    repository.observeWatchHistory(currentUserId).unwrapFirestoreErrors(),
    repository.observeFavorites(currentUserId).unwrapFirestoreErrors(),
  ) { epg, profiles, devices, history, favorites ->
    GuideAndPrefsBundle(epg, profiles, devices, history, favorites)
  }

  private val adminInfraFlow = combine(
    repository.observePlaylists(currentUserId).unwrapFirestoreErrors(),
    repository.observeServers(currentUserId).unwrapFirestoreErrors(),
    repository.observeHomepageSections(currentUserId).unwrapFirestoreErrors(),
    repository.observeNotifications(currentUserId).unwrapFirestoreErrors(),
    repository.observeTickets(currentUserId).unwrapFirestoreErrors(),
  ) { playlists, servers, sections, notifications, tickets ->
    AdminInfraBundle(playlists, servers, sections, notifications, tickets)
  }

  private val billingAndLogsFlow = combine(
    repository.observePackages(currentUserId).unwrapFirestoreErrors(),
    repository.observeSubscriptions(currentUserId).unwrapFirestoreErrors(),
    repository.observeCoupons(currentUserId).unwrapFirestoreErrors(),
    repository.observeResellerCustomers(currentUserId).unwrapFirestoreErrors(),
    repository.observeAuditLogs(currentUserId).unwrapFirestoreErrors(),
  ) { packages, subscriptions, coupons, resellerCustomers, logs ->
    BillingAndLogsBundle(packages, subscriptions, coupons, resellerCustomers, logs)
  }

  val dashboardState: StateFlow<UiState<VgoDashboardData>> = combine(
    coreCatalogFlow,
    guideAndPrefsFlow,
    adminInfraFlow,
    billingAndLogsFlow,
  ) { core, guide, infra, billing ->
    VgoDashboardData(
      account = core.account,
      channels = core.channels.sortedWith(compareBy<Channel> { !it.pinned }.thenBy { it.sortOrder }.thenBy { it.channelNumber }),
      categories = core.categories.sortedBy { it.sortOrder },
      playlists = infra.playlists,
      vodItems = core.vod.sortedWith(compareBy<VodItem> { it.topTenRank == 0 }.thenBy { it.topTenRank }.thenByDescending { it.rating }),
      episodes = core.episodes.sortedWith(compareBy<EpisodeItem> { it.seasonNumber }.thenBy { it.episodeNumber }),
      epgPrograms = guide.epg.sortedBy { it.startTimeMs },
      profiles = guide.profiles,
      devices = guide.devices.sortedByDescending { it.lastActiveAtMs },
      watchHistory = guide.history.sortedByDescending { it.updatedAt?.seconds ?: 0L },
      favorites = guide.favorites,
      servers = infra.servers.sortedBy { it.priority },
      homepageSections = infra.sections.sortedBy { it.sortOrder },
      packages = billing.packages.sortedBy { it.durationDays },
      subscriptions = billing.subscriptions.sortedByDescending { it.startsAtMs },
      coupons = billing.coupons,
      resellerCustomers = billing.resellerCustomers,
      notifications = infra.notifications.sortedByDescending { it.scheduledAtMs },
      tickets = infra.tickets,
      auditLogs = billing.logs.sortedByDescending { it.createdAt?.seconds ?: 0L },
    )
  }
    .map<VgoDashboardData, UiState<VgoDashboardData>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val root = firestoreError ?: error
      emit(UiState.Error(root.localizedMessage ?: "Failed to sync VGO catalog"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = UiState.Loading,
    )

  fun labelsFor(languageCode: String?): LocalizedLabels = when (AppLanguage.fromCode(languageCode)) {
    AppLanguage.NE -> LocalizedLabels("स्वागत छ", "लाइभ टिभी", "चलचित्र", "शृङ्खला", "कार्यक्रम तालिका", "खोज्नुहोस्", "खाता", "एडमिन", "अहिले हेर्नुहोस्", "हेर्न जारी राख्नुहोस्")
    AppLanguage.HI -> LocalizedLabels("स्वागत है", "लाइव टीवी", "फ़िल्में", "वेब सीरीज़", "टीवी गाइड", "खोजें", "खाता", "एडमिन", "अभी देखें", "देखना जारी रखें")
    AppLanguage.BN -> LocalizedLabels("স্বাগতম", "লাইভ টিভি", "সিনেমা", "সিরিজ", "টিভি গাইড", "অনুসন্ধান", "অ্যাকাউন্ট", "অ্যাডমিন", "এখন দেখুন", "দেখা চালিয়ে যান")
    AppLanguage.AR -> LocalizedLabels("مرحباً", "البث المباشر", "أفلام", "مسلسلات", "دليل البرامج", "بحث", "الحساب", "الإدارة", "شاهد الآن", "متابعة المشاهدة")
    AppLanguage.EN -> LocalizedLabels("Welcome", "Live TV", "Movies", "TV Shows", "EPG Guide", "Search", "Account", "Admin", "Watch Now", "Continue Watching")
  }

  fun clearMessage() {
    _statusMessage.value = null
  }

  fun selectProfile(profile: UserProfile) {
    _activeProfileId.value = profile.id.ifBlank { "prof_main" }
    _pinUnlocked.value = !profile.kidsProfile
    _statusMessage.value = "Switched profile to ${profile.name}"
  }

  fun verifyParentalPin(enteredPin: String, expectedPin: String): Boolean {
    val ok = enteredPin == expectedPin.ifBlank { "1234" }
    if (ok) {
      _pinUnlocked.value = true
      _statusMessage.value = "Parental controls unlocked"
    } else {
      _statusMessage.value = "Incorrect Parental PIN"
    }
    return ok
  }

  fun lockParentalControls() {
    _pinUnlocked.value = false
  }

  fun addRecentSearch(query: String) {
    val q = query.trim()
    if (q.length >= 2) {
      _recentSearches.value = (listOf(q) + _recentSearches.value).distinct().take(8)
    }
  }

  fun playChannel(channel: Channel) {
    val primary = channel.m3u8Url.ifBlank { channel.m3uUrl }
    _activePlayerTarget.value = PlayerTarget(
      id = channel.id,
      title = "${channel.channelNumber} ${channel.name}",
      subtitle = "${channel.categoryName} • ${channel.quality} • ${channel.language}",
      primaryUrl = primary,
      backupUrls = channel.backupUrls,
      contentType = "LIVE",
      posterUrl = channel.logoUrl,
      channelNumber = channel.channelNumber,
      qualityLabel = channel.quality,
    )
    saveWatchProgress(
      contentId = channel.id,
      contentType = "LIVE",
      title = channel.name,
      subtitle = channel.categoryName,
      posterUrl = channel.logoUrl,
      streamUrl = primary,
      positionMs = 0L,
      durationMs = 0L,
      channelNumber = channel.channelNumber,
    )
  }

  fun playCatchUpProgram(program: EpgProgram, channel: Channel?) {
    val stream = channel?.m3u8Url?.ifBlank { channel.m3uUrl }
      ?: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
    _activePlayerTarget.value = PlayerTarget(
      id = program.id,
      title = "${program.title} (Catch-Up Replay)",
      subtitle = "${program.channelName} • ${program.category}",
      primaryUrl = stream,
      backupUrls = channel?.backupUrls ?: emptyList(),
      contentType = "LIVE",
      isCatchUp = true,
      channelNumber = channel?.channelNumber ?: 0,
      qualityLabel = channel?.quality ?: "HD",
    )
  }

  fun playVod(vod: VodItem, resumePositionMs: Long = 0L) {
    _activePlayerTarget.value = PlayerTarget(
      id = vod.id,
      title = vod.title,
      subtitle = "${vod.genre} • ${vod.releaseYear} • ${vod.ageRating}",
      primaryUrl = vod.streamUrl,
      backupUrls = listOfNotNull(vod.backupStreamUrl.takeIf { it.isNotBlank() }),
      contentType = "MOVIE",
      posterUrl = vod.posterUrl,
      resumePositionMs = resumePositionMs,
      qualityLabel = vod.qualityOptions.lastOrNull() ?: "HD",
      subtitleUrl = vod.subtitleUrl,
    )
  }

  fun playEpisode(series: VodItem, ep: EpisodeItem) {
    _activePlayerTarget.value = PlayerTarget(
      id = ep.id,
      title = "${series.title} • S${ep.seasonNumber}E${ep.episodeNumber}: ${ep.title}",
      subtitle = "${ep.durationMinutes}m • ${ep.audioLanguage}",
      primaryUrl = ep.streamUrl,
      backupUrls = listOfNotNull(series.backupStreamUrl.takeIf { it.isNotBlank() }),
      contentType = "EPISODE",
      posterUrl = ep.thumbnailUrl.ifBlank { series.posterUrl },
      qualityLabel = series.qualityOptions.lastOrNull() ?: "HD",
      subtitleUrl = ep.subtitleUrl,
    )
  }

  fun closePlayer() {
    _activePlayerTarget.value = null
  }

  fun saveWatchProgress(
    contentId: String,
    contentType: String,
    title: String,
    subtitle: String,
    posterUrl: String,
    streamUrl: String,
    positionMs: Long,
    durationMs: Long,
    channelNumber: Int = 0,
  ) {
    viewModelScope.launch {
      repository.recordWatchProgress(
        profileId = _activeProfileId.value,
        contentId = contentId,
        contentType = contentType,
        title = title,
        subtitle = subtitle,
        posterUrl = posterUrl,
        streamUrl = streamUrl,
        positionMs = positionMs,
        durationMs = durationMs,
        channelNumber = channelNumber,
      )
    }
  }

  fun toggleFavorite(itemId: String, itemType: String, title: String, imageUrl: String, currentFavs: List<FavoriteItem>) {
    val existing = currentFavs.firstOrNull { it.itemId == itemId && (it.profileId == _activeProfileId.value || it.profileId.isBlank()) }
    viewModelScope.launch {
      repository.toggleFavorite(_activeProfileId.value, itemId, itemType, title, imageUrl, existing?.id)
        .onSuccess {
          _statusMessage.value = if (existing != null) "Removed from favorites" else "Added $title to favorites"
        }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Favorite update failed" }
    }
  }

  fun saveChannel(channel: Channel, previousPrimaryUrl: String? = null) {
    viewModelScope.launch {
      repository.saveChannel(channel, previousPrimaryUrl)
        .onSuccess { _statusMessage.value = "Channel '${channel.name}' saved" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save channel" }
    }
  }

  fun restoreChannelUrl(channel: Channel, urlToRestore: String) {
    saveChannel(channel.copy(m3u8Url = urlToRestore), previousPrimaryUrl = channel.m3u8Url)
  }

  fun deleteChannel(channel: Channel) {
    viewModelScope.launch {
      repository.deleteChannel(channel.id, channel.name)
        .onSuccess { _statusMessage.value = "Deleted '${channel.name}'" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
    }
  }

  fun bulkChannelAction(ids: List<String>, enabled: Boolean? = null, categoryName: String? = null, deleteAll: Boolean = false) {
    viewModelScope.launch {
      repository.bulkUpdateChannels(ids, enabled, categoryName, deleteAll)
        .onSuccess { _statusMessage.value = "Bulk updated ${ids.size} channels" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Bulk action failed" }
    }
  }

  fun testChannelStream(channel: Channel) {
    viewModelScope.launch {
      _statusMessage.value = "Probing ${channel.name}..."
      repository.testStreamHealth(channel)
        .onSuccess { (status, latency) ->
          _statusMessage.value = "${channel.name}: $status (${latency}ms)"
        }
        .onFailure { _statusMessage.value = "Stream probe failed: ${it.localizedMessage}" }
    }
  }

  fun importM3u(name: String, sourceType: String, sourceUrl: String, rawText: String, existingChannels: List<Channel>) {
    viewModelScope.launch {
      val existingUrls = existingChannels.flatMap { listOf(it.m3u8Url, it.m3uUrl) }.filter { it.isNotBlank() }.toSet()
      repository.importM3uPlaylist(name, sourceType, sourceUrl, rawText, existingUrls)
        .onSuccess { (added, dups) ->
          _statusMessage.value = "Imported $added channels ($dups duplicates skipped)"
        }
        .onFailure { _statusMessage.value = "M3U import failed: ${it.localizedMessage}" }
    }
  }

  fun exportM3uText(channels: List<Channel>): String = M3uAndXmltvParser.exportChannelsToM3u(channels)

  fun saveCategory(category: ChannelCategory) {
    viewModelScope.launch {
      repository.saveCategory(category)
        .onSuccess { _statusMessage.value = "Category '${category.name}' saved" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Category save failed" }
    }
  }

  fun deleteCategory(categoryId: String) {
    viewModelScope.launch {
      repository.deleteCategory(categoryId)
        .onSuccess { _statusMessage.value = "Category deleted" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
    }
  }

  fun saveVod(vod: VodItem) {
    viewModelScope.launch {
      repository.saveVod(vod)
        .onSuccess { _statusMessage.value = "Saved '${vod.title}'" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "VOD save failed" }
    }
  }

  fun deleteVod(vod: VodItem) {
    viewModelScope.launch {
      repository.deleteVod(vod.id, vod.title)
        .onSuccess { _statusMessage.value = "Removed '${vod.title}'" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "VOD delete failed" }
    }
  }

  fun saveEpisode(ep: EpisodeItem) {
    viewModelScope.launch {
      repository.saveEpisode(ep)
        .onSuccess { _statusMessage.value = "Episode S${ep.seasonNumber}E${ep.episodeNumber} saved" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Episode save failed" }
    }
  }

  fun importXmltv(xmlText: String) {
    viewModelScope.launch {
      repository.importXmltvEpg(xmlText)
        .onSuccess { count -> _statusMessage.value = "Imported $count EPG programs" }
        .onFailure { _statusMessage.value = "XMLTV parse error: ${it.localizedMessage}" }
    }
  }

  fun saveEpgProgram(p: EpgProgram) {
    viewModelScope.launch {
      repository.saveEpgProgram(p)
        .onSuccess { _statusMessage.value = "EPG slot saved" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "EPG save failed" }
    }
  }

  fun saveProfile(profile: UserProfile) {
    viewModelScope.launch {
      repository.saveProfile(profile)
        .onSuccess { _statusMessage.value = "Profile '${profile.name}' saved" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Profile save failed" }
    }
  }

  fun registerDevice(name: String, type: String, code: String) {
    viewModelScope.launch {
      repository.registerOrActivateDevice(name, type, code)
        .onSuccess { _statusMessage.value = "Device paired with code $code" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Device pairing failed" }
    }
  }

  fun removeDevice(deviceId: String) {
    viewModelScope.launch {
      repository.removeDevice(deviceId)
        .onSuccess { _statusMessage.value = "Device removed" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Device removal failed" }
    }
  }

  fun saveServer(server: MediaServer) {
    viewModelScope.launch {
      repository.saveServer(server)
        .onSuccess { _statusMessage.value = "Media server '${server.name}' updated" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Server update failed" }
    }
  }

  fun saveHomepageSection(section: HomepageSection) {
    viewModelScope.launch {
      repository.saveHomepageSection(section)
        .onSuccess { _statusMessage.value = "Homepage section '${section.title}' updated" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Section update failed" }
    }
  }

  fun purchaseSubscription(pkg: SubscriptionPackage, coupon: CouponCode?, paymentMethod: String) {
    viewModelScope.launch {
      repository.subscribeToPackage(pkg, coupon, paymentMethod)
        .onSuccess { inv -> _statusMessage.value = "Activated ${pkg.name} • Invoice $inv" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Payment failed" }
    }
  }

  fun savePackage(pkg: SubscriptionPackage) {
    viewModelScope.launch {
      repository.savePackage(pkg)
        .onSuccess { _statusMessage.value = "Package '${pkg.name}' saved" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Package save failed" }
    }
  }

  fun saveCoupon(coupon: CouponCode) {
    viewModelScope.launch {
      repository.saveCoupon(coupon)
        .onSuccess { _statusMessage.value = "Coupon ${coupon.code.uppercase()} saved" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Coupon save failed" }
    }
  }

  fun saveResellerCustomer(customer: ResellerCustomer) {
    viewModelScope.launch {
      repository.saveResellerCustomer(customer)
        .onSuccess { _statusMessage.value = "Customer '${customer.fullName}' saved" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Customer save failed" }
    }
  }

  fun broadcastNotification(title: String, body: String, type: String, targetGroup: String) {
    viewModelScope.launch {
      repository.sendNotification(title, body, type, targetGroup)
        .onSuccess { _statusMessage.value = "Notification sent to $targetGroup" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Broadcast failed" }
    }
  }

  fun submitSupportTicket(subject: String, category: String, priority: String, message: String) {
    viewModelScope.launch {
      repository.createSupportTicket(subject, category, priority, message)
        .onSuccess { _statusMessage.value = "Support ticket created" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Ticket creation failed" }
    }
  }

  fun replyToTicket(ticketId: String, status: String, reply: String) {
    viewModelScope.launch {
      repository.replyToTicket(ticketId, status, reply)
        .onSuccess { _statusMessage.value = "Ticket updated" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Ticket update failed" }
    }
  }

  fun updateSettings(
    preferredLanguage: String? = null,
    parentalPinHash: String? = null,
    backendApiUrl: String? = null,
    whiteLabelAppName: String? = null,
    whiteLabelAccentHex: String? = null,
    maintenanceMode: Boolean? = null,
  ) {
    viewModelScope.launch {
      repository.updateUserSettings(
        preferredLanguage = preferredLanguage,
        parentalPinHash = parentalPinHash,
        backendApiUrl = backendApiUrl,
        whiteLabelAppName = whiteLabelAppName,
        whiteLabelAccentHex = whiteLabelAccentHex,
        maintenanceMode = maintenanceMode,
      )
        .onSuccess { _statusMessage.value = "Settings saved" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save settings" }
    }
  }

  fun syncBackendApi(url: String) {
    viewModelScope.launch {
      _statusMessage.value = "Connecting to $url..."
      repository.syncWithNestBackend(url)
        .onSuccess { msg -> _statusMessage.value = msg }
        .onFailure { _statusMessage.value = "Backend sync error: ${it.localizedMessage}" }
    }
  }

  private data class CoreCatalogBundle(
    val account: UserAccount?,
    val channels: List<Channel>,
    val categories: List<ChannelCategory>,
    val vod: List<VodItem>,
    val episodes: List<EpisodeItem>,
  )

  private data class GuideAndPrefsBundle(
    val epg: List<EpgProgram>,
    val profiles: List<UserProfile>,
    val devices: List<DeviceRecord>,
    val history: List<WatchHistoryItem>,
    val favorites: List<FavoriteItem>,
  )

  private data class AdminInfraBundle(
    val playlists: List<M3uPlaylist>,
    val servers: List<MediaServer>,
    val sections: List<HomepageSection>,
    val notifications: List<AppNotification>,
    val tickets: List<SupportTicket>,
  )

  private data class BillingAndLogsBundle(
    val packages: List<SubscriptionPackage>,
    val subscriptions: List<SubscriptionRecord>,
    val coupons: List<CouponCode>,
    val resellerCustomers: List<ResellerCustomer>,
    val logs: List<AuditLog>,
  )

  private companion object {
    const val TAG = "VgoViewModel"
  }
}
