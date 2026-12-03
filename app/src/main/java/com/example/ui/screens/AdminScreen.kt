package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.CouponCode
import com.example.model.EpisodeItem
import com.example.model.EpgProgram
import com.example.model.HomepageSection
import com.example.model.MediaServer
import com.example.model.ResellerCustomer
import com.example.model.SubscriptionPackage
import com.example.model.VodItem
import com.example.ui.components.StatPillCard
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoEmeraldLive
import com.example.ui.theme.VgoObsidian
import com.example.ui.theme.VgoSurface
import com.example.ui.theme.VgoTextSecondary
import com.example.viewmodel.VgoDashboardData
import com.example.viewmodel.VgoViewModel
import java.util.Locale

private enum class AdminSectionTab(val label: String) {
  OVERVIEW("Overview & Logs"),
  CHANNELS("Live Channels"),
  M3U("M3U Manager"),
  VOD("VOD & Series"),
  CATEGORIES_EPG("Categories & EPG"),
  HOMEPAGE("Homepage & Brand"),
  SERVERS("Servers & Health"),
  BILLING_RESELLER("Plans & Resellers"),
  COMMS_BACKEND("Comms & Backend"),
}

@Composable
fun AdminScreen(
  data: VgoDashboardData,
  viewModel: VgoViewModel,
) {
  var selectedTab by remember { mutableStateOf(AdminSectionTab.OVERVIEW) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(VgoObsidian),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item(key = "admin_header") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("VGO Enterprise Admin & Reseller Console", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text(
          "Real-time Firestore sync + NestJS/PostgreSQL backend controls. Edit individual channel URLs without affecting other channels.",
          style = MaterialTheme.typography.bodyMedium,
          color = VgoTextSecondary,
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(AdminSectionTab.entries) { tab ->
            FilterChip(
              selected = selectedTab == tab,
              onClick = { selectedTab = tab },
              label = { Text(tab.label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = VgoCoralPrimary,
                selectedLabelColor = Color.White,
              ),
              modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}"),
            )
          }
        }
      }
    }

    when (selectedTab) {
      AdminSectionTab.OVERVIEW -> {
        item(key = "kpi_row_1") {
          val activeChannels = data.channels.count { it.enabled }
          val onlineServers = data.servers.count { it.status == "ONLINE" }
          val movieCount = data.vodItems.count { it.type != "SERIES" }
          val seriesCount = data.vodItems.count { it.type == "SERIES" }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              StatPillCard("Total Channels", data.channels.size.toString(), VgoAzureAccent, Modifier.weight(1f))
              StatPillCard("Active Channels", activeChannels.toString(), VgoEmeraldLive, Modifier.weight(1f))
              StatPillCard("Movies / Series", "$movieCount / $seriesCount", VgoCoralPrimary, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              StatPillCard("Reseller Clients", data.resellerCustomers.size.toString(), VgoAzureAccent, Modifier.weight(1f))
              StatPillCard("Subscriptions", data.subscriptions.size.toString(), VgoEmeraldLive, Modifier.weight(1f))
              StatPillCard("Servers Online", "$onlineServers/${data.servers.size}", VgoCoralPrimary, Modifier.weight(1f))
            }
          }
        }

        item(key = "analytics_snapshot") {
          val totalViews = data.channels.sumOf { it.viewCount } + data.vodItems.sumOf { it.viewCount }
          val revenueUsd = data.subscriptions.sumOf { it.amountUsd } + data.resellerCustomers.sumOf { it.saleAmountUsd }
          Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Platform Telemetry & Revenue", style = MaterialTheme.typography.titleLarge, color = Color.White)
              Text(
                "Total Stream Views: $totalViews • Revenue Booked: $${String.format(Locale.US, "%.2f", revenueUsd)} • Top Channel: ${data.channels.maxByOrNull { it.viewCount }?.name ?: "N/A"}",
                style = MaterialTheme.typography.bodyMedium,
                color = VgoTextSecondary,
              )
            }
          }
        }

        item(key = "audit_logs") {
          Surface(color = VgoSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Recent Security & Audit Logs", style = MaterialTheme.typography.titleLarge, color = Color.White)
              if (data.auditLogs.isEmpty()) {
                Text("No audit entries recorded yet.", style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
              } else {
                data.auditLogs.take(12).forEach { log ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(Color(0xFF0A1424), RoundedCornerShape(8.dp))
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("${log.action} -> ${log.target}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                      Text("${log.actorRole} • ${log.actorEmail}", style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary)
                    }
                    Text(log.severity, style = MaterialTheme.typography.labelSmall, color = VgoEmeraldLive)
                  }
                }
              }
            }
          }
        }
      }

      AdminSectionTab.CHANNELS -> {
        item(key = "channels_mgr") {
          AdminChannelManagementPanel(
            data = data,
            onSaveChannel = { ch: Channel, prevUrl: String? -> viewModel.saveChannel(ch, prevUrl) },
            onRestoreUrl = { ch: Channel, url: String -> viewModel.restoreChannelUrl(ch, url) },
            onDeleteChannel = { ch: Channel -> viewModel.deleteChannel(ch) },
            onTestStream = { ch: Channel -> viewModel.testChannelStream(ch) },
            onBulkAction = { ids, enabled, cat, deleteAll -> viewModel.bulkChannelAction(ids, enabled, cat, deleteAll) },
          )
        }
      }

      AdminSectionTab.M3U -> {
        item(key = "m3u_mgr") {
          AdminM3uManagerPanel(
            data = data,
            onImportM3u = { name, type, url, raw ->
              viewModel.importM3u(name, type, url, raw, data.channels)
            },
            onExportM3u = { viewModel.exportM3uText(data.channels) },
          )
        }
      }

      AdminSectionTab.VOD -> {
        item(key = "vod_mgr") {
          AdminVodAndSeriesPanel(
            data = data,
            onSaveVod = { vod: VodItem -> viewModel.saveVod(vod) },
            onDeleteVod = { vod: VodItem -> viewModel.deleteVod(vod) },
            onSaveEpisode = { ep: EpisodeItem -> viewModel.saveEpisode(ep) },
          )
        }
      }

      AdminSectionTab.CATEGORIES_EPG -> {
        item(key = "cat_epg_mgr") {
          AdminCategoriesAndEpgPanel(
            data = data,
            onSaveCategory = { cat: ChannelCategory -> viewModel.saveCategory(cat) },
            onDeleteCategory = { id: String -> viewModel.deleteCategory(id) },
            onSaveEpgProgram = { prog: EpgProgram -> viewModel.saveEpgProgram(prog) },
          )
        }
      }

      AdminSectionTab.HOMEPAGE -> {
        item(key = "homepage_mgr") {
          AdminHomepageAndWhiteLabelPanel(
            data = data,
            onSaveSection = { sec: HomepageSection -> viewModel.saveHomepageSection(sec) },
            onSaveWhiteLabel = { appName, accentHex, maintenance ->
              viewModel.updateSettings(
                whiteLabelAppName = appName,
                whiteLabelAccentHex = accentHex,
                maintenanceMode = maintenance,
              )
            },
          )
        }
      }

      AdminSectionTab.SERVERS -> {
        item(key = "servers_mgr") {
          AdminServersAndHealthPanel(
            data = data,
            onSaveServer = { srv: MediaServer -> viewModel.saveServer(srv) },
            onProbeChannel = { ch: Channel -> viewModel.testChannelStream(ch) },
          )
        }
      }

      AdminSectionTab.BILLING_RESELLER -> {
        item(key = "billing_reseller_mgr") {
          AdminBillingAndResellerPanel(
            data = data,
            onSavePackage = { pkg: SubscriptionPackage -> viewModel.savePackage(pkg) },
            onSaveCoupon = { c: CouponCode -> viewModel.saveCoupon(c) },
            onSaveResellerCustomer = { rc: ResellerCustomer -> viewModel.saveResellerCustomer(rc) },
          )
        }
      }

      AdminSectionTab.COMMS_BACKEND -> {
        item(key = "comms_backend_mgr") {
          AdminCommsAndBackendPanel(
            data = data,
            onBroadcastNotification = { title, body, type, target ->
              viewModel.broadcastNotification(title, body, type, target)
            },
            onReplyTicket = { id, status, reply -> viewModel.replyToTicket(id, status, reply) },
            onSaveBackendUrl = { url -> viewModel.updateSettings(backendApiUrl = url) },
            onSyncBackend = { url -> viewModel.syncBackendApi(url) },
          )
        }
      }
    }
  }
}
