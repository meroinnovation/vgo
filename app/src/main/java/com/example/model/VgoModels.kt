package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val code: String, val nativeName: String) {
  EN("en", "English"),
  NE("ne", "नेपाली"),
  HI("hi", "हिन्दी"),
  BN("bn", "বাংলা"),
  AR("ar", "العربية");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
  }
}

enum class AdminRole(val label: String, val permissions: List<String>) {
  SUPER_ADMIN("Super Admin", listOf("ALL")),
  ADMIN("Administrator", listOf("CHANNELS", "VOD", "EPG", "USERS", "PACKAGES", "SERVERS", "HOMEPAGE")),
  CHANNEL_MANAGER("Channel Manager", listOf("CHANNELS", "M3U", "EPG", "MONITORING")),
  VOD_MANAGER("VOD Manager", listOf("VOD", "SERIES", "HOMEPAGE")),
  CONTENT_MANAGER("Content Manager", listOf("CHANNELS", "VOD", "EPG", "HOMEPAGE")),
  FINANCE_MANAGER("Finance Manager", listOf("PACKAGES", "PAYMENTS", "COUPONS", "ANALYTICS")),
  SUPPORT("Customer Support", listOf("TICKETS", "USERS", "NOTIFICATIONS")),
  RESELLER("Reseller", listOf("RESELLER_CRM", "PACKAGES")),
  SUBSCRIBER("Subscriber", listOf("WATCH"))
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val role: String = "SUBSCRIBER",
  val subscriptionTier: String = "Free Trial",
  val subscriptionStatus: String = "ACTIVE",
  val subscriptionExpiresAtMs: Long = 0L,
  val maxDevices: Int = 4,
  val concurrentLimit: Int = 2,
  val parentalPinHash: String = "1234",
  val preferredLanguage: String = "en",
  val blocked: Boolean = false,
  val backendApiUrl: String = "",
  val whiteLabelAppName: String = "VGO",
  val whiteLabelAccentHex: String = "#F25430",
  val maintenanceMode: Boolean = false,
  val seeded: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Channel(
  @DocumentId val id: String = "",
  val name: String = "",
  val channelNumber: Int = 1,
  val logoUrl: String = "",
  val bannerUrl: String = "",
  val description: String = "",
  val categoryId: String = "",
  val categoryName: String = "General",
  val m3uUrl: String = "",
  val m3u8Url: String = "",
  val backupUrls: List<String> = emptyList(),
  val previousUrls: List<String> = emptyList(),
  val epgId: String = "",
  val quality: String = "HD",
  val country: String = "Nepal",
  val language: String = "Nepali",
  val sortOrder: Int = 0,
  val enabled: Boolean = true,
  val maintenance: Boolean = false,
  val visible: Boolean = true,
  val pinned: Boolean = false,
  val featured: Boolean = false,
  val catchUpEnabled: Boolean = false,
  val catchUpHours: Int = 24,
  val serverId: String = "",
  val packageTier: String = "FREE",
  val ageRating: String = "ALL",
  val locked: Boolean = false,
  val healthStatus: String = "ONLINE",
  val lastLatencyMs: Int = 42,
  val lastError: String = "",
  val viewCount: Int = 0,
  val scheduledPublishAtMs: Long = 0L,
  val expiresAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChannelCategory(
  @DocumentId val id: String = "",
  val name: String = "",
  val type: String = "LIVE",
  val sortOrder: Int = 0,
  val enabled: Boolean = true,
  val locked: Boolean = false,
  val iconName: String = "tv",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class M3uPlaylist(
  @DocumentId val id: String = "",
  val name: String = "",
  val sourceType: String = "URL",
  val sourceUrl: String = "",
  val channelCount: Int = 0,
  val duplicateCount: Int = 0,
  val autoSync: Boolean = true,
  val syncIntervalHours: Int = 12,
  val status: String = "SYNCED",
  val lastError: String = "",
  val lastSyncedAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VodItem(
  @DocumentId val id: String = "",
  val title: String = "",
  val localizedTitle: String = "",
  val type: String = "MOVIE",
  val posterUrl: String = "",
  val backdropUrl: String = "",
  val description: String = "",
  val localizedDescription: String = "",
  val genre: String = "Drama",
  val releaseYear: Int = 2024,
  val durationMinutes: Int = 120,
  val rating: Double = 8.2,
  val ageRating: String = "PG",
  val cast: String = "",
  val director: String = "",
  val streamUrl: String = "",
  val backupStreamUrl: String = "",
  val trailerUrl: String = "",
  val qualityOptions: List<String> = listOf("HD", "FHD"),
  val audioLanguages: List<String> = listOf("Nepali", "English"),
  val subtitleLanguages: List<String> = listOf("English", "Nepali"),
  val subtitleUrl: String = "",
  val collectionName: String = "VGO Originals",
  val featured: Boolean = false,
  val trending: Boolean = false,
  val topTenRank: Int = 0,
  val published: Boolean = true,
  val locked: Boolean = false,
  val serverId: String = "",
  val packageTier: String = "FREE",
  val seasonCount: Int = 1,
  val scheduledPublishAtMs: Long = 0L,
  val expiresAtMs: Long = 0L,
  val viewCount: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EpisodeItem(
  @DocumentId val id: String = "",
  val seriesId: String = "",
  val seasonNumber: Int = 1,
  val episodeNumber: Int = 1,
  val title: String = "",
  val description: String = "",
  val thumbnailUrl: String = "",
  val streamUrl: String = "",
  val durationMinutes: Int = 45,
  val audioLanguage: String = "English",
  val subtitleUrl: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EpgProgram(
  @DocumentId val id: String = "",
  val channelEpgId: String = "",
  val channelName: String = "",
  val title: String = "",
  val description: String = "",
  val category: String = "General",
  val startTimeMs: Long = 0L,
  val endTimeMs: Long = 0L,
  val catchUpAvailable: Boolean = false,
  val timezoneOffset: String = "+05:45",
  val sourceName: String = "XMLTV-Main",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val name: String = "Main Viewer",
  val avatarColorHex: String = "#F25430",
  val kidsProfile: Boolean = false,
  val maxAgeRating: String = "18+",
  val pinProtected: Boolean = false,
  val preferredLanguage: String = "en",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeviceRecord(
  @DocumentId val id: String = "",
  val deviceName: String = "",
  val deviceType: String = "ANDROID_TV",
  val activationCode: String = "",
  val activated: Boolean = true,
  val ipAddress: String = "",
  val appVersion: String = "1.0.0",
  val lastActiveAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryItem(
  @DocumentId val id: String = "",
  val profileId: String = "",
  val contentId: String = "",
  val contentType: String = "MOVIE",
  val title: String = "",
  val subtitle: String = "",
  val posterUrl: String = "",
  val streamUrl: String = "",
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val channelNumber: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
  @DocumentId val id: String = "",
  val profileId: String = "",
  val itemId: String = "",
  val itemType: String = "LIVE",
  val title: String = "",
  val imageUrl: String = "",
  val pinnedOrder: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MediaServer(
  @DocumentId val id: String = "",
  val name: String = "",
  val baseUrl: String = "",
  val region: String = "Asia-South",
  val priority: Int = 1,
  val backupServerId: String = "",
  val status: String = "ONLINE",
  val maintenance: Boolean = false,
  val latencyMs: Int = 25,
  val uptimePercent: Double = 99.95,
  val storageUsedGb: Double = 320.0,
  val storageTotalGb: Double = 1000.0,
  val activeStreams: Int = 128,
  val maxStreams: Int = 2000,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HomepageSection(
  @DocumentId val id: String = "",
  val title: String = "",
  val sectionType: String = "VOD_MOVIES",
  val categoryFilter: String = "",
  val sortOrder: Int = 0,
  val enabled: Boolean = true,
  val backgroundHex: String = "#0B1628",
  val bannerImageUrl: String = "",
  val campaignSchedule: String = "Always On",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubscriptionPackage(
  @DocumentId val id: String = "",
  val name: String = "",
  val durationDays: Int = 30,
  val planCode: String = "MONTHLY",
  val priceUsd: Double = 9.99,
  val maxDevices: Int = 4,
  val concurrentStreams: Int = 2,
  val includesVod: Boolean = true,
  val includes4k: Boolean = true,
  val includesCatchUp: Boolean = true,
  val active: Boolean = true,
  val description: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
  @DocumentId val id: String = "",
  val packageId: String = "",
  val packageName: String = "",
  val amountUsd: Double = 0.0,
  val discountUsd: Double = 0.0,
  val couponCode: String = "",
  val paymentMethod: String = "STRIPE_CARD",
  val paymentStatus: String = "PAID",
  val invoiceNumber: String = "",
  val startsAtMs: Long = 0L,
  val expiresAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CouponCode(
  @DocumentId val id: String = "",
  val code: String = "",
  val discountType: String = "PERCENT",
  val discountValue: Double = 20.0,
  val maxUses: Int = 100,
  val usedCount: Int = 0,
  val active: Boolean = true,
  val expiresAtMs: Long = 0L,
  val campaignName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ResellerCustomer(
  @DocumentId val id: String = "",
  val fullName: String = "",
  val email: String = "",
  val phone: String = "",
  val packageName: String = "",
  val status: String = "ACTIVE",
  val commissionUsd: Double = 2.5,
  val saleAmountUsd: Double = 9.99,
  val expiresAtMs: Long = 0L,
  val maxDevices: Int = 3,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
  @DocumentId val id: String = "",
  val title: String = "",
  val body: String = "",
  val type: String = "BROADCAST",
  val targetGroup: String = "ALL",
  val scheduledAtMs: Long = 0L,
  val read: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
  @DocumentId val id: String = "",
  val subject: String = "",
  val category: String = "Streaming",
  val priority: String = "MEDIUM",
  val status: String = "OPEN",
  val message: String = "",
  val adminReply: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
  @DocumentId val id: String = "",
  val actorEmail: String = "",
  val actorRole: String = "ADMIN",
  val action: String = "",
  val target: String = "",
  val severity: String = "INFO",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class PlayerTarget(
  val id: String,
  val title: String,
  val subtitle: String,
  val primaryUrl: String,
  val backupUrls: List<String> = emptyList(),
  val contentType: String = "LIVE",
  val posterUrl: String = "",
  val resumePositionMs: Long = 0L,
  val channelNumber: Int = 0,
  val qualityLabel: String = "HD",
  val subtitleUrl: String = "",
  val isCatchUp: Boolean = false,
)
