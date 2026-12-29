package com.ironvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ContentPasteOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ironvault.data.model.CustomCategory
import com.ironvault.security.VaultCrypto
import com.ironvault.security.VaultHealthReport
import com.ironvault.ui.components.CustomCategoryIconBadge
import com.ironvault.ui.components.HardenDialogWindow
import com.ironvault.ui.components.ObsidianCard
import com.ironvault.ui.components.PasswordStrengthBar
import com.ironvault.ui.components.vaultAmbientBackground
import com.ironvault.ui.state.IdleAutoLockOption
import com.ironvault.ui.state.PendingBackupImport
import com.ironvault.ui.theme.JetBrainsMonoFamily
import com.ironvault.ui.theme.VaultTheme
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecuritySettingsScreen(
    credentialCount: Int,
    customCategories: List<CustomCategory> = emptyList(),
    categoryCounts: Map<String, Int> = emptyMap(),
    isDarkMode: Boolean = true,
    healthReport: VaultHealthReport,
    biometricSupported: Boolean,
    biometricEnabled: Boolean,
    idleAutoLockSeconds: Int = IdleAutoLockOption.DEFAULT_SECONDS,
    isBusy: Boolean,
    pendingImport: PendingBackupImport?,
    onSetDarkMode: (Boolean) -> Unit = {},
    onOpenHealthSheet: () -> Unit = {},
    onToggleBiometric: (enable: Boolean) -> Unit,
    onSelectIdleAutoLockSeconds: (Int) -> Unit = {},
    onChangeMasterPassword: (current: String, newPw: String, confirm: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onAddCustomCategory: () -> Unit = {},
    onEditCustomCategory: (CustomCategory) -> Unit = {},
    onRequestExportBackup: (backupPassword: String) -> Unit,
    onRequestImportBackup: () -> Unit,
    onCommitImport: (replaceExisting: Boolean) -> Unit,
    onCancelImport: () -> Unit,
    onClearClipboardNow: () -> Unit,
    onWipeVault: (currentPassword: String, confirmation: String, onResult: (Boolean, String) -> Unit) -> Unit
) {
    val ext = VaultTheme.extended
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }

    var unlockExpanded by rememberSaveable { mutableStateOf(false) }
    var backupExpanded by rememberSaveable { mutableStateOf(false) }
    var dangerExpanded by rememberSaveable { mutableStateOf(false) }

    val activeIdleOption = IdleAutoLockOption.fromSeconds(idleAutoLockSeconds)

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Security",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Appearance Card: Dark / Light Mode Toggle
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isDarkMode) "Midnight Studio (Dark)" else "Porcelain Studio (Light)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { onSetDarkMode(true) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDarkMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isDarkMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("settings_theme_dark")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DarkMode,
                                    contentDescription = "Dark theme",
                                    tint = if (isDarkMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Dark",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isDarkMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            onClick = { onSetDarkMode(false) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (!isDarkMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (!isDarkMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("settings_theme_light")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LightMode,
                                    contentDescription = "Light theme",
                                    tint = if (!isDarkMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Light",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (!isDarkMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Optional Vault Health Summary Card (strictly informational)
            val healthColor = when {
                healthReport.score >= 85 -> ext.verified
                healthReport.score >= 60 -> ext.warning
                else -> ext.danger
            }
            ObsidianCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenHealthSheet)
                    .testTag("settings_health_card"),
                borderColor = healthColor.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HealthAndSafety,
                        contentDescription = null,
                        tint = healthColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vault Health (Optional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val detailLine = when {
                            healthReport.totalChecked == 0 -> "No passwords or PINs to check yet"
                            healthReport.activeFindings.isEmpty() -> "All active entries look strong & unique"
                            else -> "${healthReport.weakCount} weak · ${healthReport.reusedCount} reused · tap to review or ignore"
                        }
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${healthReport.score}%",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = healthColor
                    )
                }
            }

            // Active Privacy Shields Card
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Active Privacy Shields", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    ShieldStatusRow(Icons.Outlined.WifiOff, "Network Access", "Blocked (0 permissions)")
                    ShieldStatusRow(Icons.Rounded.CloudOff, "Android Cloud Backup", "Disabled")
                    ShieldStatusRow(Icons.Outlined.NoPhotography, "Screenshots & Recents", "Blocked (FLAG_SECURE)")
                    ShieldStatusRow(Icons.Outlined.LockClock, "Auto-Lock on Exit", "Immediate (keeps screen)")
                    ShieldStatusRow(
                        icon = Icons.Outlined.Timer,
                        label = "Auto-Lock When Idle",
                        status = if (activeIdleOption == IdleAutoLockOption.NEVER) "Off (exit only)" else activeIdleOption.shortLabel,
                        active = activeIdleOption != IdleAutoLockOption.NEVER
                    )
                    ShieldStatusRow(Icons.Outlined.ContentPasteOff, "Clipboard Auto-Clear", "30 seconds")
                }
            }

            // Unlock & Authentication (collapsible)
            val unlockSummary = buildString {
                append(if (biometricEnabled && biometricSupported) "Biometric on" else "Password only")
                append(" · Idle: ")
                append(activeIdleOption.shortLabel)
            }
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CollapsibleCardHeader(
                        title = "Unlock & Authentication",
                        summary = unlockSummary,
                        expanded = unlockExpanded,
                        onToggle = { unlockExpanded = !unlockExpanded },
                        testTag = "settings_toggle_unlock_card"
                    )
                    AnimatedVisibility(
                        visible = unlockExpanded,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Fingerprint,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Biometric Unlock", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = if (biometricSupported) {
                                            "Hardware-bound Android Keystore protection"
                                        } else {
                                            "Enroll a strong biometric in device Settings"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = biometricEnabled && biometricSupported,
                                    enabled = biometricSupported,
                                    onCheckedChange = onToggleBiometric,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                        uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.testTag("settings_biometric_switch")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Idle Auto-Lock",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Locks vault after inactivity even while your screen stays on",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IdleAutoLockOption.entries.forEach { option ->
                                        val selected = option.seconds == activeIdleOption.seconds
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectIdleAutoLockSeconds(option.seconds) },
                                            label = {
                                                Text(
                                                    text = option.shortLabel,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                            ),
                                            modifier = Modifier.testTag("settings_idle_lock_${option.seconds}")
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showChangePasswordDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_change_password_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Change Master Password", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Custom Categories
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Custom Categories", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "Category names are encrypted offline with your vault key and included in .ivault backups. Deleting a category moves its entries safely to Secure Notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (customCategories.isEmpty()) {
                        Text(
                            text = "No custom categories created yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        customCategories.forEach { cat ->
                            val count = categoryCounts[cat.id] ?: 0
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CustomCategoryIconBadge(customCategory = cat, sizeDp = 36)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$count ${if (count == 1) "entry" else "entries"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onEditCustomCategory(cat) },
                                        modifier = Modifier.testTag("settings_edit_category_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit ${cat.name}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onAddCustomCategory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_add_custom_category_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add Custom Category", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Offline Encrypted Backups (collapsible)
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CollapsibleCardHeader(
                        title = "Offline Encrypted Backups",
                        summary = "$credentialCount ${if (credentialCount == 1) "entry" else "entries"} · Local .ivault file",
                        expanded = backupExpanded,
                        onToggle = { backupExpanded = !backupExpanded },
                        testTag = "settings_toggle_backup_card"
                    )
                    AnimatedVisibility(
                        visible = backupExpanded,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Export a password-encrypted .ivault file including your custom categories, card colors, tags, and sort order.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showExportDialog = true },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_export_backup_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Export Encrypted Backup ($credentialCount)", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onRequestImportBackup,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_import_backup_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Outlined.FileUpload, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Import Encrypted Backup", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Danger Zone (collapsible)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = ext.dangerContainer.copy(alpha = if (ext.isDark) 0.58f else 0.72f),
                border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CollapsibleCardHeader(
                        title = "Quick Actions & Danger Zone",
                        summary = "Clear clipboard or erase vault",
                        expanded = dangerExpanded,
                        onToggle = { dangerExpanded = !dangerExpanded },
                        testTag = "settings_toggle_danger_card"
                    )
                    AnimatedVisibility(
                        visible = dangerExpanded,
                        enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onClearClipboardNow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_clear_clipboard_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Outlined.ContentPasteOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Clear Clipboard Now", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { showWipeDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_wipe_vault_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.danger)
                            ) {
                                Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Erase Entire Vault", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(84.dp))
        }
    }

    if (showChangePasswordDialog) {
        ChangeMasterPasswordDialog(
            onDismiss = { showChangePasswordDialog = false },
            onSubmit = { cur, next, confirm, cb ->
                onChangeMasterPassword(cur, next, confirm) { ok, msg ->
                    if (ok) showChangePasswordDialog = false
                    cb(ok, msg)
                }
            }
        )
    }

    if (showExportDialog) {
        ExportBackupPasswordDialog(
            onDismiss = { showExportDialog = false },
            onConfirm = { pw ->
                showExportDialog = false
                onRequestExportBackup(pw)
            }
        )
    }

    if (showWipeDialog) {
        WipeVaultDialog(
            onDismiss = { showWipeDialog = false },
            onConfirm = { pw, phrase, cb ->
                onWipeVault(pw, phrase) { ok, msg ->
                    if (ok) showWipeDialog = false
                    cb(ok, msg)
                }
            }
        )
    }

    if (pendingImport != null) {
        val dateText = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(pendingImport.backup.exportedAt))
        AlertDialog(
            onDismissRequest = onCancelImport,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Backup Ready to Restore", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                HardenDialogWindow()
                val catSummary = if (pendingImport.backup.customCategories.isNotEmpty()) {
                    " and ${pendingImport.backup.customCategories.size} custom ${if (pendingImport.backup.customCategories.size == 1) "category" else "categories"}"
                } else ""
                Text(
                    "Verified ${pendingImport.backup.credentials.size} encrypted credentials$catSummary exported on $dateText.\n\nChoose Merge to keep existing entries and update matching IDs, or Replace to swap the vault completely.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { onCommitImport(false) }) {
                    Text("Merge", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = onCancelImport) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onCommitImport(true) }) {
                        Text("Replace All", color = ext.danger)
                    }
                }
            }
        )
    }
}

@Composable
private fun CollapsibleCardHeader(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "chevron_rotation"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics {
                contentDescription = if (expanded) "Collapse $title" else "Expand $title"
            }
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            if (!expanded) {
                Spacer(Modifier.height(2.dp))
                Text(text = summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(22.dp)
                .rotate(chevronRotation)
        )
    }
}

@Composable
private fun ShieldStatusRow(
    icon: ImageVector,
    label: String,
    status: String,
    active: Boolean = true
) {
    val statusColor = if (active) VaultTheme.extended.verified else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        if (active) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = statusColor, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text = status, style = MaterialTheme.typography.labelSmall, color = statusColor)
    }
}

@Composable
private fun ChangeMasterPasswordDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, (Boolean, String) -> Unit) -> Unit
) {
    val ext = VaultTheme.extended
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val strength = remember(next) { VaultCrypto.analyzePasswordStrength(next) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Change Master Password", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            HardenDialogWindow()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = current,
                    onValueChange = { current = it; error = null },
                    label = { Text("Current Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )
                OutlinedTextField(
                    value = next,
                    onValueChange = { next = it; error = null },
                    label = { Text("New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )
                PasswordStrengthBar(score = strength.score, label = strength.label)
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; error = null },
                    label = { Text("Confirm New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )
                if (!error.isNullOrBlank()) {
                    Text(error.orEmpty(), color = ext.danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSubmit(current, next, confirm) { ok, msg -> if (!ok) error = msg }
            }) {
                Text("Update", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@Composable
private fun ExportBackupPasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val ext = VaultTheme.extended
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val strength = remember(password) { VaultCrypto.analyzePasswordStrength(password) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Set Backup Password", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            HardenDialogWindow()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Your .ivault backup file is encrypted separately with this password. Remember it to restore later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text("Backup Password (8+ chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )
                PasswordStrengthBar(score = strength.score, label = strength.label)
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; error = null },
                    label = { Text("Confirm Backup Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )
                if (!error.isNullOrBlank()) {
                    Text(error.orEmpty(), color = ext.danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    password.length < 8 -> error = "Use at least 8 characters."
                    password != confirm -> error = "Backup passwords do not match."
                    else -> onConfirm(password)
                }
            }) {
                Text("Choose Location", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@Composable
private fun WipeVaultDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, (Boolean, String) -> Unit) -> Unit
) {
    val ext = VaultTheme.extended
    var password by remember { mutableStateOf("") }
    var phrase by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Erase Entire Vault?", color = ext.danger) },
        text = {
            HardenDialogWindow()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "This permanently deletes all encrypted entries and resets IronVault on this device. Export a backup first if needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text("Current Master Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )
                OutlinedTextField(
                    value = phrase,
                    onValueChange = { phrase = it; error = null },
                    label = { Text("Type ERASE to confirm") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )
                if (!error.isNullOrBlank()) {
                    Text(error.orEmpty(), color = ext.danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(password, phrase) { ok, msg -> if (!ok) error = msg } },
                colors = ButtonDefaults.textButtonColors(contentColor = ext.danger)
            ) {
                Text("Erase Forever")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}
