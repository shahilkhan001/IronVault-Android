package com.ironvault.ui.components

import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPasteOff
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.ironvault.data.model.CredentialCategory
import com.ironvault.data.model.CustomCategory
import com.ironvault.data.model.DecryptedCredential
import com.ironvault.security.ClipboardBannerState
import com.ironvault.security.HealthFinding
import com.ironvault.security.HealthIssueType
import com.ironvault.security.VaultHealthReport
import com.ironvault.ui.state.CategoryGridItem
import com.ironvault.ui.theme.JetBrainsMonoFamily
import com.ironvault.ui.theme.VaultExtendedColors
import com.ironvault.ui.theme.VaultTheme

/**
 * Adds a subtle, energetic top radial ambient wash over the canvas so both Dark Midnight
 * and Light Porcelain themes feel open, modern, and alive instead of flat or cave-like.
 */
fun Modifier.vaultAmbientBackground(): Modifier = composed {
    val bg = MaterialTheme.colorScheme.background
    val ext = VaultTheme.extended
    val glowPrimary = ext.backgroundGlowTop
    val glowSecondary = ext.backgroundGlowSecondary
    this.drawBehind {
        drawRect(color = bg)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowPrimary.copy(alpha = if (ext.isDark) 0.58f else 0.72f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.15f, size.height * 0.04f),
                radius = size.maxDimension * 0.62f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowSecondary.copy(alpha = if (ext.isDark) 0.45f else 0.58f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.92f, size.height * 0.16f),
                radius = size.maxDimension * 0.52f
            )
        )
    }
}

fun categoryIcon(category: CredentialCategory): ImageVector = when (category) {
    CredentialCategory.INTERNET_BANKING -> Icons.Outlined.AccountBalance
    CredentialCategory.MOBILE_BANKING -> Icons.Outlined.PhoneAndroid
    CredentialCategory.ATM_CARDS -> Icons.Outlined.CreditCard
    CredentialCategory.EMAILS -> Icons.Outlined.Email
    CredentialCategory.APPS_SOCIAL -> Icons.Outlined.Apps
    CredentialCategory.WIFI_DEVICES -> Icons.Outlined.Wifi
    CredentialCategory.SECURE_NOTES -> Icons.Outlined.Description
}

@Composable
@ReadOnlyComposable
fun categoryAccentColor(category: CredentialCategory): Color =
    categoryAccentColor(category, VaultTheme.extended)

fun categoryAccentColor(category: CredentialCategory, ext: VaultExtendedColors): Color =
    when (category) {
        CredentialCategory.INTERNET_BANKING -> ext.cardAccentTeal
        CredentialCategory.MOBILE_BANKING -> ext.cardAccentMint
        CredentialCategory.ATM_CARDS -> ext.cardAccentAmber
        CredentialCategory.EMAILS -> ext.cardAccentBlue
        CredentialCategory.APPS_SOCIAL -> ext.cardAccentViolet
        CredentialCategory.WIFI_DEVICES -> ext.cardAccentEmerald
        CredentialCategory.SECURE_NOTES -> ext.cardAccentSlate
    }

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

data class CategoryAccentOption(
    val key: String,
    val label: String,
    val color: Color
)

val customCategoryIconChoices: List<CategoryIconOption> = listOf(
    CategoryIconOption("folder", "Folder", Icons.Outlined.Folder),
    CategoryIconOption("work", "Work", Icons.Outlined.WorkOutline),
    CategoryIconOption("wallet", "Wallet", Icons.Outlined.AccountBalanceWallet),
    CategoryIconOption("shopping", "Shopping", Icons.Outlined.ShoppingBag),
    CategoryIconOption("medical", "Health", Icons.Outlined.MedicalServices),
    CategoryIconOption("flight", "Travel", Icons.Outlined.Flight),
    CategoryIconOption("home", "Home", Icons.Outlined.Home),
    CategoryIconOption("school", "Education", Icons.Outlined.School),
    CategoryIconOption("key", "Keys", Icons.Outlined.Key),
    CategoryIconOption("cloud", "Cloud", Icons.Outlined.Cloud),
    CategoryIconOption("car", "Vehicle", Icons.Outlined.DirectionsCar),
    CategoryIconOption("badge", "ID Card", Icons.Outlined.Badge),
    CategoryIconOption("gaming", "Gaming", Icons.Outlined.SportsEsports),
    CategoryIconOption("media", "Media", Icons.Outlined.MusicNote),
    CategoryIconOption("bills", "Bills", Icons.AutoMirrored.Outlined.ReceiptLong)
)

@Composable
@ReadOnlyComposable
fun customCategoryAccentChoices(): List<CategoryAccentOption> {
    val ext = VaultTheme.extended
    return listOf(
        CategoryAccentOption("cyan", "Teal", ext.cardAccentTeal),
        CategoryAccentOption("amber", "Amber", ext.cardAccentAmber),
        CategoryAccentOption("blue", "Blue", ext.cardAccentBlue),
        CategoryAccentOption("violet", "Violet", ext.cardAccentViolet),
        CategoryAccentOption("emerald", "Emerald", ext.cardAccentEmerald),
        CategoryAccentOption("rose", "Rose", ext.cardAccentRose)
    )
}

fun customCategoryIcon(iconKey: String): ImageVector =
    customCategoryIconChoices.firstOrNull { it.key == iconKey }?.icon ?: Icons.Outlined.Folder

@Composable
@ReadOnlyComposable
fun customCategoryAccentColor(accentKey: String): Color =
    customCategoryAccentColor(accentKey, VaultTheme.extended)

fun customCategoryAccentColor(accentKey: String, ext: VaultExtendedColors): Color =
    when (accentKey) {
        "cyan", "teal" -> ext.cardAccentTeal
        "amber" -> ext.cardAccentAmber
        "blue" -> ext.cardAccentBlue
        "violet" -> ext.cardAccentViolet
        "emerald" -> ext.cardAccentEmerald
        "rose" -> ext.cardAccentRose
        "mint" -> ext.cardAccentMint
        "slate" -> ext.cardAccentSlate
        else -> ext.cardAccentTeal
    }

/** Resolves an optional user-chosen credential card accent stripe (null = Default). */
@Composable
@ReadOnlyComposable
fun credentialAccentStripeColor(accentKey: String): Color? {
    if (accentKey.isBlank()) return null
    return customCategoryAccentColor(accentKey)
}

@Composable
fun CategoryIconBadge(
    category: CredentialCategory,
    modifier: Modifier = Modifier,
    sizeDp: Int = 44
) {
    val accent = categoryAccentColor(category)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.10f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = categoryIcon(category),
            contentDescription = category.displayName,
            tint = accent,
            modifier = Modifier.size((sizeDp * 0.52f).dp)
        )
    }
}

@Composable
fun CustomCategoryIconBadge(
    customCategory: CustomCategory,
    modifier: Modifier = Modifier,
    sizeDp: Int = 44
) {
    val accent = customCategoryAccentColor(customCategory.accentKey)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.10f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = customCategoryIcon(customCategory.iconKey),
            contentDescription = customCategory.name,
            tint = accent,
            modifier = Modifier.size((sizeDp * 0.52f).dp)
        )
    }
}

@Composable
fun CustomOrBuiltInIconBadge(
    credential: DecryptedCredential,
    customCategoriesById: Map<String, CustomCategory>,
    modifier: Modifier = Modifier,
    sizeDp: Int = 44
) {
    val customCat = credential.customCategoryId?.let { customCategoriesById[it] }
    if (customCat != null) {
        CustomCategoryIconBadge(customCategory = customCat, modifier = modifier, sizeDp = sizeDp)
    } else {
        CategoryIconBadge(category = credential.category, modifier = modifier, sizeDp = sizeDp)
    }
}

@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable () -> Unit
) {
    val elevation = if (VaultTheme.extended.isDark) 0.dp else 1.dp
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        tonalElevation = elevation,
        shadowElevation = if (VaultTheme.extended.isDark) 0.dp else 2.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun OfflineStatusPill(
    text: String = "Offline Only",
    modifier: Modifier = Modifier
) {
    val ext = VaultTheme.extended
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = ext.verifiedContainer,
        border = BorderStroke(1.dp, ext.verified.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(ext.verified)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = ext.verified
            )
        }
    }
}

@Composable
fun VaultHealthScorePill(
    report: VaultHealthReport,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = VaultTheme.extended
    val tint = when {
        report.score >= 85 -> ext.verified
        report.score >= 60 -> ext.warning
        else -> ext.danger
    }
    val container = when {
        report.score >= 85 -> ext.verifiedContainer
        report.score >= 60 -> ext.warningContainer
        else -> ext.dangerContainer
    }
    Surface(
        onClick = onClick,
        modifier = modifier.testTag("vault_health_pill"),
        shape = CircleShape,
        color = container,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = "Vault Health score",
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "${report.score}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
        }
    }
}

@Composable
fun PasswordStrengthBar(
    score: Int,
    label: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val ext = VaultTheme.extended
    val targetProgress = (score.coerceIn(0, 4)) / 4f
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(220),
        label = "strength_progress"
    )
    val barColor by animateColorAsState(
        targetValue = when (score) {
            0 -> MaterialTheme.colorScheme.outlineVariant
            1 -> ext.danger
            2 -> ext.warning
            3 -> MaterialTheme.colorScheme.primary
            else -> ext.verified
        },
        animationSpec = tween(220),
        label = "strength_color"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = subtitle ?: "Strength",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = barColor
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
fun ClipboardCountdownBar(
    state: ClipboardBannerState,
    onClearNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = VaultTheme.extended
    AnimatedVisibility(
        visible = state.isActive,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        val progress = if (state.totalSeconds > 0) {
            state.secondsRemaining.toFloat() / state.totalSeconds.toFloat()
        } else 0f

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(14.dp),
            color = ext.warningContainer,
            border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.42f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPasteOff,
                        contentDescription = null,
                        tint = ext.warning,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.label} copied",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Clipboard clears in ${state.secondsRemaining}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.warning
                        )
                    }
                    TextButton(
                        onClick = onClearNow,
                        modifier = Modifier.testTag("clear_clipboard_banner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear clipboard now",
                            tint = ext.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Clear",
                            color = ext.warning,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = ext.warning,
                    trackColor = ext.warning.copy(alpha = 0.16f)
                )
            }
        }
    }
}

fun buildColorizedSecret(
    secret: String,
    digitColor: Color,
    symbolColor: Color,
    letterColor: Color
) = buildAnnotatedString {
    for (ch in secret) {
        val color = when {
            ch.isDigit() -> digitColor
            !ch.isLetterOrDigit() -> symbolColor
            else -> letterColor
        }
        withStyle(SpanStyle(color = color, fontFamily = JetBrainsMonoFamily)) {
            append(ch)
        }
    }
}

@Composable
fun VaultProtectionMiniTag(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = VaultTheme.extended.primaryBright,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VaultTheme.extended.primaryBright
            )
        }
    }
}

/**
 * Informational, non-blocking bottom sheet showing offline password/PIN hygiene insights.
 * Users can jump to edit any flagged entry OR freely ignore entries they intentionally keep.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultHealthBottomSheet(
    report: VaultHealthReport,
    onDismiss: () -> Unit,
    onEditEntry: (credentialId: String) -> Unit,
    onToggleIgnore: (credentialId: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = VaultTheme.extended
    val scoreColor = when {
        report.score >= 85 -> ext.verified
        report.score >= 60 -> ext.warning
        else -> ext.danger
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        HardenDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vault Health (Optional)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Purely informational — ignore any item you want to keep as-is.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scoreColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "${report.score}%",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Summary metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HealthMetricBox("Strong", report.strongCount, ext.verified, Modifier.weight(1f))
                HealthMetricBox("Weak", report.weakCount, ext.danger, Modifier.weight(1f))
                HealthMetricBox("Reused", report.reusedCount, ext.warning, Modifier.weight(1f))
                HealthMetricBox("Ignored", report.ignoredCount, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
            }

            if (report.activeFindings.isEmpty() && report.ignoredFindings.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ext.verifiedContainer,
                    border = BorderStroke(1.dp, ext.verified.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ext.verified
                        )
                        Text(
                            text = if (report.totalChecked == 0) {
                                "Add passwords or PINs to see offline strength tips."
                            } else {
                                "All checked passwords and PINs look strong and unique."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (report.activeFindings.isNotEmpty()) {
                        items(report.activeFindings, key = { "active_${it.credentialId}_${it.fieldLabel}_${it.issueType}" }) { finding ->
                            HealthFindingRow(
                                finding = finding,
                                onEdit = { onEditEntry(finding.credentialId) },
                                onToggleIgnore = { onToggleIgnore(finding.credentialId) }
                            )
                        }
                    }
                    if (report.ignoredFindings.isNotEmpty()) {
                        item(key = "ignored_header") {
                            Text(
                                text = "Ignored (${report.ignoredFindings.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(report.ignoredFindings, key = { "ignored_${it.credentialId}_${it.fieldLabel}_${it.issueType}" }) { finding ->
                            HealthFindingRow(
                                finding = finding,
                                onEdit = { onEditEntry(finding.credentialId) },
                                onToggleIgnore = { onToggleIgnore(finding.credentialId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthMetricBox(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HealthFindingRow(
    finding: HealthFinding,
    onEdit: () -> Unit,
    onToggleIgnore: () -> Unit
) {
    val ext = VaultTheme.extended
    val tint = when {
        finding.isIgnored -> MaterialTheme.colorScheme.onSurfaceVariant
        finding.issueType == HealthIssueType.REUSED_PASSWORD -> ext.warning
        else -> ext.danger
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, tint.copy(alpha = if (finding.isIgnored) 0.25f else 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = finding.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${finding.issueType.label} · ${finding.fieldLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tint
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = finding.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onToggleIgnore,
                    modifier = Modifier.testTag("health_ignore_${finding.credentialId}")
                ) {
                    Icon(
                        imageVector = if (finding.isIgnored) Icons.Rounded.Restore else Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (finding.isIgnored) "Restore" else "Ignore")
                }
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("health_edit_${finding.credentialId}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Adjust")
                }
            }
        }
    }
}

/**
 * Category selector sheet opened from the global "+" FAB on the Vault Grid.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerBottomSheet(
    categories: List<CategoryGridItem>,
    onDismiss: () -> Unit,
    onSelectCategory: (categoryKey: String) -> Unit,
    onCreateNewCategory: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        HardenDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Choose Category",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Text(
                text = "Pick where to save your new encrypted entry.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
            ) {
                items(categories, key = { it.key }) { item ->
                    val accent = if (item.custom != null) {
                        customCategoryAccentColor(item.custom.accentKey)
                    } else {
                        categoryAccentColor(item.builtIn!!)
                    }
                    Surface(
                        onClick = { onSelectCategory(item.key) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                        modifier = Modifier.testTag("picker_cat_${item.key}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (item.custom != null) {
                                CustomCategoryIconBadge(customCategory = item.custom, sizeDp = 38)
                            } else {
                                CategoryIconBadge(category = item.builtIn!!, sizeDp = 38)
                            }
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                item(key = "new_custom_cat") {
                    Surface(
                        onClick = onCreateNewCategory,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("picker_new_category")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "New category",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "New Category",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MoveCategoryDialog(
    selectedCount: Int,
    categories: List<CategoryGridItem>,
    onDismiss: () -> Unit,
    onMoveTo: (targetCategoryKey: String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = "Move $selectedCount ${if (selectedCount == 1) "entry" else "entries"}",
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            HardenDialogWindow()
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(categories, key = { it.key }) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onMoveTo(item.key) },
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (item.custom != null) {
                                CustomCategoryIconBadge(customCategory = item.custom, sizeDp = 34)
                            } else {
                                CategoryIconBadge(category = item.builtIn!!, sizeDp = 34)
                            }
                            Text(
                                text = item.fullDisplayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

/**
 * Hardens Compose dialog windows (which do not always inherit MainActivity's window flags)
 * against screenshots/recents capture and third-party Autofill overlays.
 */
@Composable
fun HardenDialogWindow() {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.decorView.importantForAutofill =
                View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
    }
}
