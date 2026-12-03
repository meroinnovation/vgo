package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.signOutUser
import com.example.data.VgoRepository
import com.example.model.AppLanguage
import com.example.model.UiState
import com.example.ui.components.VgoTopStatusHeader
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EpgScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.VgoPlayerScreen
import com.example.ui.screens.VodScreen
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoObsidian
import com.example.ui.theme.VgoSurface
import com.example.ui.theme.VgoTextSecondary
import com.example.ui.theme.VgoTheme
import com.example.viewmodel.VgoDashboardData
import com.example.viewmodel.VgoViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

private data class NavDestinationSpec(
  val route: String,
  val label: String,
  val icon: ImageVector,
)

@Composable
fun VgoApp() {
  val firebaseAuth = remember { FirebaseAuth.getInstance() }
  var currentUid by remember { mutableStateOf(firebaseAuth.currentUser?.uid) }

  DisposableEffect(firebaseAuth) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUid = auth.currentUser?.uid
    }
    firebaseAuth.addAuthStateListener(listener)
    onDispose { firebaseAuth.removeAuthStateListener(listener) }
  }

  val uid = currentUid
  if (uid == null) {
    VgoTheme {
      AuthScreen(
        onAuthSuccess = {
          currentUid = firebaseAuth.currentUser?.uid
        }
      )
    }
  } else {
    key(uid) {
      val context = LocalContext.current.applicationContext
      val repository = remember(context) { VgoRepository(context) }
      val vm: VgoViewModel = viewModel(
        key = uid,
        factory = object : ViewModelProvider.Factory {
          @Suppress("UNCHECKED_CAST")
          override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VgoViewModel(repository = repository, currentUserId = uid) as T
          }
        },
      )
      VgoAuthenticatedShell(
        viewModel = vm,
        onSignedOut = { currentUid = null },
      )
    }
  }
}

@Composable
private fun VgoAuthenticatedShell(
  viewModel: VgoViewModel,
  onSignedOut: () -> Unit,
) {
  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val scope = rememberCoroutineScope()
  val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val activeProfileId by viewModel.activeProfileId.collectAsStateWithLifecycle()
  val pinUnlocked by viewModel.pinUnlocked.collectAsStateWithLifecycle()
  val activePlayerTarget by viewModel.activePlayerTarget.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
  val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()

  var currentTab by remember { mutableStateOf("home") }
  var showProfilesDialog by remember { mutableStateOf(false) }
  var showNotifsDialog by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(statusMessage) {
    val msg = statusMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  if (currentTab != "home" && activePlayerTarget == null) {
    BackHandler { currentTab = "home" }
  }

  val successData = (uiState as? UiState.Success<VgoDashboardData>)?.data
  val accentHex = successData?.account?.whiteLabelAccentHex

  VgoTheme(accentHex = accentHex) {
    when (val state = uiState) {
      is UiState.Loading -> {
        Box(
          modifier = Modifier.fillMaxSize().background(VgoObsidian),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(color = VgoCoralPrimary)
            Text("Loading VGO Platform...", color = Color.White, style = MaterialTheme.typography.titleMedium)
          }
        }
      }

      is UiState.Error -> {
        Box(
          modifier = Modifier.fillMaxSize().background(VgoObsidian).padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Surface(color = VgoSurface, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("Unable to load VGO workspace", style = MaterialTheme.typography.headlineSmall, color = Color.White)
              Text(state.message, style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
              Button(onClick = {
                signOutUser(
                  credentialManager = credentialManager,
                  scope = scope,
                  onSignOutComplete = onSignedOut,
                )
              }) {
                Text("Sign Out & Retry")
              }
            }
          }
        }
      }

      is UiState.Success -> {
        val data = state.data
        val labels = viewModel.labelsFor(data.account?.preferredLanguage)
        val activeProfile = data.profiles.firstOrNull { it.id == activeProfileId } ?: data.profiles.firstOrNull()
        val isKidsMode = activeProfile?.kidsProfile == true

        val navItems = remember(labels) {
          listOf(
            NavDestinationSpec("home", labels.welcome, Icons.Default.Home),
            NavDestinationSpec("live", labels.liveTv, Icons.Default.LiveTv),
            NavDestinationSpec("movies", labels.movies, Icons.Default.Movie),
            NavDestinationSpec("series", labels.tvShows, Icons.Default.Tv),
            NavDestinationSpec("epg", labels.epgGuide, Icons.Default.Schedule),
            NavDestinationSpec("search", labels.search, Icons.Default.Search),
            NavDestinationSpec("account", labels.account, Icons.Default.Person),
            NavDestinationSpec("admin", labels.adminConsole, Icons.Default.AdminPanelSettings),
          )
        }

        val currentBrand = data.account?.whiteLabelAppName?.ifBlank { "VGO" } ?: "VGO"

        Box(modifier = Modifier.fillMaxSize()) {
          Scaffold(
            containerColor = VgoObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
              // Compact phone navigation bar shown only when narrow
            },
          ) { innerPadding ->
            BoxWithConstraints(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            ) {
              val useRail = maxWidth >= 640.dp
              if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                  NavigationRail(
                    containerColor = Color(0xFF0A1424),
                    modifier = Modifier.fillMaxHeight(),
                  ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                      text = currentBrand,
                      style = MaterialTheme.typography.titleLarge,
                      color = VgoCoralPrimary,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(vertical = 8.dp),
                    )
                    navItems.forEach { dest ->
                      NavigationRailItem(
                        selected = currentTab == dest.route,
                        onClick = { currentTab = dest.route },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label, maxLines = 1) },
                        modifier = Modifier.testTag("nav_${dest.route}"),
                      )
                    }
                  }

                  Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    VgoTopStatusHeader(
                      titleText = navItems.firstOrNull { it.route == currentTab }?.label ?: currentBrand,
                      activeProfile = activeProfile,
                      unreadNotifs = data.notifications.count { !it.read },
                      currentLang = data.account?.preferredLanguage ?: "en",
                      onProfileClick = { showProfilesDialog = true },
                      onNotificationsClick = { showNotifsDialog = true },
                      onCycleLanguage = {
                        val entries = AppLanguage.entries
                        val curIdx = entries.indexOfFirst { it.code.equals(data.account?.preferredLanguage, ignoreCase = true) }.coerceAtLeast(0)
                        val nextLang = entries[(curIdx + 1) % entries.size]
                        viewModel.updateSettings(preferredLanguage = nextLang.code)
                      },
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                      MainTabContent(
                        currentTab = currentTab,
                        data = data,
                        labels = labels,
                        activeProfileId = activeProfileId,
                        isKidsMode = isKidsMode,
                        pinUnlocked = pinUnlocked,
                        recentSearches = recentSearches,
                        viewModel = viewModel,
                        onNavigateTab = { currentTab = it },
                        onSignOut = {
                          signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = onSignedOut,
                          )
                        },
                      )
                    }
                  }
                }
              } else {
                Column(modifier = Modifier.fillMaxSize()) {
                  VgoTopStatusHeader(
                    titleText = "$currentBrand • ${navItems.firstOrNull { it.route == currentTab }?.label ?: ""}",
                    activeProfile = activeProfile,
                    unreadNotifs = data.notifications.count { !it.read },
                    currentLang = data.account?.preferredLanguage ?: "en",
                    onProfileClick = { showProfilesDialog = true },
                    onNotificationsClick = { showNotifsDialog = true },
                    onCycleLanguage = {
                      val entries = AppLanguage.entries
                      val curIdx = entries.indexOfFirst { it.code.equals(data.account?.preferredLanguage, ignoreCase = true) }.coerceAtLeast(0)
                      val nextLang = entries[(curIdx + 1) % entries.size]
                      viewModel.updateSettings(preferredLanguage = nextLang.code)
                    },
                  )
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                      MainTabContent(
                        currentTab = currentTab,
                        data = data,
                        labels = labels,
                        activeProfileId = activeProfileId,
                        isKidsMode = isKidsMode,
                        pinUnlocked = pinUnlocked,
                        recentSearches = recentSearches,
                        viewModel = viewModel,
                        onNavigateTab = { currentTab = it },
                        onSignOut = {
                          signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = onSignedOut,
                          )
                        },
                      )
                    }
                    NavigationBar(containerColor = Color(0xFF0A1424)) {
                      val phoneTabs = listOf("home", "live", "movies", "account", "admin")
                      navItems.filter { it.route in phoneTabs }.forEach { dest ->
                        NavigationBarItem(
                          selected = currentTab == dest.route,
                          onClick = { currentTab = dest.route },
                          icon = { Icon(dest.icon, contentDescription = dest.label) },
                          label = { Text(dest.label, maxLines = 1) },
                          modifier = Modifier.testTag("nav_mobile_${dest.route}"),
                        )
                      }
                    }
                  }
                }
            }
          }

          if (data.account?.maintenanceMode == true && currentTab != "admin") {
            Surface(
              color = VgoCoralPrimary.copy(alpha = 0.92f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp, start = 20.dp, end = 20.dp),
            ) {
              Text(
                text = "Scheduled Maintenance Mode Active — Admin can turn this off in Admin > Homepage & Brand.",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
              )
            }
          }

          activePlayerTarget?.let { target ->
            VgoPlayerScreen(
              target = target,
              liveChannels = data.channels.filter { it.enabled && it.visible },
              onSwitchChannel = { nextCh -> viewModel.playChannel(nextCh) },
              onSaveProgress = { pos, dur ->
                viewModel.saveWatchProgress(
                  contentId = target.id,
                  contentType = target.contentType,
                  title = target.title,
                  subtitle = target.subtitle,
                  posterUrl = target.posterUrl,
                  streamUrl = target.primaryUrl,
                  positionMs = pos,
                  durationMs = dur,
                  channelNumber = target.channelNumber,
                )
              },
              onClose = { viewModel.closePlayer() },
            )
          }

          if (showProfilesDialog) {
            AlertDialog(
              onDismissRequest = { showProfilesDialog = false },
              title = { Text("Switch Viewer Profile", color = Color.White) },
              text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  data.profiles.forEach { prof ->
                    Surface(
                      color = if (prof.id == activeProfileId) VgoCoralPrimary.copy(alpha = 0.25f) else Color(0xFF0A1424),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                          viewModel.selectProfile(prof)
                          showProfilesDialog = false
                        },
                    ) {
                      Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(prof.name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text(if (prof.kidsProfile) "Kids" else "Adult", color = VgoTextSecondary, style = MaterialTheme.typography.labelSmall)
                      }
                    }
                  }
                }
              },
              confirmButton = {
                TextButton(onClick = { showProfilesDialog = false }) { Text("Close") }
              },
            )
          }

          if (showNotifsDialog) {
            AlertDialog(
              onDismissRequest = { showNotifsDialog = false },
              title = { Text("Platform Notifications", color = Color.White) },
              text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  if (data.notifications.isEmpty()) {
                    Text("All caught up!", color = VgoTextSecondary)
                  } else {
                    data.notifications.take(8).forEach { n ->
                      Surface(color = Color(0xFF0A1424), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                          Text(n.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                          Text(n.body, color = VgoTextSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                      }
                    }
                  }
                }
              },
              confirmButton = {
                TextButton(onClick = { showNotifsDialog = false }) { Text("Close") }
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MainTabContent(
  currentTab: String,
  data: VgoDashboardData,
  labels: com.example.viewmodel.LocalizedLabels,
  activeProfileId: String,
  isKidsMode: Boolean,
  pinUnlocked: Boolean,
  recentSearches: List<String>,
  viewModel: VgoViewModel,
  onNavigateTab: (String) -> Unit,
  onSignOut: () -> Unit,
) {
  when (currentTab) {
    "home" -> HomeScreen(
      data = data,
      labels = labels,
      isKidsMode = isKidsMode,
      onNavigateTab = onNavigateTab,
      onPlayChannel = { viewModel.playChannel(it) },
      onPlayVod = { vod, pos -> viewModel.playVod(vod, pos) },
      onToggleFavoriteChannel = { ch ->
        viewModel.toggleFavorite(ch.id, "LIVE", ch.name, ch.logoUrl, data.favorites)
      },
      onResumeHistory = { hist ->
        val matchedVod = data.vodItems.firstOrNull { it.id == hist.contentId }
        val matchedCh = data.channels.firstOrNull { it.id == hist.contentId }
        when {
          matchedVod != null -> viewModel.playVod(matchedVod, hist.positionMs)
          matchedCh != null -> viewModel.playChannel(matchedCh)
        }
      },
    )

    "live" -> LiveTvScreen(
      data = data,
      isKidsMode = isKidsMode,
      pinUnlocked = pinUnlocked,
      onVerifyPin = { pin -> viewModel.verifyParentalPin(pin, data.account?.parentalPinHash ?: "1234") },
      onPlayChannel = { viewModel.playChannel(it) },
      onToggleFavorite = { ch ->
        viewModel.toggleFavorite(ch.id, "LIVE", ch.name, ch.logoUrl, data.favorites)
      },
    )

    "movies", "series" -> VodScreen(
      data = data,
      seriesOnly = currentTab == "series",
      isKidsMode = isKidsMode,
      pinUnlocked = pinUnlocked,
      onVerifyPin = { pin -> viewModel.verifyParentalPin(pin, data.account?.parentalPinHash ?: "1234") },
      onPlayVod = { vod -> viewModel.playVod(vod) },
      onPlayTrailer = { vod ->
        viewModel.playVod(vod.copy(streamUrl = vod.trailerUrl.ifBlank { vod.streamUrl }, title = "${vod.title} (Trailer)"))
      },
      onPlayEpisode = { series, ep -> viewModel.playEpisode(series, ep) },
      onToggleFavorite = { vod ->
        viewModel.toggleFavorite(vod.id, vod.type, vod.title, vod.posterUrl, data.favorites)
      },
    )

    "epg" -> EpgScreen(
      data = data,
      onPlayCatchUp = { prog, ch -> viewModel.playCatchUpProgram(prog, ch) },
      onImportXmltv = { xml -> viewModel.importXmltv(xml) },
    )

    "search" -> SearchScreen(
      data = data,
      recentSearches = recentSearches,
      onAddRecentSearch = { viewModel.addRecentSearch(it) },
      onPlayChannel = { viewModel.playChannel(it) },
      onPlayVod = { viewModel.playVod(it) },
      onToggleFavoriteChannel = { ch ->
        viewModel.toggleFavorite(ch.id, "LIVE", ch.name, ch.logoUrl, data.favorites)
      },
    )

    "account" -> AccountScreen(
      data = data,
      activeProfileId = activeProfileId,
      onSelectProfile = { viewModel.selectProfile(it) },
      onCreateProfile = { viewModel.saveProfile(it) },
      onUpdateLanguage = { viewModel.updateSettings(preferredLanguage = it) },
      onUpdateParentalPin = { viewModel.updateSettings(parentalPinHash = it) },
      onRegisterDevice = { name, type, code -> viewModel.registerDevice(name, type, code) },
      onRemoveDevice = { viewModel.removeDevice(it) },
      onPurchasePackage = { pkg, coupon, method -> viewModel.purchaseSubscription(pkg, coupon, method) },
      onSubmitTicket = { subj, cat, prio, msg -> viewModel.submitSupportTicket(subj, cat, prio, msg) },
      onSignOut = onSignOut,
    )

    "admin" -> AdminScreen(data = data, viewModel = viewModel)
  }
}
