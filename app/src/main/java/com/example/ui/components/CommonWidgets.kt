package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThaiDateUtils

@Composable
fun SchoolHeaderBar(
  sheetButtonLabel: String,
  onOpenSettings: () -> Unit,
  onOpenSheet: () -> Unit,
  modifier: Modifier = Modifier,
  headerTitle: String? = null,
  showSheetButton: Boolean = true,
  isThaiMode: Boolean = false,
) {
  val dateBadge = remember { ThaiDateUtils.headerBadge() }
  val headerGradient =
    if (isThaiMode) {
      Brush.horizontalGradient(
        colors = listOf(Color(0xFF0C4A6E), Color(0xFF0369A1)),
      )
    } else {
      Brush.horizontalGradient(
        colors = listOf(Color(0xFF065F46), Color(0xFF047857)),
      )
    }
  val subtitleTint = if (isThaiMode) Color(0xFFBAE6FD) else Color(0xFFA7F3D0)
  val badgeBg = if (isThaiMode) Color(0xFF082F49).copy(alpha = 0.55f) else Color(0xFF022C22).copy(alpha = 0.5f)

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .background(headerGradient)
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color.White.copy(alpha = 0.14f),
          modifier = Modifier.size(46.dp),
        ) {
          Image(
            painter = painterResource(R.drawable.ic_school_logo),
            contentDescription = stringResource(R.string.app_logo_desc),
            modifier = Modifier.padding(3.dp).clip(RoundedCornerShape(10.dp)),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = headerTitle ?: stringResource(R.string.app_header_title),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = stringResource(R.string.school_subtitle),
              style = MaterialTheme.typography.labelMedium,
              color = subtitleTint,
              maxLines = 1,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              color = badgeBg,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = dateBadge,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFDE68A),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (showSheetButton) {
          IconButton(
            onClick = onOpenSheet,
            modifier = Modifier.testTag("open_sheet_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.GridOn,
              contentDescription = sheetButtonLabel,
              tint = subtitleTint,
              modifier = Modifier.size(22.dp),
            )
          }
        }
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.testTag("open_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.action_settings),
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactDropdownField(
  label: String,
  selectedLabel: String,
  options: List<Pair<String, String>>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  enabled: Boolean = true,
  testTag: String = "dropdown_field",
) {
  var expanded by remember { mutableStateOf(false) }

  ExposedDropdownMenuBox(
    expanded = expanded && enabled,
    onExpandedChange = { if (enabled) expanded = !expanded },
    modifier = modifier,
  ) {
    OutlinedTextField(
      value = selectedLabel,
      onValueChange = {},
      readOnly = true,
      enabled = enabled,
      label = if (label.isNotBlank()) ({ Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }) else null,
      placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) }) else null,
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
      singleLine = true,
      textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
      shape = MaterialTheme.shapes.small,
      modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth().testTag(testTag),
    )

    ExposedDropdownMenu(
      expanded = expanded && enabled,
      onDismissRequest = { expanded = false },
    ) {
      options.forEach { (value, display) ->
        DropdownMenuItem(
          text = { Text(text = display, style = MaterialTheme.typography.bodyMedium) },
          onClick = {
            expanded = false
            onSelect(value)
          },
        )
      }
    }
  }
}

@Composable
fun StatusPlaceholderCard(
  title: String,
  icon: ImageVector? = null,
  isLoading: Boolean = false,
  isError: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color =
      if (isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
      else MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      when {
        isLoading -> CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
        icon != null ->
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint =
              if (isError) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
            modifier = Modifier.size(40.dp),
          )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color =
          if (isError) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}
