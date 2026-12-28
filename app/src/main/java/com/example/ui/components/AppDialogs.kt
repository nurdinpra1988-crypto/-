package com.example.ui.components

import android.content.ClipboardManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun ApiSetupDialog(
  initialUrl: String,
  canDismiss: Boolean,
  onSave: (String) -> Boolean,
  onDismiss: () -> Unit,
  userEmail: String? = null,
  onSignOut: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  var urlText by remember(initialUrl) { mutableStateOf(initialUrl) }
  var showError by remember { mutableStateOf(false) }

  val pasteFromClipboard: () -> Unit = {
    val cm = context.getSystemService(ClipboardManager::class.java)
    val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
    if (clipText.isNotEmpty()) {
      urlText = clipText
      showError = false
    }
  }

  AlertDialog(
    onDismissRequest = { if (canDismiss) onDismiss() },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
          painter = painterResource(R.drawable.ic_school_logo),
          contentDescription = stringResource(R.string.app_logo_desc),
          modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = stringResource(R.string.setup_title),
          style = MaterialTheme.typography.titleMedium,
        )
      }
    },
    text = {
      Column {
        Text(
          text = stringResource(R.string.setup_description),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
          value = urlText,
          onValueChange = {
            urlText = it
            showError = false
          },
          label = { Text(text = "URL หรือ Deployment ID") },
          placeholder = { Text(text = stringResource(R.string.setup_url_placeholder)) },
          leadingIcon = { Icon(imageVector = Icons.Rounded.Link, contentDescription = null) },
          trailingIcon = {
            if (urlText.isNotEmpty()) {
              IconButton(
                onClick = {
                  urlText = ""
                  showError = false
                },
                modifier = Modifier.testTag("clear_api_url_button"),
              ) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = "ล้าง")
              }
            } else {
              IconButton(
                onClick = pasteFromClipboard,
                modifier = Modifier.testTag("paste_api_url_button"),
              ) {
                Icon(imageVector = Icons.Rounded.ContentPaste, contentDescription = "วาง")
              }
            }
          },
          isError = showError,
          supportingText =
            if (showError) {
              { Text(text = stringResource(R.string.setup_invalid_url)) }
            } else {
              null
            },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("api_url_input"),
        )
        Spacer(modifier = Modifier.height(6.dp))
        TextButton(
          onClick = pasteFromClipboard,
          modifier = Modifier.testTag("paste_api_url_text_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.ContentPaste,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = "วางจากคลิปบอร์ด", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.setup_tip),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
        if (onSignOut != null) {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = userEmail?.takeIf { it.isNotBlank() } ?: "เข้าสู่ระบบแล้ว",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = {
                  onDismiss()
                  onSignOut()
                },
                modifier = Modifier.testTag("sign_out_button"),
              ) {
                Text(
                  text = "ออกจากระบบ",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val ok = onSave(urlText)
          if (!ok) showError = true
        },
        modifier = Modifier.testTag("save_api_url_button"),
      ) {
        Text(text = stringResource(R.string.action_save_connect))
      }
    },
    dismissButton =
      if (canDismiss) {
        {
          TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancel_api_url_button")) {
            Text(text = stringResource(R.string.action_cancel))
          }
        }
      } else {
        null
      },
  )
}

@Composable
fun TextPromptDialog(
  title: String,
  label: String,
  initialValue: String = "",
  confirmLabel: String,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var value by remember(initialValue) { mutableStateOf(initialValue) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
    text = {
      OutlinedTextField(
        value = value,
        onValueChange = { value = it },
        label = { Text(text = label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("prompt_text_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = {
          if (value.isNotBlank()) {
            onConfirm(value.trim())
            onDismiss()
          }
        },
        enabled = value.isNotBlank(),
        modifier = Modifier.testTag("prompt_confirm_button"),
      ) {
        Text(text = confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
fun ConfirmActionDialog(
  title: String,
  message: String,
  confirmLabel: String,
  isDestructive: Boolean = false,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
    text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = {
          onConfirm()
          onDismiss()
        },
        colors =
          if (isDestructive) {
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            )
          } else {
            ButtonDefaults.buttonColors()
          },
        modifier = Modifier.testTag("confirm_dialog_button"),
      ) {
        Text(text = confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}
