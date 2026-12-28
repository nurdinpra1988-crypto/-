package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PortfolioData
import com.example.ui.MainUiState
import com.example.ui.PortfolioPrinter
import com.example.ui.PortfolioView
import com.example.ui.components.StatusPlaceholderCard
import com.example.ui.theme.PassedGreen
import com.example.ui.theme.PassedGreenContainer
import com.example.ui.theme.PassedGreenContainerDark

@Composable
fun PortfolioScreen(
  uiState: MainUiState,
  onQueryChange: (String) -> Unit,
  onSearch: () -> Unit,
  onSelectView: (PortfolioView) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Search Card
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = stringResource(R.string.portfolio_search_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = uiState.portfolioQuery,
              onValueChange = onQueryChange,
              placeholder = { Text(stringResource(R.string.portfolio_search_hint)) },
              leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions = KeyboardActions(onSearch = { onSearch() }),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.weight(1f).testTag("portfolio_search_input"),
            )
            Button(
              onClick = onSearch,
              shape = MaterialTheme.shapes.small,
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
              modifier = Modifier.testTag("portfolio_search_button"),
            ) {
              Text(text = stringResource(R.string.action_search), style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    when {
      uiState.isSearchingPortfolio -> {
        item { StatusPlaceholderCard(title = stringResource(R.string.label_loading), isLoading = true) }
      }
      uiState.portfolioError != null -> {
        item { StatusPlaceholderCard(title = uiState.portfolioError, icon = Icons.Rounded.ErrorOutline, isError = true) }
      }
      uiState.portfolioData == null -> {
        item {
          StatusPlaceholderCard(
            title = stringResource(R.string.portfolio_empty_prompt),
            icon = Icons.Rounded.Description,
          )
        }
      }
      else -> {
        val data = uiState.portfolioData
        item {
          PortfolioHeaderCard(
            data = data,
            onPrint = { PortfolioPrinter.printPortfolio(context, data, uiState.portfolioView) },
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = uiState.portfolioView == PortfolioView.ALL,
              onClick = { onSelectView(PortfolioView.ALL) },
              label = { Text(stringResource(R.string.portfolio_view_all)) },
              modifier = Modifier.testTag("pf_view_all"),
            )
            FilterChip(
              selected = uiState.portfolioView == PortfolioView.YEAR,
              onClick = { onSelectView(PortfolioView.YEAR) },
              label = { Text(stringResource(R.string.portfolio_view_year)) },
              modifier = Modifier.testTag("pf_view_year"),
            )
            FilterChip(
              selected = uiState.portfolioView == PortfolioView.MONTH,
              onClick = { onSelectView(PortfolioView.MONTH) },
              label = { Text(stringResource(R.string.portfolio_view_month)) },
              modifier = Modifier.testTag("pf_view_month"),
            )
          }
        }

        // History / Summary rows
        when (uiState.portfolioView) {
          PortfolioView.ALL -> {
            items(data.history) { row ->
              PortfolioHistoryCard(
                title = row.date,
                subtitle = "ห้อง ${row.room}  •  ${row.type} หน้า ${row.pageStr}",
                pct = row.pct,
                passed = row.passed,
              )
            }
          }
          PortfolioView.YEAR -> {
            items(data.byAcademicYear) { row ->
              PortfolioHistoryCard(
                title = row.label,
                subtitle = "${row.type} หน้า ${row.pageStr}",
                pct = row.pct,
                passed = row.passed,
              )
            }
          }
          PortfolioView.MONTH -> {
            items(data.byMonth) { row ->
              PortfolioHistoryCard(
                title = row.label,
                subtitle = "${row.type} หน้า ${row.pageStr}",
                pct = row.pct,
                passed = row.passed,
              )
            }
          }
        }

        data.goals?.let { goals ->
          item {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(
                  text = "${stringResource(R.string.portfolio_goals_section)} (ห้อง ${goals.room} ปี ${goals.acYear})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                val dark = isSystemInDarkTheme()
                val passedBg = if (dark) PassedGreenContainerDark else PassedGreenContainer
                val passedAccent = if (dark) Color(0xFF34D399) else PassedGreen
                goals.groups.forEachIndexed { idx, grp ->
                  val complete = grp.total > 0 && grp.passed >= grp.total
                  Row(
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .background(if (complete) passedBg else Color.Transparent)
                        .padding(vertical = 8.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = grp.title,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.weight(1f),
                    )
                    Text(
                      text = "${grp.passed} / ${grp.total}",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = passedAccent,
                    )
                  }
                  if (idx < goals.groups.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PortfolioHeaderCard(
  data: PortfolioData,
  onPrint: () -> Unit,
) {
  val latestText =
    if (data.latestType == "-") "-"
    else "${data.latestType} หน้า ${data.latestPageStr}${if (data.latestPassed) " ✓" else ""}"

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = data.studentName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "ห้อง: ${data.latestRoom}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedButton(
          onClick = onPrint,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("portfolio_print_button"),
        ) {
          Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.action_print), style = MaterialTheme.typography.labelMedium)
        }
      }
      Spacer(modifier = Modifier.height(14.dp))
      val dark = isSystemInDarkTheme()
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        KpiTile(
          label = stringResource(R.string.portfolio_latest_level),
          value = latestText,
          bg = if (dark) Color(0xFF064E3B) else Color(0xFFECFDF5),
          fg = if (dark) Color(0xFFA7F3D0) else Color(0xFF065F46),
          modifier = Modifier.weight(1f),
        )
        KpiTile(
          label = stringResource(R.string.portfolio_sessions),
          value = "${data.totalSessions} ครั้ง",
          bg = if (dark) Color(0xFF1E3A8A) else Color(0xFFEFF6FF),
          fg = if (dark) Color(0xFFBFDBFE) else Color(0xFF1E40AF),
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        KpiTile(
          label = stringResource(R.string.portfolio_progress),
          value = "${data.overallProgress}%",
          bg = if (dark) Color(0xFF4C1D95) else Color(0xFFF5F3FF),
          fg = if (dark) Color(0xFFDDD6FE) else Color(0xFF5B21B6),
          modifier = Modifier.weight(1f),
        )
        KpiTile(
          label = stringResource(R.string.portfolio_goal),
          value = data.goals?.let { "${it.pct}%" } ?: "-",
          bg = if (dark) Color(0xFF0C4A6E) else Color(0xFFF0F9FF),
          fg = if (dark) Color(0xFFBAE6FD) else Color(0xFF075985),
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun KpiTile(
  label: String,
  value: String,
  bg: Color,
  fg: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bg,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = fg.copy(alpha = 0.8f),
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        color = fg,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun PortfolioHistoryCard(
  title: String,
  subtitle: String,
  pct: String,
  passed: Boolean,
) {
  val dark = isSystemInDarkTheme()
  val passedBg = if (dark) PassedGreenContainerDark else PassedGreenContainer
  val passedAccent = if (dark) Color(0xFF34D399) else PassedGreen

  Surface(
    shape = MaterialTheme.shapes.small,
    color = if (passed) passedBg else MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        1.dp,
        if (passed) passedAccent.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "$pct%",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = passedAccent,
        )
        if (passed) {
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = stringResource(R.string.label_passed),
            tint = passedAccent,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
