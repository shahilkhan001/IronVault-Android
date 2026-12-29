package com.ironvault.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.ironvault.R
import com.ironvault.data.model.CustomCategory
import com.ironvault.data.model.DecryptedCredential
import com.ironvault.security.VaultHealthReport
import com.ironvault.ui.components.CategoryIconBadge
import com.ironvault.ui.components.CustomCategoryIconBadge
import com.ironvault.ui.components.CustomOrBuiltInIconBadge
import com.ironvault.ui.components.HardenDialogWindow
import com.ironvault.ui.components.MoveCategoryDialog
import com.ironvault.ui.components.VaultHealthScorePill
import com.ironvault.ui.components.categoryAccentColor
import com.ironvault.ui.components.credentialAccentStripeColor
import com.ironvault.ui.components.customCategoryAccentColor
import com.ironvault.ui.components.vaultAmbientBackground
import com.ironvault.ui.state.CategoryGridItem
import com.ironvault.ui.state.VaultHomeFilter
import com.ironvault.ui.state.VaultViewModel
import com.ironvault.ui.theme.JetBrainsMonoFamily
import com.ironvault.ui.theme.VaultTheme
import kotlin.math.roundToInt

@Composable
fun VaultHomeScreen(
    allCredentials: List<DecryptedCredential>,
    filteredCredentials: List<DecryptedCredential>,
    customCategories: List<CustomCategory>,
    categoryGridItems: List<CategoryGridItem>,
    recentCredentialIds: List<String>,
    openedCategoryKey: String?,
    filter: VaultHomeFilter,
    healthReport: VaultHealthReport,
    onSearchChange: (String) -> Unit,
    onOpenCategory: (String?) -> Unit,
    onOpenHealthSheet: () -> Unit,
    onAddCustomCategory: () -> Unit,
    onEditCustomCategory: (CustomCategory) -> Unit,
    onReorderCategoryGrid: (List<String>) -> Unit,
    onReorderCredentials: (List<String>) -> Unit,
    onOpenCredential: (DecryptedCredential) -> Unit,
    onToggleFavorite: (DecryptedCredential) -> Unit,
    onQuickCopy: (label: String, value: String) -> Unit,
    onBatchFavorite: (ids: Set<String>, isFavorite: Boolean) -> Unit,
    onBatchMove: (ids: Set<String>, targetCategoryKey: String) -> Unit,
    onBatchDelete: (ids: Set<String>) -> Unit,
    onLockNow: () -> Unit
) {
    val ext = VaultTheme.extended
    val customCategoriesById = remember(customCategories) {
        customCategories.associateBy { it.id }
    }
    val customCategoryNames = remember(customCategories) {
        customCategories.associate { it.id to it.name }
    }

    var searchExpanded by remember { mutableStateOf(filter.searchQuery.isNotBlank()) }
    LaunchedEffect(filter.searchQuery) {
        if (filter.searchQuery.isNotBlank()) searchExpanded = true
    }

    // Multi-select state
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    val isSelectionMode = selectedIds.isNotEmpty()

    // Clear selection when changing category or switching to grid
    LaunchedEffect(openedCategoryKey) {
        selectedIds = emptySet()
    }

    val isListMode = openedCategoryKey != null || filter.searchQuery.isNotBlank()

    BackHandler(enabled = isSelectionMode || isListMode || searchExpanded) {
        when {
            isSelectionMode -> selectedIds = emptySet()
            filter.searchQuery.isNotBlank() -> {
                onSearchChange("")
                searchExpanded = false
            }
            searchExpanded -> searchExpanded = false
            openedCategoryKey != null -> onOpenCategory(null)
        }
    }

    val activeCategoryItem = remember(openedCategoryKey, categoryGridItems) {
        openedCategoryKey?.let { key -> categoryGridItems.firstOrNull { it.key == key } }
    }

    val headerTitle = when {
        filter.searchQuery.isNotBlank() && openedCategoryKey == null -> "Search Results"
        openedCategoryKey == VaultViewModel.CATEGORY_KEY_FAVORITES -> "Favorites"
        openedCategoryKey == VaultViewModel.CATEGORY_KEY_RECENT -> "Recently Viewed"
        openedCategoryKey == VaultViewModel.CATEGORY_KEY_ALL -> "All Credentials"
        activeCategoryItem != null -> activeCategoryItem.fullDisplayName
        else -> "IronVault"
    }

    val favoritesList = remember(allCredentials) { allCredentials.filter { it.isFavorite } }
    val recentList = remember(allCredentials, recentCredentialIds) {
        val byId = allCredentials.associateBy { it.id }
        recentCredentialIds.mapNotNull { byId[it] }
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
                .widthIn(max = 720.dp)
        ) {
            // Top bar: switches smoothly to Contextual Multi-Select bar when selecting
            if (isSelectionMode) {
                MultiSelectTopBar(
                    selectedCount = selectedIds.size,
                    allVisibleSelected = filteredCredentials.isNotEmpty() &&
                            filteredCredentials.all { it.id in selectedIds },
                    anyUnfavorited = filteredCredentials
                        .filter { it.id in selectedIds }
                        .any { !it.isFavorite },
                    onClearSelection = { selectedIds = emptySet() },
                    onToggleSelectAll = {
                        val allIds = filteredCredentials.map { it.id }.toSet()
                        selectedIds = if (allIds.all { it in selectedIds }) emptySet() else allIds
                    },
                    onToggleFavoriteSelected = {
                        val shouldFavorite = filteredCredentials
                            .filter { it.id in selectedIds }
                            .any { !it.isFavorite }
                        onBatchFavorite(selectedIds, shouldFavorite)
                        selectedIds = emptySet()
                    },
                    onMoveSelected = { showMoveDialog = true },
                    onDeleteSelected = { showBatchDeleteConfirm = true }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = if (isListMode) 6.dp else 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isListMode) {
                        IconButton(
                            onClick = {
                                if (filter.searchQuery.isNotBlank() && openedCategoryKey == null) {
                                    onSearchChange("")
                                    searchExpanded = false
                                } else {
                                    onOpenCategory(null)
                                }
                            },
                            modifier = Modifier.testTag("vault_back_to_grid_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to categories",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleText = if (isListMode) {
                            "${filteredCredentials.size} ${if (filteredCredentials.size == 1) "entry" else "entries"}"
                        } else {
                            "${allCredentials.size} encrypted · Offline only"
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!isListMode && allCredentials.isNotEmpty()) {
                        VaultHealthScorePill(
                            report = healthReport,
                            onClick = onOpenHealthSheet,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (searchExpanded && filter.searchQuery.isNotBlank()) {
                                onSearchChange("")
                            }
                            searchExpanded = !searchExpanded
                        },
                        modifier = Modifier.testTag("vault_search_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Outlined.Search,
                            contentDescription = if (searchExpanded) "Close search" else "Search vault",
                            tint = if (searchExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isListMode && activeCategoryItem?.custom != null) {
                        IconButton(
                            onClick = { onEditCustomCategory(activeCategoryItem.custom) },
                            modifier = Modifier.testTag("vault_edit_open_category_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit category",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!isListMode) {
                        IconButton(
                            onClick = onLockNow,
                            modifier = Modifier.testTag("vault_lock_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Lock vault now",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Expandable Search bar
            AnimatedVisibility(
                visible = searchExpanded && !isSelectionMode,
                enter = expandVertically(tween(180)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
            ) {
                OutlinedTextField(
                    value = filter.searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("vault_search_input"),
                    placeholder = {
                        Text(
                            text = if (openedCategoryKey != null) {
                                "Search in $headerTitle…"
                            } else {
                                "Search title, email, tags, or last 4…"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = if (filter.searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianFieldColors()
                )
            }

            if (!isListMode) {
                // ---- VAULT HOME: QUICK STRIP + 2-COLUMN DRAGGABLE CATEGORY GRID ----
                VaultCategoryGridContent(
                    allCount = allCredentials.size,
                    favorites = favoritesList,
                    recent = recentList,
                    categories = categoryGridItems,
                    customCategoriesById = customCategoriesById,
                    onOpenCredential = onOpenCredential,
                    onOpenCategory = onOpenCategory,
                    onAddCustomCategory = onAddCustomCategory,
                    onEditCustomCategory = onEditCustomCategory,
                    onReorderGrid = onReorderCategoryGrid
                )
            } else {
                // ---- OPENED CATEGORY OR SEARCH RESULTS: TOP-TO-BOTTOM DRAGGABLE LIST ----
                val canReorder = filter.searchQuery.isBlank() &&
                        !isSelectionMode &&
                        openedCategoryKey != VaultViewModel.CATEGORY_KEY_RECENT &&
                        filteredCredentials.size > 1
                if (filteredCredentials.isEmpty()) {
                    EmptyVaultState(
                        hasSearchOrFilter = filter.searchQuery.isNotBlank(),
                        categoryName = headerTitle,
                        onClearFilters = { onSearchChange("") }
                    )
                } else {
                    DraggableCredentialList(
                        credentials = filteredCredentials,
                        customCategoriesById = customCategoriesById,
                        customCategoryNames = customCategoryNames,
                        flaggedIds = healthReport.flaggedCredentialIds,
                        selectedIds = selectedIds,
                        canReorder = canReorder,
                        onReorder = onReorderCredentials,
                        onOpen = { cred ->
                            if (isSelectionMode) {
                                selectedIds = if (cred.id in selectedIds) selectedIds - cred.id else selectedIds + cred.id
                            } else {
                                onOpenCredential(cred)
                            }
                        },
                        onLongPress = { cred ->
                            selectedIds = if (cred.id in selectedIds) selectedIds - cred.id else selectedIds + cred.id
                        },
                        onQuickCopy = onQuickCopy
                    )
                }
            }
        }
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Text(
                    "Delete ${selectedIds.size} ${if (selectedIds.size == 1) "entry" else "entries"}?",
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                HardenDialogWindow()
                Text(
                    "Selected credentials will be permanently deleted from your encrypted local vault.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toDelete = selectedIds
                        showBatchDeleteConfirm = false
                        selectedIds = emptySet()
                        onBatchDelete(toDelete)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ext.danger),
                    modifier = Modifier.testTag("confirm_batch_delete_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showMoveDialog) {
        MoveCategoryDialog(
            selectedCount = selectedIds.size,
            categories = categoryGridItems,
            onDismiss = { showMoveDialog = false },
            onMoveTo = { targetKey ->
                val toMove = selectedIds
                showMoveDialog = false
                selectedIds = emptySet()
                onBatchMove(toMove, targetKey)
            }
        )
    }
}

@Composable
private fun MultiSelectTopBar(
    selectedCount: Int,
    allVisibleSelected: Boolean,
    anyUnfavorited: Boolean,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onToggleFavoriteSelected: () -> Unit,
    onMoveSelected: () -> Unit,
    onDeleteSelected: () -> Unit
) {
    val ext = VaultTheme.extended
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClearSelection,
                modifier = Modifier.testTag("multiselect_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Exit selection",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onToggleSelectAll,
                modifier = Modifier.testTag("multiselect_select_all_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelectAll,
                    contentDescription = if (allVisibleSelected) "Deselect all" else "Select all",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(
                onClick = onToggleFavoriteSelected,
                modifier = Modifier.testTag("multiselect_favorite_button")
            ) {
                Icon(
                    imageVector = if (anyUnfavorited) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (anyUnfavorited) "Mark favorite" else "Remove favorite",
                    tint = ext.warning
                )
            }
            IconButton(
                onClick = onMoveSelected,
                modifier = Modifier.testTag("multiselect_move_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                    contentDescription = "Move to category",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(
                onClick = onDeleteSelected,
                modifier = Modifier.testTag("multiselect_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete selected",
                    tint = ext.danger
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultCategoryGridContent(
    allCount: Int,
    favorites: List<DecryptedCredential>,
    recent: List<DecryptedCredential>,
    categories: List<CategoryGridItem>,
    customCategoriesById: Map<String, CustomCategory>,
    onOpenCredential: (DecryptedCredential) -> Unit,
    onOpenCategory: (String) -> Unit,
    onAddCustomCategory: () -> Unit,
    onEditCustomCategory: (CustomCategory) -> Unit,
    onReorderGrid: (List<String>) -> Unit
) {
    val ext = VaultTheme.extended
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var workingCategories by remember { mutableStateOf(categories) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOriginX by remember { mutableFloatStateOf(0f) }
    var dragOriginY by remember { mutableFloatStateOf(0f) }
    var dragTotalX by remember { mutableFloatStateOf(0f) }
    var dragTotalY by remember { mutableFloatStateOf(0f) }

    val latestCategories by rememberUpdatedState(categories)
    val latestOnReorderGrid by rememberUpdatedState(onReorderGrid)

    LaunchedEffect(categories) {
        if (draggingKey == null) {
            workingCategories = categories
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = draggingKey == null,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Compact Favorites & Recently Viewed quick pills (never duplicates or clusters the screen)
        if (favorites.isNotEmpty() || recent.isNotEmpty()) {
            item(key = "quick_strip") {
                QuickAccessStrip(
                    favoritesCount = favorites.size,
                    recentCount = recent.size,
                    onOpenFavorites = { onOpenCategory(VaultViewModel.CATEGORY_KEY_FAVORITES) },
                    onOpenRecent = { onOpenCategory(VaultViewModel.CATEGORY_KEY_RECENT) }
                )
            }
        }

        // Section Header with reorder hint + "View All" button
        item(key = "grid_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Categories",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Drag corner grip to rearrange",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (allCount > 0) {
                    TextButton(
                        onClick = { onOpenCategory(VaultViewModel.CATEGORY_KEY_ALL) },
                        modifier = Modifier.testTag("vault_view_all_button")
                    ) {
                        Text("All ($allCount)", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // 2-Column Draggable Grid
        item(key = "draggable_category_grid") {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val gapDp = 12.dp
                val tileHeightDp = 128.dp
                val colWidthDp = (maxWidth - gapDp) / 2
                val colWidthPx = with(density) { colWidthDp.toPx() }
                val gapPx = with(density) { gapDp.toPx() }
                val tileHeightPx = with(density) { tileHeightDp.toPx() }
                val stepXPx = colWidthPx + gapPx
                val stepYPx = tileHeightPx + gapPx

                val totalTiles = workingCategories.size + 1 // +1 for "New Category" tile
                val rowCount = (totalTiles + 1) / 2
                val totalHeightDp = tileHeightDp * rowCount + gapDp * (rowCount - 1).coerceAtLeast(0)

                val latestStepXPx by rememberUpdatedState(stepXPx)
                val latestStepYPx by rememberUpdatedState(stepYPx)
                val latestColWidthPx by rememberUpdatedState(colWidthPx)
                val latestTileHeightPx by rememberUpdatedState(tileHeightPx)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(totalHeightDp)
                ) {
                    workingCategories.forEachIndexed { index, item ->
                        key(item.key) {
                            val col = index % 2
                            val row = index / 2
                            val baseX = col * stepXPx
                            val baseY = row * stepYPx
                            val isDragging = draggingKey == item.key

                            val animatedX by animateFloatAsState(
                                targetValue = baseX,
                                animationSpec = tween(180),
                                label = "cat_x_${item.key}"
                            )
                            val animatedY by animateFloatAsState(
                                targetValue = baseY,
                                animationSpec = tween(180),
                                label = "cat_y_${item.key}"
                            )
                            val scale by animateFloatAsState(
                                targetValue = if (isDragging) 1.05f else 1f,
                                animationSpec = tween(140),
                                label = "cat_scale_${item.key}"
                            )

                            val drawX = if (isDragging) dragOriginX + dragTotalX else animatedX
                            val drawY = if (isDragging) dragOriginY + dragTotalY else animatedY

                            val accent = if (item.custom != null) {
                                customCategoryAccentColor(item.custom.accentKey)
                            } else {
                                categoryAccentColor(item.builtIn!!)
                            }

                            Surface(
                                modifier = Modifier
                                    .offset { IntOffset(drawX.roundToInt(), drawY.roundToInt()) }
                                    .width(colWidthDp)
                                    .height(tileHeightDp)
                                    .zIndex(if (isDragging) 20f else 0f)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        shadowElevation = if (isDragging) 18f else if (ext.isDark) 0f else 4f
                                    }
                                    .testTag("grid_cat_${item.key}"),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (isDragging) 2.dp else 1.dp,
                                    color = if (isDragging) accent else accent.copy(alpha = 0.28f)
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    accent.copy(alpha = if (ext.isDark) 0.16f else 0.11f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                ) {
                                    // Main clickable content layer underneath the grip handle
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .combinedClickable(
                                                onClick = {
                                                    if (draggingKey == null) onOpenCategory(item.key)
                                                },
                                                onLongClick = {
                                                    if (draggingKey == null && item.custom != null) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onEditCustomCategory(item.custom)
                                                    }
                                                }
                                            )
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        if (item.custom != null) {
                                            CustomCategoryIconBadge(customCategory = item.custom, sizeDp = 42)
                                        } else {
                                            CategoryIconBadge(category = item.builtIn!!, sizeDp = 42)
                                        }

                                        Column {
                                            Text(
                                                text = item.displayName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (item.count == 0) "Empty" else "${item.count} ${if (item.count == 1) "item" else "items"}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = if (item.count > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    // Corner drag handle placed ON TOP of card content so touches are never intercepted
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(48.dp)
                                            .zIndex(2f)
                                            .pointerInput(item.key) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        val startIdx = workingCategories.indexOfFirst { it.key == item.key }
                                                        if (startIdx >= 0) {
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            dragOriginX = (startIdx % 2) * latestStepXPx
                                                            dragOriginY = (startIdx / 2) * latestStepYPx
                                                            dragTotalX = 0f
                                                            dragTotalY = 0f
                                                            draggingKey = item.key
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        draggingKey = null
                                                        dragTotalX = 0f
                                                        dragTotalY = 0f
                                                        workingCategories = latestCategories
                                                    },
                                                    onDragEnd = {
                                                        val finalOrder = workingCategories.map { it.key }
                                                        draggingKey = null
                                                        dragTotalX = 0f
                                                        dragTotalY = 0f
                                                        latestOnReorderGrid(finalOrder)
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        if (draggingKey != item.key) return@detectDragGestures
                                                        dragTotalX += dragAmount.x
                                                        dragTotalY += dragAmount.y
                                                        val currentList = workingCategories
                                                        val curIndex = currentList.indexOfFirst { it.key == item.key }
                                                        if (curIndex >= 0 && currentList.size > 1) {
                                                            val maxRow = (currentList.size - 1) / 2
                                                            val centerX = dragOriginX + dragTotalX + latestColWidthPx / 2f
                                                            val centerY = dragOriginY + dragTotalY + latestTileHeightPx / 2f
                                                            val targetCol = (centerX / latestStepXPx).toInt().coerceIn(0, 1)
                                                            val targetRow = (centerY / latestStepYPx).toInt().coerceIn(0, maxRow)
                                                            val targetIdx = (targetRow * 2 + targetCol)
                                                                .coerceIn(0, currentList.lastIndex)
                                                            if (targetIdx != curIndex) {
                                                                val mutable = currentList.toMutableList()
                                                                val moved = mutable.removeAt(curIndex)
                                                                mutable.add(targetIdx, moved)
                                                                workingCategories = mutable
                                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                            .testTag("drag_handle_cat_${item.key}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isDragging) accent.copy(alpha = 0.22f)
                                                    else Color.Transparent
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DragIndicator,
                                                contentDescription = "Reorder ${item.displayName}",
                                                tint = if (isDragging) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // "+ New Category" tile at the end of the grid
                    val addIndex = workingCategories.size
                    val addCol = addIndex % 2
                    val addRow = addIndex / 2
                    Surface(
                        onClick = onAddCustomCategory,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (addCol * stepXPx).roundToInt(),
                                    (addRow * stepYPx).roundToInt()
                                )
                            }
                            .width(colWidthDp)
                            .height(tileHeightDp)
                            .testTag("grid_new_category_tile"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (ext.isDark) 0.35f else 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "New custom category",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "New Category",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccessStrip(
    favoritesCount: Int,
    recentCount: Int,
    onOpenFavorites: () -> Unit,
    onOpenRecent: () -> Unit
) {
    val ext = VaultTheme.extended
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (favoritesCount > 0) {
            Surface(
                onClick = onOpenFavorites,
                shape = RoundedCornerShape(14.dp),
                color = ext.warningContainer,
                border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.42f)),
                modifier = Modifier.testTag("quick_favorites_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Favorites",
                        tint = ext.warning,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Favorites ($favoritesCount)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (recentCount > 0) {
            Surface(
                onClick = onOpenRecent,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.testTag("quick_recent_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Recently viewed",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Recent ($recentCount)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun DraggableCredentialList(
    credentials: List<DecryptedCredential>,
    customCategoriesById: Map<String, CustomCategory>,
    customCategoryNames: Map<String, String>,
    flaggedIds: Set<String>,
    selectedIds: Set<String>,
    canReorder: Boolean,
    onReorder: (List<String>) -> Unit,
    onOpen: (DecryptedCredential) -> Unit,
    onLongPress: (DecryptedCredential) -> Unit,
    onQuickCopy: (label: String, value: String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var workingList by remember(credentials) { mutableStateOf(credentials) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableStateMapOf<String, Int>() }
    val spacingPx = with(LocalDensity.current) { 10.dp.roundToPx() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (canReorder) {
            item(key = "reorder_hint") {
                Text(
                    text = "Hold a card to select · Hold right grip to reorder",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                )
            }
        }

        itemsIndexed(workingList, key = { _, it -> it.id }) { index, item ->
            val isDragging = draggingId == item.id
            val isSelected = item.id in selectedIds
            val elevation by animateDpAsState(if (isDragging) 12.dp else 0.dp, label = "cred_elev")

            CredentialListCard(
                credential = item,
                customCategoriesById = customCategoriesById,
                customCategoryNames = customCategoryNames,
                isFlagged = item.id in flaggedIds,
                isSelected = isSelected,
                isSelectionMode = selectedIds.isNotEmpty(),
                isDragging = isDragging,
                showDragHandle = canReorder,
                modifier = Modifier
                    .animateItem()
                    .zIndex(if (isDragging) 10f else 0f)
                    .graphicsLayer {
                        translationY = if (isDragging) dragOffsetY else 0f
                        shadowElevation = elevation.toPx()
                        scaleX = if (isDragging) 1.02f else 1f
                        scaleY = if (isDragging) 1.02f else 1f
                    }
                    .onSizeChanged { size ->
                        itemHeights[item.id] = size.height
                    },
                onClick = { onOpen(item) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress(item)
                },
                onQuickCopy = {
                    item.primarySecret?.let { f ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickCopy(f.label, f.value)
                    }
                },
                dragModifier = Modifier.pointerInput(item.id, canReorder) {
                    if (!canReorder) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            draggingId = item.id
                            dragOffsetY = 0f
                        },
                        onDragCancel = {
                            draggingId = null
                            dragOffsetY = 0f
                        },
                        onDragEnd = {
                            val newOrder = workingList.map { it.id }
                            draggingId = null
                            dragOffsetY = 0f
                            onReorder(newOrder)
                        },
                        onVerticalDrag = { change, deltaY ->
                            change.consume()
                            dragOffsetY += deltaY
                            val curIdx = workingList.indexOfFirst { it.id == draggingId }
                            if (curIdx >= 0) {
                                val currentH = (itemHeights[item.id] ?: 160) + spacingPx
                                if (dragOffsetY > currentH * 0.55f && curIdx < workingList.lastIndex) {
                                    val nextItem = workingList[curIdx + 1]
                                    val swapH = (itemHeights[nextItem.id] ?: 160) + spacingPx
                                    val mutable = workingList.toMutableList()
                                    mutable.add(curIdx + 1, mutable.removeAt(curIdx))
                                    workingList = mutable
                                    dragOffsetY -= swapH
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (dragOffsetY < -currentH * 0.55f && curIdx > 0) {
                                    val prevItem = workingList[curIdx - 1]
                                    val swapH = (itemHeights[prevItem.id] ?: 160) + spacingPx
                                    val mutable = workingList.toMutableList()
                                    mutable.add(curIdx - 1, mutable.removeAt(curIdx))
                                    workingList = mutable
                                    dragOffsetY += swapH
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun CredentialListCard(
    credential: DecryptedCredential,
    customCategoriesById: Map<String, CustomCategory>,
    customCategoryNames: Map<String, String>,
    isFlagged: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isDragging: Boolean,
    showDragHandle: Boolean,
    modifier: Modifier = Modifier,
    dragModifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onQuickCopy: () -> Unit
) {
    val ext = VaultTheme.extended
    val stripeColor = credentialAccentStripeColor(credential.payload.accentKey)
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        label = "card_bg"
    )
    val borderColor = when {
        isSelected || isDragging -> MaterialTheme.colorScheme.primary
        stripeColor != null -> stripeColor.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("credential_card_${credential.id}"),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        shadowElevation = if (ext.isDark) 0.dp else 1.5.dp,
        border = BorderStroke(if (isSelected || isDragging) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Optional accent color stripe
            if (stripeColor != null) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(74.dp)
                        .background(stripeColor)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (stripeColor != null) 10.dp else 12.dp, end = 2.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = if (isSelected) "Selected" else "Not selected",
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    CustomOrBuiltInIconBadge(
                        credential = credential,
                        customCategoriesById = customCategoriesById,
                        sizeDp = 42
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = credential.payload.title.ifBlank {
                                credential.categoryDisplayName(customCategoryNames)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isFlagged && !isSelectionMode) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(ext.warning)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Full email / username shown so multiple accounts are immediately distinguishable
                    Text(
                        text = credential.subtitlePreview,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (credential.payload.tags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            credential.payload.tags.take(3).forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = (stripeColor ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = stripeColor ?: MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (credential.payload.tags.size > 3) {
                                Text(
                                    text = "+${credential.payload.tags.size - 3}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }

                if (!isSelectionMode) {
                    if (credential.primarySecret != null) {
                        IconButton(
                            onClick = onQuickCopy,
                            modifier = Modifier.testTag("quick_copy_${credential.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copy primary secret",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    if (showDragHandle) {
                        Box(
                            modifier = dragModifier
                                .size(48.dp)
                                .testTag("drag_handle_cred_${credential.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragIndicator,
                                contentDescription = "Drag to reorder",
                                tint = if (isDragging) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultState(
    hasSearchOrFilter: Boolean,
    categoryName: String,
    onClearFilters: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_vault_empty)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!hasSearchOrFilter) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                shadowElevation = 4.dp
            ) {
                AsyncImage(
                    model = R.drawable.img_vault_empty,
                    contentDescription = "Empty category illustration",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(220.dp)
                        .height(165.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
        }
        Text(
            text = if (hasSearchOrFilter) "No matching entries" else "Nothing in $categoryName yet",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (hasSearchOrFilter) {
                "Try another keyword, tag, or last 4 digits."
            } else {
                "Tap the + button below to add directly into $categoryName."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (hasSearchOrFilter) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onClearFilters,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text("Clear Search", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
