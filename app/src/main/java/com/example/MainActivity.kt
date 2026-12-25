package com.example

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.ui.UiEvent
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.auth.toAuthUser
import com.example.ui.components.FloatingToastHost
import com.example.ui.components.GlassDialogOverlay
import com.example.ui.components.ToastTone
import com.example.ui.components.ToastVariant
import com.example.ui.components.rememberFloatingToastController
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StocksScreen
import com.example.ui.screens.ThemePickerCapsuleContent
import com.example.ui.theme.SiliconPulseTheme
import com.example.ui.theme.SiliconTheme
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private object Routes {
  const val STOCKS = "stocks"
  const val NEWS = "news"
  const val PROFILE = "profile"
}

private data class BottomNavTab(
  val route: String,
  val labelRes: Int,
  val icon: ImageVector,
  val testTag: String,
)

private val bottomTabs = listOf(
  BottomNavTab(Routes.STOCKS, R.string.tab_stocks, Icons.Rounded.CandlestickChart, "nav_stocks"),
  BottomNavTab(Routes.NEWS, R.string.tab_news, Icons.Rounded.Newspaper, "nav_news"),
  BottomNavTab(Routes.PROFILE, R.string.tab_profile, Icons.Rounded.Person, "nav_profile"),
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent {
      val vm: MainViewModel = viewModel()
      val themeMode by vm.themeMode.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
      }

      DisposableEffect(isDark) {
        enableEdgeToEdge(
          statusBarStyle = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
          navigationBarStyle = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
        )
        onDispose {}
      }

      SiliconPulseTheme(themeMode = themeMode) {
        SiliconPulseApp(vm = vm)
      }
    }
  }
}

@Composable
private fun SiliconPulseApp(vm: MainViewModel) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: Routes.STOCKS

  val stocksState by vm.stocksUiState.collectAsStateWithLifecycle()
  val newsState by vm.newsUiState.collectAsStateWithLifecycle()
  val profileState by vm.profileUiState.collectAsStateWithLifecycle()
  val unreadCount by vm.unreadNewsCount.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var authUser by remember { mutableStateOf(Firebase.auth.currentUser?.toAuthUser()) }
  var isSigningIn by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      authUser = auth.currentUser?.toAuthUser()
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val toastController = rememberFloatingToastController()
  var showThemeDialog by remember { mutableStateOf(false) }
  val anyModalVisible = showThemeDialog

  var lastTabTapRoute by remember { mutableStateOf<String?>(null) }
  var lastTabTapMs by remember { mutableLongStateOf(0L) }
  var stocksScrollToTop by remember { mutableIntStateOf(0) }
  var newsScrollToTop by remember { mutableIntStateOf(0) }
  var profileScrollToTop by remember { mutableIntStateOf(0) }

  LaunchedEffect(vm) {
    vm.events.collectLatest { event ->
      when (event) {
        is UiEvent.ShowMessage -> {
          val msg = event.message
          val (variant, tone) = when {
            msg.contains("失败") || msg.contains("错误") || msg.contains("不可用") ->
              ToastVariant.SOFT_SEMANTIC to ToastTone.ERROR
            msg.contains("已同步") || msg.contains("已更新") || msg.contains("已标为") ->
              ToastVariant.SOFT_SEMANTIC to ToastTone.SUCCESS
            msg.contains("已加入") || msg.contains("已移出") || msg.contains("已清空") ->
              ToastVariant.CAPSULE to ToastTone.INFO
            else -> ToastVariant.CAPSULE to ToastTone.NEUTRAL
          }
          toastController.show(message = msg, variant = variant, tone = tone)
        }
        UiEvent.NavigateToNews -> {
          navController.navigate(Routes.NEWS) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
          }
        }
      }
    }
  }

  val colors = SiliconTheme.colors
  // Blur ONLY the background content layer on API 31+ when a glass dialog is open
  val blurModifier = if (anyModalVisible && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    Modifier.blur(18.dp)
  } else {
    Modifier
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
      modifier = Modifier
        .fillMaxSize()
        .then(blurModifier),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      bottomBar = {
        NavigationBar(
          containerColor = colors.island,
          tonalElevation = 0.dp,
        ) {
          bottomTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
              selected = selected,
              onClick = {
                val now = SystemClock.elapsedRealtime()
                if (currentRoute != tab.route) {
                  lastTabTapRoute = tab.route
                  lastTabTapMs = now
                  navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                      saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                  }
                } else {
                  if (lastTabTapRoute == tab.route && now - lastTabTapMs <= 400L) {
                    when (tab.route) {
                      Routes.STOCKS -> stocksScrollToTop++
                      Routes.NEWS -> newsScrollToTop++
                      Routes.PROFILE -> profileScrollToTop++
                    }
                    lastTabTapMs = 0L
                  } else {
                    lastTabTapRoute = tab.route
                    lastTabTapMs = now
                  }
                }
              },
              icon = {
                if (tab.route == Routes.NEWS && unreadCount > 0) {
                  BadgedBox(
                    badge = {
                      Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                      ) {
                        Text(
                          text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                          style = MaterialTheme.typography.labelSmall,
                        )
                      }
                    },
                  ) {
                    Icon(
                      imageVector = tab.icon,
                      contentDescription = stringResource(tab.labelRes),
                      modifier = Modifier.size(24.dp),
                    )
                  }
                } else {
                  Icon(
                    imageVector = tab.icon,
                    contentDescription = stringResource(tab.labelRes),
                    modifier = Modifier.size(24.dp),
                  )
                }
              },
              label = null,
              alwaysShowLabel = false,
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
              modifier = Modifier.testTag(tab.testTag),
            )
          }
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
          navController = navController,
          startDestination = Routes.STOCKS,
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        ) {
          composable(Routes.STOCKS) {
            StocksScreen(
              state = stocksState,
              bottomContentPadding = innerPadding,
              onSearchExpandedChange = vm::setStockSearchExpanded,
              onSearchQueryChange = vm::onStockSearchQueryChange,
              onSelectTag = vm::selectStockTag,
              onSelectSort = vm::selectStockSort,
              onRefresh = { vm.refreshStocks(isPullRefresh = true) },
              onOpenDetail = vm::openStockDetail,
              onCloseDetail = vm::closeStockDetail,
              onToggleWatchlist = vm::toggleWatchlist,
              onOpenNewsForSymbol = vm::openNewsForSymbol,
              scrollToTopTrigger = stocksScrollToTop,
            )
          }
          composable(Routes.NEWS) {
            NewsScreen(
              state = newsState,
              bottomContentPadding = innerPadding,
              onSearchExpandedChange = vm::setNewsSearchExpanded,
              onSearchQueryChange = vm::onNewsSearchQueryChange,
              onSelectFilter = vm::selectNewsFilter,
              onRefresh = { vm.refreshNews(isPullRefresh = true) },
              onRetryTranslation = vm::retryPendingTranslations,
              onOpenArticle = vm::openArticle,
              onCloseArticle = vm::closeArticle,
              onToggleRead = vm::toggleArticleRead,
              onToggleSaved = vm::toggleArticleSaved,
              onMarkAllRead = vm::markAllNewsRead,
              scrollToTopTrigger = newsScrollToTop,
            )
          }
          composable(Routes.PROFILE) {
            ProfileScreen(
              state = profileState,
              authUser = authUser,
              isSigningIn = isSigningIn,
              bottomContentPadding = innerPadding,
              scrollToTopTrigger = profileScrollToTop,
              onSignInClick = {
                if (!isSigningIn) {
                  isSigningIn = true
                  onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = { user ->
                      authUser = user
                      isSigningIn = false
                      toastController.show(
                        message = context.getString(R.string.sign_in_success),
                        variant = ToastVariant.SOFT_SEMANTIC,
                        tone = ToastTone.SUCCESS,
                      )
                    },
                    onAuthCancelled = {
                      isSigningIn = false
                    },
                    onAuthError = { message ->
                      isSigningIn = false
                      toastController.show(
                        message = message,
                        variant = ToastVariant.SOFT_SEMANTIC,
                        tone = ToastTone.ERROR,
                      )
                    },
                  )
                }
              },
              onSignOutClick = {
                signOutFromGoogle(
                  credentialManager = credentialManager,
                  scope = scope,
                  onSignOutComplete = {
                    authUser = null
                    toastController.show(
                      message = context.getString(R.string.sign_out_success),
                      variant = ToastVariant.CAPSULE,
                      tone = ToastTone.NEUTRAL,
                    )
                  },
                )
              },
              onOpenThemePicker = { showThemeDialog = true },
              onSyncAll = vm::refreshAllFromProfile,
              onMarkAllRead = vm::markAllNewsRead,
              onClearCache = vm::clearLocalCache,
            )
          }
        }

        FloatingToastHost(
          controller = toastController,
          bottomOffset = innerPadding.calculateBottomPadding() + 18.dp,
          modifier = Modifier.align(Alignment.BottomCenter),
        )
      }
    }

    // Frameless 3-way theme selector glass dialog
    GlassDialogOverlay(
      visible = showThemeDialog,
      onDismiss = { showThemeDialog = false },
    ) {
      ThemePickerCapsuleContent(
        selectedMode = profileState.themeMode,
        onSelect = { mode ->
          vm.setThemeMode(mode)
          showThemeDialog = false
        },
      )
    }
  }
}
