package com.ironvault.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ironvault.data.model.CredentialField
import com.ironvault.data.model.CustomCategory
import com.ironvault.data.model.DecryptedCredential
import com.ironvault.security.HealthFinding
import com.ironvault.ui.components.CustomOrBuiltInIconBadge
import com.ironvault.ui.components.HardenDialogWindow
import com.ironvault.ui.components.ObsidianCard
import com.ironvault.ui.components.buildColorizedSecret
import com.ironvault.ui.components.credentialAccentStripeColor
import com.ironvault.ui.components.vaultAmbientBackground
import com.ironvault.ui.theme.JetBrainsMonoFamily
import com.ironvault.ui.theme.VaultTheme
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CredentialDetailScreen(
    credential: DecryptedCredential,
    customCategoriesById: Map<String, CustomCategory> = emptyMap(),
    healthFindings: List<HealthFinding> = emptyList(),
    onIgnoreHealth: () -> Unit = {},
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onCopy: (label: String, value: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val ext = VaultTheme.extended
    val haptics = LocalHapticFeedback.current
    val categoryDisplayName = remember(credential, customCategoriesById) {
        credential.categoryDisplayName(customCategoriesById.mapValues { it.value.name })
    }
    val stripeColor = credentialAccentStripeColor(credential.payload.accentKey)
    val revealedFields = remember(credential.id) { mutableStateMapOf<String, Boolean>() }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Auto-remask any revealed secret after 20 seconds
    val anyRevealed = revealedFields.values.any { it }
    LaunchedEffect(anyRevealed, revealedFields.hashCode()) {
        if (anyRevealed) {
            delay(20_000L)
            revealedFields.clear()
        }
    }

    val updatedText = remember(credential.updatedAt) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(credential.updatedAt))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .vaultAmbientBackground(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to vault",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = categoryDisplayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("detail_favorite_button")
                ) {
                    Icon(
                        imageVector = if (credential.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Toggle favorite",
                        tint = if (credential.isFavorite) ext.warning else ext.mutedText
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("detail_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit credential",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.testTag("detail_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete credential",
                        tint = ext.danger
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero title card
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = stripeColor?.copy(alpha = 0.5f)
                        ?: MaterialTheme.colorScheme.outlineVariant
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CustomOrBuiltInIconBadge(
                                credential = credential,
                                customCategoriesById = customCategoriesById,
                                sizeDp = 52
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = credential.payload.title.ifBlank { categoryDisplayName },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Updated $updatedText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (credential.payload.tags.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val tagColor = stripeColor ?: MaterialTheme.colorScheme.primary
                                credential.payload.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = tagColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, tagColor.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tagColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Optional, non-blocking health tip if active findings exist
                if (healthFindings.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ext.warningContainer,
                        border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = ext.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = healthFindings.first().issueType.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Optional tip: ${healthFindings.first().detail}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onIgnoreHealth,
                                modifier = Modifier.testTag("detail_ignore_health_button")
                            ) {
                                Text("Ignore", color = ext.warning)
                            }
                        }
                    }
                }

                // Fields
                val nonEmptyFields = credential.payload.fields.filter { it.value.isNotBlank() }
                if (nonEmptyFields.isEmpty() && credential.payload.notes.isBlank()) {
                    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No fields saved yet. Tap Edit to add credentials.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    nonEmptyFields.forEach { field ->
                        DetailFieldRow(
                            field = field,
                            isRevealed = !field.isSecret || (revealedFields[field.id] == true),
                            onToggleReveal = {
                                val next = !(revealedFields[field.id] ?: false)
                                revealedFields[field.id] = next
                            },
                            onCopy = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopy(field.label, field.value)
                            }
                        )
                    }
                }

                // Notes card
                if (credential.payload.notes.isNotBlank()) {
                    var noteRevealed by remember(credential.id) { mutableStateOf(false) }
                    LaunchedEffect(noteRevealed) {
                        if (noteRevealed) {
                            delay(20_000L)
                            noteRevealed = false
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Encrypted Notes",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { noteRevealed = !noteRevealed }) {
                                    Icon(
                                        imageVector = if (noteRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (noteRevealed) "Hide notes" else "Reveal notes",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCopy("Notes", credential.payload.notes)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy notes",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (noteRevealed) credential.payload.notes else "••••••••••••••••••••",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = if (noteRevealed) MaterialTheme.typography.bodyMedium.fontFamily else JetBrainsMonoFamily
                                ),
                                color = if (noteRevealed) MaterialTheme.colorScheme.onSurface else ext.mutedText,
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Delete credential?", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                HardenDialogWindow()
                Text(
                    "\"${credential.payload.title}\" will be permanently removed from your encrypted local vault.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ext.danger),
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun DetailFieldRow(
    field: CredentialField,
    isRevealed: Boolean,
    onToggleReveal: () -> Unit,
    onCopy: () -> Unit
) {
    val ext = VaultTheme.extended
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = field.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                AnimatedContent(
                    targetState = isRevealed,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "field_reveal"
                ) { shown ->
                    if (shown) {
                        if (field.isSecret) {
                            Text(
                                text = buildColorizedSecret(
                                    secret = field.value,
                                    digitColor = ext.digitChar,
                                    symbolColor = ext.symbolChar,
                                    letterColor = MaterialTheme.colorScheme.onSurface
                                ),
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        } else {
                            Text(
                                text = field.value,
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        Text(
                            text = "•".repeat(field.value.length.coerceIn(8, 16)),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = ext.mutedText
                        )
                    }
                }
            }
            if (field.isSecret) {
                IconButton(
                    onClick = onToggleReveal,
                    modifier = Modifier.testTag("reveal_field_${field.id}")
                ) {
                    Icon(
                        imageVector = if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (isRevealed) "Hide ${field.label}" else "Reveal ${field.label}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("copy_field_${field.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy ${field.label}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
