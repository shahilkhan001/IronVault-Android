package com.ironvault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ironvault.data.model.CustomCategory
import com.ironvault.ui.screens.obsidianFieldColors
import com.ironvault.ui.theme.VaultTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomCategoryDialog(
    existing: CustomCategory? = null,
    existingNamesLower: Set<String> = emptySet(),
    linkedEntryCount: Int = 0,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, accentKey: String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var iconKey by remember(existing?.id) { mutableStateOf(existing?.iconKey ?: "folder") }
    var accentKey by remember(existing?.id) { mutableStateOf(existing?.accentKey ?: "cyan") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val ext = VaultTheme.extended
    val activeAccent = customCategoryAccentColor(accentKey)
    val accentChoices = customCategoryAccentChoices()

    if (confirmDelete && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Delete \"${existing.name}\"?", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                HardenDialogWindow()
                Text(
                    if (linkedEntryCount > 0) {
                        "$linkedEntryCount saved ${if (linkedEntryCount == 1) "entry" else "entries"} will be safely moved to Secure Notes. Nothing will be erased."
                    } else {
                        "This empty custom category will be removed."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ext.danger),
                    modifier = Modifier.testTag("confirm_delete_custom_category_button")
                ) {
                    Text("Delete Category")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(activeAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = customCategoryIcon(iconKey),
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (existing != null) "Edit Category" else "New Custom Category",
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            HardenDialogWindow()
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 24) {
                            name = it
                            error = null
                        }
                    },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Crypto, Taxes, Work", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_category_name_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Icon",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customCategoryIconChoices.forEach { option ->
                            val selected = option.key == iconKey
                            Surface(
                                onClick = { iconKey = option.key },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) activeAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) activeAccent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .semantics { contentDescription = "${option.label} icon" }
                                    .testTag("custom_cat_icon_${option.key}")
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = option.label,
                                        tint = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Accent Color",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        accentChoices.chunked(3).forEach { rowChoices ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                rowChoices.forEach { option ->
                                    val selected = option.key == accentKey
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { accentKey = option.key }
                                            .semantics { contentDescription = "${option.label} color" }
                                            .testTag("custom_cat_color_${option.key}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .requiredSize(32.dp)
                                                .clip(CircleShape)
                                                .background(option.color)
                                                .border(
                                                    width = if (selected) 2.dp else 0.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = ext.danger),
                        modifier = Modifier
                            .align(Alignment.Start)
                            .testTag("custom_category_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(18.dp)
                        )
                        Text("Delete Category")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    val lower = trimmed.lowercase()
                    val isDuplicate = lower != existing?.name?.trim()?.lowercase() &&
                            existingNamesLower.contains(lower)
                    when {
                        trimmed.isEmpty() -> error = "Enter a category name."
                        trimmed.length < 2 -> error = "Use at least 2 characters."
                        isDuplicate -> error = "That category name already exists."
                        else -> onSave(trimmed, iconKey, accentKey)
                    }
                },
                modifier = Modifier.testTag("custom_category_save_button")
            ) {
                Text(if (existing != null) "Save" else "Create", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
