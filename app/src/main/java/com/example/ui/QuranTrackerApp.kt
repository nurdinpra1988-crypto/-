package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MenuBook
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.LocalPreferences
import com.example.data.firebase.FirestoreReadingRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.ApiSetupDialog
import com.example.ui.components.SchoolHeaderBar
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.screens.RecordScreen
import com.example.ui.thai.ThaiReadingScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class TabItem(
  val tab: MainTab,
  val labelRes: Int,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
  val testTag: String,
)

private val APP_TABS =
  listOf(
    TabItem(MainTab.RECORD, R.string.tab_record, Icons.Rounded.EditNote, Icons.Outlined.EditNote, "tab_record"),
    TabItem(MainTab.LEADERBOARD, R.string.tab_leaderboard, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "tab_leaderboard"),
    TabItem(MainTab.OVERVIEW, R.string.tab_overview, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "tab_overview"),
    TabItem(MainTab.PORTFOLIO, R.string.tab_portfolio, Icons.Rounded.Description, Icons.Outlined.Description, "tab_portfolio"),
  )

@Composable
fun QuranTrackerApp() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
    )
  } else {
    key(user.uid) {
      AuthenticatedQuranTrackerApp(
        currentUserId = user.uid,
        userEmail = user.email,
      )
    }
  }
}

@Composable
private fun AuthenticatedQuranTrackerApp(
  currentUserId: String,
  userEmail: String?,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val viewModel: MainViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val prefs = LocalPreferences(app)
            val repo = FirestoreReadingRepository(db)
            MainViewModel(prefs = prefs, firestoreRepo = repo, currentUserId = currentUserId)
          }
        },
    )
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeSnackbar()
  }

  LaunchedEffect(uiState.externalUrlToOpen) {
    val url = uiState.externalUrlToOpen ?: return@LaunchedEffect
    val intent =
      Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    try {
      context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
      // No browser available
    }
    viewModel.consumeExternalUrl()
  }

  val sheetLabel =
    when {
      uiState.isPremiumRoom -> stringResource(R.string.action_open_premium_sheet)
      uiState.recordMode == RecordMode.GOAL && !uiState.isJointRoom -> stringResource(R.string.action_open_goal_sheet)
      else -> stringResource(R.string.action_open_sheet)
    }

  val isThaiMode = uiState.activeModule == AppModule.THAI

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 840.dp && !isThaiMode

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail && !isThaiMode) {
          NavigationBar(tonalElevation = 3.dp) {
            APP_TABS.forEach { item ->
              val selected = uiState.selectedTab == item.tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                    contentDescription = stringResource(item.labelRes),
                  )
                },
                label = { Text(text = stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()) {
        if (useRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            APP_TABS.forEach { item ->
              val selected = uiState.selectedTab == item.tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                    contentDescription = stringResource(item.labelRes),
                  )
                },
                label = { Text(text = stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
          SchoolHeaderBar(
            sheetButtonLabel = sheetLabel,
            headerTitle = if (isThaiMode) stringResource(R.string.thai_header_title) else null,
            showSheetButton = !isThaiMode,
            isThaiMode = isThaiMode,
            onOpenSettings = { viewModel.openSetupDialog() },
            onOpenSheet = { viewModel.openCurrentSheet() },
          )

          AppModuleSwitcher(
            activeModule = uiState.activeModule,
            onSelectModule = { viewModel.setAppModule(it) },
          )

          if (isThaiMode) {
            ThaiReadingScreen(
              uiState = uiState,
              viewModel = viewModel,
              modifier = Modifier.weight(1f),
            )
          } else {
            when (uiState.selectedTab) {
              MainTab.RECORD -> RecordScreen(uiState = uiState, viewModel = viewModel, modifier = Modifier.weight(1f))
              MainTab.LEADERBOARD ->
                LeaderboardScreen(
                  uiState = uiState,
                  onRefresh = { viewModel.loadLeaderboard() },
                  modifier = Modifier.weight(1f),
                )
              MainTab.OVERVIEW ->
                OverviewScreen(
                  uiState = uiState,
                  onSelectKind = { viewModel.setOverviewKind(it) },
                  onOpenOverallSheet = { viewModel.openOverallSheet() },
                  onRefresh = { viewModel.loadSchoolOverview() },
                  modifier = Modifier.weight(1f),
                )
              MainTab.PORTFOLIO ->
                PortfolioScreen(
                  uiState = uiState,
                  onQueryChange = { viewModel.updatePortfolioQuery(it) },
                  onSearch = { viewModel.searchPortfolio() },
                  onSelectView = { viewModel.setPortfolioView(it) },
                  modifier = Modifier.weight(1f),
                )
            }
          }
        }
      }
    }
  }

  if (uiState.showSetupDialog) {
    ApiSetupDialog(
      initialUrl = uiState.apiUrl,
      canDismiss = uiState.apiUrl.isNotBlank(),
      onSave = { viewModel.saveApiUrl(it) },
      onDismiss = { viewModel.closeSetupDialog() },
      userEmail = userEmail,
      onSignOut = { signOut(credentialManager = credentialManager, scope = scope) },
    )
  }
}

@Composable
private fun AppModuleSwitcher(
  activeModule: AppModule,
  onSelectModule: (AppModule) -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ModuleChipButton(
        label = stringResource(R.string.module_quran),
        icon = Icons.Rounded.MenuBook,
        selected = activeModule == AppModule.QURAN,
        activeBg = MaterialTheme.colorScheme.primaryContainer,
        activeContent = MaterialTheme.colorScheme.onPrimaryContainer,
        onClick = { onSelectModule(AppModule.QURAN) },
        modifier = Modifier.weight(1f).testTag("module_quran_button"),
      )
      ModuleChipButton(
        label = stringResource(R.string.module_thai),
        icon = Icons.Rounded.AutoStories,
        selected = activeModule == AppModule.THAI,
        activeBg = MaterialTheme.colorScheme.tertiaryContainer,
        activeContent = MaterialTheme.colorScheme.onTertiaryContainer,
        onClick = { onSelectModule(AppModule.THAI) },
        modifier = Modifier.weight(1f).testTag("module_thai_button"),
      )
    }
  }
}

@Composable
private fun ModuleChipButton(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  activeBg: Color,
  activeContent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (selected) activeBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    modifier = modifier.height(48.dp).clickable(onClick = onClick),
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

