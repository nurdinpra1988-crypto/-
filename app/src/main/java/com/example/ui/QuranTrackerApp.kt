package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.LocalPreferences
import com.example.ui.components.ApiSetupDialog
import com.example.ui.components.SchoolHeaderBar
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.screens.RecordScreen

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
  val context = LocalContext.current
  val prefs = remember { LocalPreferences(context.applicationContext) }
  val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(prefs))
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

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 840.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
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
            onOpenSettings = { viewModel.openSetupDialog() },
            onOpenSheet = { viewModel.openCurrentSheet() },
          )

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

  if (uiState.showSetupDialog) {
    ApiSetupDialog(
      initialUrl = uiState.apiUrl,
      canDismiss = uiState.apiUrl.isNotBlank(),
      onSave = { viewModel.saveApiUrl(it) },
      onDismiss = { viewModel.closeSetupDialog() },
    )
  }
}
