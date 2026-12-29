package com.ironvault

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ironvault.data.model.CredentialCategory
import com.ironvault.security.BiometricKeyManager
import com.ironvault.security.VaultCrypto
import com.ironvault.ui.components.CategoryPickerBottomSheet
import com.ironvault.ui.components.ClipboardCountdownBar
import com.ironvault.ui.components.CustomCategoryDialog
import com.ironvault.ui.components.HardenDialogWindow
import com.ironvault.ui.components.VaultHealthBottomSheet
import com.ironvault.ui.components.vaultAmbientBackground
import com.ironvault.ui.screens.AddEditCredentialScreen
import com.ironvault.ui.screens.CredentialDetailScreen
import com.ironvault.ui.screens.GeneratorScreen
import com.ironvault.ui.screens.LockScreen
import com.ironvault.ui.screens.SecuritySettingsScreen
import com.ironvault.ui.screens.SetupScreen
import com.ironvault.ui.screens.VaultHomeScreen
import com.ironvault.ui.screens.obsidianFieldColors
import com.ironvault.ui.state.VaultOverlayState
import com.ironvault.ui.state.VaultSessionState
import com.ironvault.ui.state.VaultTab
import com.ironvault.ui.state.VaultViewModel
import com.ironvault.ui.theme.IronVaultTheme
import com.ironvault.ui.theme.VaultTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {

    private val viewModel: VaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Block screenshots, screen recordings, and recent-apps preview thumbnails
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        // Prevent Android Autofill/AssistStructure from scraping sensitive vault fields
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }

        val savedDarkMode = getSharedPreferences("ironvault_prefs", MODE_PRIVATE)
            .getBoolean("is_dark_mode", true)
        val initialBg = if (savedDarkMode) 0xFF101622.toInt() else 0xFFF1F5FA.toInt()
        window.setBackgroundDrawable(ColorDrawable(initialBg))

        val initialBarStyle = if (savedDarkMode) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        }
        enableEdgeToEdge(
            statusBarStyle = initialBarStyle,
            navigationBarStyle = initialBarStyle
        )

        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
            SideEffect {
                val bgColor = if (isDarkMode) 0xFF101622.toInt() else 0xFFF1F5FA.toInt()
                window.setBackgroundDrawable(ColorDrawable(bgColor))
                val style = if (isDarkMode) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            IronVaultTheme(darkTheme = isDarkMode) {
                IronVaultApp(
                    activity = this,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        viewModel.recordUserActivity()
    }
}

@Composable
private fun IronVaultApp(
    activity: FragmentActivity,
    viewModel: VaultViewModel
) {
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val allCredentials by viewModel.allCredentials.collectAsStateWithLifecycle()
    val filteredCredentials by viewModel.filteredCredentials.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()
    val categoryGridItems by viewModel.categoryGridItems.collectAsStateWithLifecycle()
    val recentCredentialIds by viewModel.recentCredentialIds.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val healthReport by viewModel.healthReport.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val biometricSupported by viewModel.biometricSupported.collectAsStateWithLifecycle()
    val clipboardState by viewModel.clipboardState.collectAsStateWithLifecycle()
    val generatorOptions by viewModel.generatorOptions.collectAsStateWithLifecycle()
    val generatedSecret by viewModel.generatedSecret.collectAsStateWithLifecycle()
    val pendingImport by viewModel.pendingImport.collectAsStateWithLifecycle()
    val promptBiometricSetup by viewModel.promptBiometricSetup.collectAsStateWithLifecycle()
    val idleAutoLockSeconds by viewModel.idleAutoLockSeconds.collectAsStateWithLifecycle()

    // Volatile navigation & draft state from ViewModel (survives background/idle auto-lock in RAM)
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val openedCategoryKey by viewModel.openedCategoryKey.collectAsStateWithLifecycle()
    val overlay by viewModel.overlayState.collectAsStateWithLifecycle()
    val editorDraft by viewModel.editorDraft.collectAsStateWithLifecycle()
    val customCategoryDialogState by viewModel.customCategoryDialogState.collectAsStateWithLifecycle()
    val showCategoryPickerSheet by viewModel.showCategoryPickerSheet.collectAsStateWithLifecycle()
    val showHealthSheet by viewModel.showHealthSheet.collectAsStateWithLifecycle()

    var pendingExportPassword by remember { mutableStateOf<String?>(null) }
    var pendingImportRawContent by remember { mutableStateOf<String?>(null) }

    val customCategoriesById = remember(customCategories) {
        customCategories.associateBy { it.id }
    }
    val countsByCustomCategory = remember(allCredentials) {
        allCredentials.mapNotNull { it.customCategoryId }.groupingBy { it }.eachCount()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Immediate auto-lock when leaving the app — zeroizes key & decrypted lists while preserving RAM route/draft
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (!viewModel.suppressNextAutoLock && !activity.isChangingConfigurations) {
                        viewModel.lockVault(manual = false)
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.suppressNextAutoLock = false
                    viewModel.recordUserActivity()
                    viewModel.refreshBiometricAvailability()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Battery-friendly inactivity auto-lock timer while vault remains open on screen
    LaunchedEffect(sessionState, idleAutoLockSeconds) {
        if (sessionState == VaultSessionState.Unlocked && idleAutoLockSeconds > 0) {
            val timeoutMs = idleAutoLockSeconds * 1000L
            viewModel.recordUserActivity()
            while (true) {
                val elapsed = SystemClock.elapsedRealtime() - viewModel.lastActivityElapsedMs
                val remaining = timeoutMs - elapsed
                if (remaining <= 0L) {
                    if (!viewModel.suppressNextAutoLock) {
                        viewModel.lockVault(manual = false)
                        break
                    } else {
                        viewModel.recordUserActivity()
                        delay(timeoutMs)
                    }
                } else {
                    delay(remaining.coerceAtLeast(250L))
                }
            }
        }
    }

    // Collect toast/snackbar feedback
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // SAF CreateDocument launcher for exporting encrypted .ivault backup
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        viewModel.suppressNextAutoLock = false
        val pw = pendingExportPassword
        pendingExportPassword = null
        if (uri == null || pw.isNullOrEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val payload = viewModel.buildEncryptedBackupJson(pw)
            if (payload == null) {
                viewModel.notifyMessage("Could not encrypt backup.")
                return@launch
            }
            val written = withContext(Dispatchers.IO) {
                runCatching {
                    activity.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Output stream unavailable")
                }.isSuccess
            }
            viewModel.notifyMessage(
                if (written) "Encrypted backup saved safely" else "Failed to write backup file"
            )
        }
    }

    // SAF OpenDocument launcher for importing encrypted .ivault backup
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.suppressNextAutoLock = false
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    activity.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                }.getOrNull()
            }
            if (text.isNullOrBlank()) {
                viewModel.notifyMessage("Could not read selected backup file")
            } else {
                pendingImportRawContent = text
            }
        }
    }

    fun launchBiometricEnrollment() {
        val keyCopy = viewModel.getActiveVaultKeyCopy() ?: return
        BiometricKeyManager.showEncryptPrompt(
            activity = activity,
            vaultKey = keyCopy,
            onSuccess = { blob ->
                VaultCrypto.zeroize(keyCopy)
                viewModel.completeBiometricEnrollment(blob)
            },
            onError = { msg ->
                VaultCrypto.zeroize(keyCopy)
                viewModel.dismissBiometricSetupPrompt()
                viewModel.notifyMessage(msg)
            }
        )
    }

    AnimatedContent(
        targetState = sessionState,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "session_transition"
    ) { session ->
        when (session) {
            VaultSessionState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .vaultAmbientBackground(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            VaultSessionState.NeedsSetup -> {
                SetupScreen(
                    isBusy = isBusy,
                    errorMessage = authError,
                    onClearError = viewModel::clearAuthError,
                    onCreateVault = viewModel::setupMasterPassword
                )
            }

            is VaultSessionState.Locked -> {
                LockScreen(
                    state = session,
                    isBusy = isBusy,
                    errorMessage = authError,
                    onClearError = viewModel::clearAuthError,
                    onUnlockPassword = viewModel::unlockWithPassword,
                    onRequestBiometric = {
                        val blob = session.biometricBlob ?: return@LockScreen
                        BiometricKeyManager.showDecryptPrompt(
                            activity = activity,
                            wrappedBlob = blob,
                            onSuccess = { key -> viewModel.onBiometricUnlocked(key) },
                            onKeyInvalidated = { viewModel.onBiometricKeyInvalidated() },
                            onError = { msg -> viewModel.onBiometricError(msg) }
                        )
                    }
                )
            }

            VaultSessionState.Unlocked -> {
                val showChrome = overlay is VaultOverlayState.None
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            VaultStatusToast(data = data)
                        }
                    },
                    floatingActionButton = {
                        if (showChrome && currentTab == VaultTab.VAULT) {
                            FloatingActionButton(
                                onClick = {
                                    // Smart "+" FAB: skip category picker when already inside a specific category
                                    val openKey = openedCategoryKey
                                    val isSpecificCategory = openKey != null &&
                                            openKey != VaultViewModel.CATEGORY_KEY_ALL &&
                                            openKey != VaultViewModel.CATEGORY_KEY_FAVORITES &&
                                            openKey != VaultViewModel.CATEGORY_KEY_RECENT
                                    if (isSpecificCategory) {
                                        viewModel.startNewCredential(prefillCategoryKey = openKey)
                                    } else {
                                        viewModel.setShowCategoryPickerSheet(true)
                                    }
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.testTag("fab_add_credential")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add credential",
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    },
                    bottomBar = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ClipboardCountdownBar(
                                state = clipboardState,
                                onClearNow = viewModel::clearClipboardNow
                            )
                            if (showChrome) {
                                VaultBottomBar(
                                    currentTab = currentTab,
                                    onSelectTab = viewModel::selectTab
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (val activeOverlay = overlay) {
                            is VaultOverlayState.Detail -> {
                                val item = allCredentials.firstOrNull { it.id == activeOverlay.credentialId }
                                if (item == null) {
                                    LaunchedEffect(Unit) { viewModel.closeOverlay() }
                                } else {
                                    val itemHealthFindings = remember(healthReport, item.id) {
                                        healthReport.activeFindings.filter { it.credentialId == item.id }
                                    }
                                    CredentialDetailScreen(
                                        credential = item,
                                        customCategoriesById = customCategoriesById,
                                        healthFindings = itemHealthFindings,
                                        onIgnoreHealth = { viewModel.toggleIgnoreHealthFinding(item.id) },
                                        onBack = viewModel::closeOverlay,
                                        onEdit = { viewModel.startEditCredential(item, returnToDetail = true) },
                                        onToggleFavorite = { viewModel.toggleFavorite(item) },
                                        onDelete = {
                                            viewModel.deleteCredential(item.id) {
                                                viewModel.closeOverlay()
                                            }
                                        },
                                        onCopy = viewModel::copySensitive
                                    )
                                }
                            }

                            VaultOverlayState.AddEdit -> {
                                val activeDraft = editorDraft
                                if (activeDraft == null) {
                                    LaunchedEffect(Unit) { viewModel.closeOverlay() }
                                } else {
                                    AddEditCredentialScreen(
                                        draft = activeDraft,
                                        customCategories = customCategories,
                                        onUpdateDraft = viewModel::updateEditorDraft,
                                        onSwitchCategory = viewModel::switchDraftCategory,
                                        onSwitchCustomCategory = viewModel::switchDraftCustomCategory,
                                        onCreateCustomCategory = {
                                            viewModel.openCustomCategoryDialog(
                                                editing = null,
                                                assignToEditorDraft = true
                                            )
                                        },
                                        onBack = viewModel::closeOverlay,
                                        onSave = { viewModel.saveEditorDraft() }
                                    )
                                }
                            }

                            VaultOverlayState.None -> {
                                when (currentTab) {
                                    VaultTab.VAULT -> VaultHomeScreen(
                                        allCredentials = allCredentials,
                                        filteredCredentials = filteredCredentials,
                                        customCategories = customCategories,
                                        categoryGridItems = categoryGridItems,
                                        recentCredentialIds = recentCredentialIds,
                                        openedCategoryKey = openedCategoryKey,
                                        filter = filter,
                                        healthReport = healthReport,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onOpenCategory = viewModel::openCategory,
                                        onOpenHealthSheet = { viewModel.setShowHealthSheet(true) },
                                        onAddCustomCategory = {
                                            viewModel.openCustomCategoryDialog(editing = null)
                                        },
                                        onEditCustomCategory = { category ->
                                            viewModel.openCustomCategoryDialog(editing = category)
                                        },
                                        onReorderCategoryGrid = viewModel::reorderCategoryGrid,
                                        onReorderCredentials = viewModel::reorderCredentialsInVisibleList,
                                        onOpenCredential = { item ->
                                            viewModel.openDetail(item.id)
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onQuickCopy = viewModel::copySensitive,
                                        onBatchFavorite = viewModel::batchSetFavorites,
                                        onBatchMove = viewModel::batchMoveToCategory,
                                        onBatchDelete = viewModel::batchDeleteCredentials,
                                        onLockNow = {
                                            viewModel.lockVault(manual = true)
                                        }
                                    )

                                    VaultTab.GENERATOR -> GeneratorScreen(
                                        options = generatorOptions,
                                        generated = generatedSecret,
                                        onModeChange = viewModel::setGeneratorMode,
                                        onUpdateOptions = viewModel::updateGeneratorOptions,
                                        onRegenerate = viewModel::regenerateSecret,
                                        onCopy = viewModel::copySensitive,
                                        onSaveToVault = { secret, isPin ->
                                            viewModel.startNewCredential(
                                                prefillSecret = secret,
                                                prefillIsPin = isPin
                                            )
                                        }
                                    )

                                    VaultTab.SECURITY -> SecuritySettingsScreen(
                                        credentialCount = allCredentials.size,
                                        customCategories = customCategories,
                                        categoryCounts = countsByCustomCategory,
                                        isDarkMode = isDarkMode,
                                        healthReport = healthReport,
                                        biometricSupported = biometricSupported,
                                        biometricEnabled = config?.biometricEnabled == true,
                                        idleAutoLockSeconds = idleAutoLockSeconds,
                                        isBusy = isBusy,
                                        pendingImport = pendingImport,
                                        onSetDarkMode = viewModel::setDarkMode,
                                        onOpenHealthSheet = { viewModel.setShowHealthSheet(true) },
                                        onToggleBiometric = { enable ->
                                            if (enable) launchBiometricEnrollment()
                                            else viewModel.disableBiometricUnlock()
                                        },
                                        onSelectIdleAutoLockSeconds = viewModel::setIdleAutoLockSeconds,
                                        onChangeMasterPassword = viewModel::changeMasterPassword,
                                        onAddCustomCategory = {
                                            viewModel.openCustomCategoryDialog(editing = null)
                                        },
                                        onEditCustomCategory = { category ->
                                            viewModel.openCustomCategoryDialog(editing = category)
                                        },
                                        onRequestExportBackup = { backupPassword ->
                                            pendingExportPassword = backupPassword
                                            viewModel.suppressNextAutoLock = true
                                            val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                                .format(Date())
                                            exportLauncher.launch("ironvault_backup_$stamp.ivault")
                                        },
                                        onRequestImportBackup = {
                                            viewModel.suppressNextAutoLock = true
                                            importLauncher.launch(arrayOf("*/*"))
                                        },
                                        onCommitImport = viewModel::commitPendingImport,
                                        onCancelImport = viewModel::cancelPendingImport,
                                        onClearClipboardNow = viewModel::clearClipboardNow,
                                        onWipeVault = viewModel::wipeVault
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Category Picker Bottom Sheet triggered by global "+" FAB on Vault Grid
    if (showCategoryPickerSheet && sessionState is VaultSessionState.Unlocked) {
        CategoryPickerBottomSheet(
            categories = categoryGridItems,
            onDismiss = { viewModel.setShowCategoryPickerSheet(false) },
            onSelectCategory = { key ->
                viewModel.startNewCredential(prefillCategoryKey = key)
            },
            onCreateNewCategory = {
                viewModel.setShowCategoryPickerSheet(false)
                viewModel.openCustomCategoryDialog(editing = null, assignToEditorDraft = false)
            }
        )
    }

    // Informational Vault Health Bottom Sheet (optional, non-blocking)
    if (showHealthSheet && sessionState is VaultSessionState.Unlocked) {
        VaultHealthBottomSheet(
            report = healthReport,
            onDismiss = { viewModel.setShowHealthSheet(false) },
            onEditEntry = { credentialId ->
                val target = allCredentials.firstOrNull { it.id == credentialId }
                if (target != null) {
                    viewModel.startEditCredential(target, returnToDetail = false)
                }
            },
            onToggleIgnore = viewModel::toggleIgnoreHealthFinding
        )
    }

    // Optional post-setup Biometric enrollment prompt
    if (promptBiometricSetup && sessionState is VaultSessionState.Unlocked) {
        AlertDialog(
            onDismissRequest = viewModel::dismissBiometricSetupPrompt,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            icon = {
                Icon(
                    Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text("Enable Biometric Unlock?", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                HardenDialogWindow()
                Text(
                    "Use your fingerprint or strong device biometric to unlock IronVault faster. Your master password is never stored — the vault key is sealed in hardware-backed Android Keystore.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { launchBiometricEnrollment() },
                    modifier = Modifier.testTag("prompt_enable_biometric_button")
                ) {
                    Text("Enable", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissBiometricSetupPrompt) {
                    Text("Not Now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Backup password prompt after picking an .ivault file to import
    if (pendingImportRawContent != null) {
        ImportBackupPasswordDialog(
            onDismiss = { pendingImportRawContent = null },
            onDecrypt = { password, onError ->
                val raw = pendingImportRawContent ?: return@ImportBackupPasswordDialog
                viewModel.prepareBackupImport(raw, password) { ok, msg ->
                    if (ok) {
                        pendingImportRawContent = null
                        viewModel.selectTab(VaultTab.SECURITY)
                        viewModel.closeOverlay()
                    } else {
                        onError(msg)
                    }
                }
            }
        )
    }

    // Create / edit / safely delete custom category dialog (preserved across auto-lock in ViewModel)
    val catDialog = customCategoryDialogState
    if (catDialog != null && sessionState is VaultSessionState.Unlocked) {
        val editing = catDialog.editing
        val reservedNames = remember(customCategories) {
            buildSet {
                CredentialCategory.entries.forEach {
                    add(it.displayName.lowercase())
                    add(it.shortName.lowercase())
                }
                customCategories.forEach { add(it.name.trim().lowercase()) }
            }
        }
        CustomCategoryDialog(
            existing = editing,
            existingNamesLower = reservedNames,
            linkedEntryCount = editing?.let { countsByCustomCategory[it.id] ?: 0 } ?: 0,
            onDismiss = viewModel::dismissCustomCategoryDialog,
            onSave = { name, iconKey, accentKey ->
                viewModel.saveCustomCategory(
                    name = name,
                    iconKey = iconKey,
                    accentKey = accentKey,
                    existingId = editing?.id,
                    onSaved = { saved ->
                        if (catDialog.assignToEditorDraft) {
                            viewModel.switchDraftCustomCategory(saved.id)
                        }
                    }
                )
                viewModel.dismissCustomCategoryDialog()
            },
            onDelete = if (editing != null) {
                {
                    viewModel.deleteCustomCategory(editing)
                    viewModel.dismissCustomCategoryDialog()
                }
            } else null
        )
    }
}

@Composable
private fun VaultStatusToast(data: SnackbarData) {
    val ext = VaultTheme.extended
    val msg = data.visuals.message
    val lower = msg.lowercase()
    val isError = lower.contains("fail") ||
            lower.contains("could not") ||
            lower.contains("error") ||
            lower.contains("invalid") ||
            lower.contains("unable") ||
            lower.contains("wrong")
    val isNeutralOrRemoved = !isError && (
            lower.contains("deleted") ||
                    lower.contains("removed") ||
                    lower.contains("wiped") ||
                    lower.contains("cleared") ||
                    lower.contains("disabled")
            )

    val accent = when {
        isError -> ext.danger
        isNeutralOrRemoved -> ext.warning
        else -> ext.verified
    }
    val icon = when {
        isError -> Icons.Rounded.ErrorOutline
        isNeutralOrRemoved -> Icons.Rounded.Info
        else -> Icons.Rounded.CheckCircle
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = { data.dismiss() },
            shape = RoundedCornerShape(24.dp),
            color = if (ext.isDark) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
            shadowElevation = if (ext.isDark) 6.dp else 8.dp,
            border = BorderStroke(1.dp, accent.copy(alpha = if (ext.isDark) 0.45f else 0.38f)),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .testTag("vault_status_toast")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                data.visuals.actionLabel?.let { label ->
                    TextButton(onClick = { data.performAction() }) {
                        Text(
                            text = label,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultBottomBar(
    currentTab: VaultTab,
    onSelectTab: (VaultTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = if (VaultTheme.extended.isDark) 0.dp else 3.dp
    ) {
        VaultTab.entries.forEach { tab ->
            val selected = tab == currentTab
            val icon = when (tab) {
                VaultTab.VAULT -> if (selected) Icons.Rounded.Lock else Icons.Outlined.Lock
                VaultTab.GENERATOR -> if (selected) Icons.Rounded.Password else Icons.Outlined.Password
                VaultTab.SECURITY -> if (selected) Icons.Rounded.Security else Icons.Outlined.Security
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun ImportBackupPasswordDialog(
    onDismiss: () -> Unit,
    onDecrypt: (password: String, onError: (String) -> Unit) -> Unit
) {
    val ext = VaultTheme.extended
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Decrypt Backup File", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            HardenDialogWindow()
            Column {
                Text(
                    "Enter the backup password used when this .ivault file was created.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text("Backup Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error.orEmpty(),
                        color = ext.danger,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (password.isEmpty()) {
                        error = "Enter the backup password."
                    } else {
                        onDecrypt(password) { err -> error = err }
                    }
                }
            ) {
                Text("Unlock Backup", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
