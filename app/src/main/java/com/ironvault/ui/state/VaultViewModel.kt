package com.ironvault.ui.state

import android.app.Application
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ironvault.data.VaultRepository
import com.ironvault.data.local.CustomCategoryEntity
import com.ironvault.data.local.EncryptedCredentialEntity
import com.ironvault.data.local.VaultConfigEntity
import com.ironvault.data.local.VaultDatabase
import com.ironvault.data.model.CredentialCategory
import com.ironvault.data.model.CredentialField
import com.ironvault.data.model.CredentialPayload
import com.ironvault.data.model.CustomCategory
import com.ironvault.data.model.DecryptedCredential
import com.ironvault.data.model.FieldInputType
import com.ironvault.data.model.FieldTemplate
import com.ironvault.data.model.VaultSearchEngine
import com.ironvault.data.model.formatCardNumber
import com.ironvault.data.model.formatExpiry
import com.ironvault.security.BackupCodec
import com.ironvault.security.BiometricKeyManager
import com.ironvault.security.ClipboardBannerState
import com.ironvault.security.ClipboardGuard
import com.ironvault.security.DecryptedBackup
import com.ironvault.security.EncryptedBlob
import com.ironvault.security.GeneratedSecret
import com.ironvault.security.GeneratorMode
import com.ironvault.security.GeneratorOptions
import com.ironvault.security.PasswordGenerator
import com.ironvault.security.VaultCrypto
import com.ironvault.security.VaultHealthAnalyzer
import com.ironvault.security.VaultHealthReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class VaultTab(val label: String) {
    VAULT("Vault"),
    GENERATOR("Generator"),
    SECURITY("Security")
}

enum class IdleAutoLockOption(
    val seconds: Int,
    val label: String,
    val shortLabel: String
) {
    SEC_30(30, "30 seconds", "30 sec"),
    MIN_1(60, "1 minute", "1 min"),
    MIN_2(120, "2 minutes", "2 min"),
    MIN_5(300, "5 minutes", "5 min"),
    MIN_10(600, "10 minutes", "10 min"),
    NEVER(0, "Never", "Never");

    companion object {
        const val DEFAULT_SECONDS = 120
        fun fromSeconds(seconds: Int): IdleAutoLockOption =
            entries.firstOrNull { it.seconds == seconds } ?: MIN_2
    }
}

sealed class VaultSessionState {
    data object Loading : VaultSessionState()
    data object NeedsSetup : VaultSessionState()
    data class Locked(
        val biometricAvailable: Boolean,
        val biometricEnabled: Boolean,
        val failedAttempts: Int,
        val cooldownSeconds: Int,
        val biometricBlob: EncryptedBlob?
    ) : VaultSessionState()
    data object Unlocked : VaultSessionState()
}

sealed class VaultOverlayState {
    data object None : VaultOverlayState()
    data class Detail(val credentialId: String) : VaultOverlayState()
    data object AddEdit : VaultOverlayState()
}

data class EditableField(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val value: String = "",
    val inputType: FieldInputType = FieldInputType.TEXT,
    val isSecret: Boolean = false,
    val isCustom: Boolean = false,
    val canGenerate: Boolean = false,
    val generatePin: Boolean = false,
    val templateKey: String = "",
    val placeholder: String = ""
)

/**
 * Volatile in-RAM draft preserved across background/idle auto-lock so users never lose
 * typed data when switching to another app to look up a password. Cleared immediately on
 * Save, Cancel, Manual Lock, full app close/process kill, or vault wipe.
 */
data class CredentialEditorDraft(
    val existingId: String? = null,
    val existingIsFavorite: Boolean = false,
    val existingCreatedAt: Long = System.currentTimeMillis(),
    val existingSortOrder: Int = 0,
    val selectedCategory: CredentialCategory = CredentialCategory.INTERNET_BANKING,
    val selectedCustomCategoryId: String? = null,
    val title: String = "",
    val notes: String = "",
    val accentKey: String = "",
    val tags: List<String> = emptyList(),
    val fields: List<EditableField> = emptyList(),
    val visibleSecretIds: Set<String> = emptySet(),
    val titleError: String? = null,
    val returnToDetailId: String? = null,
    val prefillSecret: String? = null,
    val prefillIsPin: Boolean = false
)

data class CustomCategoryDialogState(
    val editing: CustomCategory? = null,
    val assignToEditorDraft: Boolean = false
)

data class CategoryGridItem(
    val key: String,
    val builtIn: CredentialCategory? = null,
    val custom: CustomCategory? = null,
    val count: Int = 0
) {
    val isCustom: Boolean get() = custom != null
    val displayName: String get() = custom?.name ?: builtIn?.shortName.orEmpty()
    val fullDisplayName: String get() = custom?.name ?: builtIn?.displayName.orEmpty()
}

data class PendingBackupImport(
    val backup: DecryptedBackup
)

data class VaultHomeFilter(
    val searchQuery: String = "",
    val selectedCategory: CredentialCategory? = null,
    val selectedCustomCategoryId: String? = null,
    val favoritesOnly: Boolean = false
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VaultRepository(VaultDatabase.getInstance(application).vaultDao())
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val clipboardGuard = ClipboardGuard(application, viewModelScope)

    private var activeVaultKey: ByteArray? = null
    private var latestEncryptedRows: List<EncryptedCredentialEntity> = emptyList()
    private var latestEncryptedCategories: List<CustomCategoryEntity> = emptyList()
    private var cooldownJob: Job? = null

    private val _sessionState = MutableStateFlow<VaultSessionState>(VaultSessionState.Loading)
    val sessionState: StateFlow<VaultSessionState> = _sessionState.asStateFlow()

    private val _config = MutableStateFlow<VaultConfigEntity?>(null)
    val config: StateFlow<VaultConfigEntity?> = _config.asStateFlow()

    private val _allCredentials = MutableStateFlow<List<DecryptedCredential>>(emptyList())
    val allCredentials: StateFlow<List<DecryptedCredential>> = _allCredentials.asStateFlow()

    private val _customCategories = MutableStateFlow<List<CustomCategory>>(emptyList())
    val customCategories: StateFlow<List<CustomCategory>> = _customCategories.asStateFlow()

    private val _filter = MutableStateFlow(VaultHomeFilter())
    val filter: StateFlow<VaultHomeFilter> = _filter.asStateFlow()

    // Persistent UI & convenience preferences (non-sensitive only)
    private val _isDarkMode = MutableStateFlow(prefs.getBoolean(KEY_IS_DARK_MODE, true))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _categoryGridOrder = MutableStateFlow(loadStringList(KEY_CATEGORY_GRID_ORDER))
    private val _recentCredentialIds = MutableStateFlow(loadStringList(KEY_RECENT_IDS))
    val recentCredentialIds: StateFlow<List<String>> = _recentCredentialIds.asStateFlow()

    private val _ignoredHealthIds = MutableStateFlow(loadStringList(KEY_IGNORED_HEALTH_IDS).toSet())
    val ignoredHealthIds: StateFlow<Set<String>> = _ignoredHealthIds.asStateFlow()

    // Volatile RAM navigation & draft state — preserved on background/idle auto-lock, reset on manual Lock
    private val _currentTab = MutableStateFlow(VaultTab.VAULT)
    val currentTab: StateFlow<VaultTab> = _currentTab.asStateFlow()

    private val _openedCategoryKey = MutableStateFlow<String?>(null)
    val openedCategoryKey: StateFlow<String?> = _openedCategoryKey.asStateFlow()

    private val _overlayState = MutableStateFlow<VaultOverlayState>(VaultOverlayState.None)
    val overlayState: StateFlow<VaultOverlayState> = _overlayState.asStateFlow()

    private val _editorDraft = MutableStateFlow<CredentialEditorDraft?>(null)
    val editorDraft: StateFlow<CredentialEditorDraft?> = _editorDraft.asStateFlow()

    private val _customCategoryDialogState = MutableStateFlow<CustomCategoryDialogState?>(null)
    val customCategoryDialogState: StateFlow<CustomCategoryDialogState?> =
        _customCategoryDialogState.asStateFlow()

    private val _showCategoryPickerSheet = MutableStateFlow(false)
    val showCategoryPickerSheet: StateFlow<Boolean> = _showCategoryPickerSheet.asStateFlow()

    private val _showHealthSheet = MutableStateFlow(false)
    val showHealthSheet: StateFlow<Boolean> = _showHealthSheet.asStateFlow()

    val filteredCredentials: StateFlow<List<DecryptedCredential>> = combine(
        _allCredentials,
        _customCategories,
        _filter,
        _openedCategoryKey,
        _recentCredentialIds
    ) { list, customCats, f, openKey, recentIds ->
        val query = f.searchQuery.trim()
        val categoryFiltered = when {
            query.isNotEmpty() && openKey == null -> list
            openKey == CATEGORY_KEY_FAVORITES -> list.filter { it.isFavorite }
            openKey == CATEGORY_KEY_RECENT -> {
                val byId = list.associateBy { it.id }
                recentIds.mapNotNull { byId[it] }
            }
            openKey == CATEGORY_KEY_ALL -> list
            openKey != null && CredentialCategory.isCustomKey(openKey) -> {
                val customId = openKey.removePrefix(CredentialCategory.CUSTOM_PREFIX)
                list.filter { it.customCategoryId == customId }
            }
            openKey != null -> {
                val builtIn = CredentialCategory.entries.firstOrNull { it.name == openKey }
                if (builtIn != null) list.filter { !it.isCustomCategory && it.category == builtIn } else list
            }
            else -> list
        }
        val customNameMap = customCats.associate { it.id to it.name }
        VaultSearchEngine.filterAndRank(categoryFiltered, query, customNameMap)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categoryGridItems: StateFlow<List<CategoryGridItem>> = combine(
        _allCredentials,
        _customCategories,
        _categoryGridOrder
    ) { creds, customCats, savedOrder ->
        val builtInCounts = creds.filterNot { it.isCustomCategory }
            .groupingBy { it.category.name }
            .eachCount()
        val customCounts = creds.mapNotNull { it.customCategoryId }
            .groupingBy { it }
            .eachCount()

        val allItems = buildList {
            CredentialCategory.entries.forEach { cat ->
                add(
                    CategoryGridItem(
                        key = cat.name,
                        builtIn = cat,
                        count = builtInCounts[cat.name] ?: 0
                    )
                )
            }
            customCats.sortedWith(compareBy({ it.sortOrder }, { it.createdAt })).forEach { custom ->
                add(
                    CategoryGridItem(
                        key = custom.storageKey,
                        custom = custom,
                        count = customCounts[custom.id] ?: 0
                    )
                )
            }
        }
        val byKey = allItems.associateBy { it.key }
        val ordered = mutableListOf<CategoryGridItem>()
        val seen = mutableSetOf<String>()
        savedOrder.forEach { key ->
            val item = byKey[key]
            if (item != null && seen.add(key)) ordered.add(item)
        }
        allItems.forEach { item ->
            if (seen.add(item.key)) ordered.add(item)
        }
        ordered
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val healthReport: StateFlow<VaultHealthReport> = combine(
        _allCredentials,
        _ignoredHealthIds
    ) { creds, ignoredIds ->
        VaultHealthAnalyzer.analyze(creds, ignoredIds)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        VaultHealthAnalyzer.analyze(emptyList(), emptySet())
    )

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _biometricSupported = MutableStateFlow(
        BiometricKeyManager.isBiometricAvailable(application)
    )
    val biometricSupported: StateFlow<Boolean> = _biometricSupported.asStateFlow()

    val clipboardState: StateFlow<ClipboardBannerState> = clipboardGuard.state

    // Offline Password & PIN Generator state
    private val _generatorOptions = MutableStateFlow(GeneratorOptions())
    val generatorOptions: StateFlow<GeneratorOptions> = _generatorOptions.asStateFlow()

    private val _generatedSecret = MutableStateFlow(PasswordGenerator.generate(GeneratorOptions()))
    val generatedSecret: StateFlow<GeneratedSecret> = _generatedSecret.asStateFlow()

    // Pending import confirmation state
    private val _pendingImport = MutableStateFlow<PendingBackupImport?>(null)
    val pendingImport: StateFlow<PendingBackupImport?> = _pendingImport.asStateFlow()

    // Flag for ignoring the single ON_STOP triggered by Android's SAF file picker
    @Volatile
    var suppressNextAutoLock: Boolean = false

    // Persistent inactivity auto-lock timeout (seconds; 0 disables idle lock while on screen)
    private val _idleAutoLockSeconds = MutableStateFlow(
        prefs.getInt(KEY_IDLE_AUTO_LOCK_SECONDS, IdleAutoLockOption.DEFAULT_SECONDS)
    )
    val idleAutoLockSeconds: StateFlow<Int> = _idleAutoLockSeconds.asStateFlow()

    @Volatile
    var lastActivityElapsedMs: Long = SystemClock.elapsedRealtime()
        private set

    fun recordUserActivity() {
        lastActivityElapsedMs = SystemClock.elapsedRealtime()
    }

    fun setDarkMode(dark: Boolean) {
        prefs.edit().putBoolean(KEY_IS_DARK_MODE, dark).apply()
        _isDarkMode.value = dark
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val uiModeManager = getApplication<Application>().getSystemService(UiModeManager::class.java)
            uiModeManager?.setApplicationNightMode(
                if (dark) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
            )
        }
    }

    fun toggleTheme() = setDarkMode(!_isDarkMode.value)

    fun setIdleAutoLockSeconds(seconds: Int) {
        val normalized = IdleAutoLockOption.fromSeconds(seconds).seconds
        prefs.edit().putInt(KEY_IDLE_AUTO_LOCK_SECONDS, normalized).apply()
        _idleAutoLockSeconds.value = normalized
        recordUserActivity()
        val label = IdleAutoLockOption.fromSeconds(normalized).label
        viewModelScope.launch {
            _messages.emit(
                if (normalized == 0) "Idle auto-lock disabled (still locks on exit)"
                else "Auto-lock after $label of inactivity"
            )
        }
    }

    private val _promptBiometricSetup = MutableStateFlow(false)
    val promptBiometricSetup: StateFlow<Boolean> = _promptBiometricSetup.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeConfig().collect { cfg ->
                _config.value = cfg
                refreshBiometricAvailability()
                if (activeVaultKey == null) {
                    if (cfg == null) {
                        _sessionState.value = VaultSessionState.NeedsSetup
                    } else {
                        publishLockedState(cfg)
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.observeEncryptedCredentials().collect { rows ->
                latestEncryptedRows = rows
                val key = activeVaultKey
                if (key != null) {
                    _allCredentials.value = repository.decryptAll(rows, key)
                }
            }
        }
        viewModelScope.launch {
            repository.observeCustomCategories().collect { rows ->
                latestEncryptedCategories = rows
                val key = activeVaultKey
                if (key != null) {
                    _customCategories.value = repository.decryptAllCustomCategories(rows, key)
                }
            }
        }
    }

    // --- Navigation & Volatile Draft Controls (preserved on auto-lock) ---

    fun selectTab(tab: VaultTab) {
        if (tab == VaultTab.VAULT) {
            _openedCategoryKey.value = null
            _filter.value = _filter.value.copy(searchQuery = "")
        }
        _currentTab.value = tab
    }

    fun openCategory(categoryKey: String?) {
        _openedCategoryKey.value = categoryKey
        _filter.value = _filter.value.copy(searchQuery = "")
    }

    fun openDetail(credentialId: String) {
        recordRecentlyViewed(credentialId)
        _showHealthSheet.value = false
        _overlayState.value = VaultOverlayState.Detail(credentialId)
    }

    fun closeOverlay() {
        val current = _overlayState.value
        if (current is VaultOverlayState.AddEdit) {
            val returnId = _editorDraft.value?.returnToDetailId
            _editorDraft.value = null
            _overlayState.value = if (returnId != null) {
                VaultOverlayState.Detail(returnId)
            } else {
                VaultOverlayState.None
            }
        } else {
            _overlayState.value = VaultOverlayState.None
        }
    }

    fun setShowCategoryPickerSheet(show: Boolean) {
        _showCategoryPickerSheet.value = show
    }

    fun setShowHealthSheet(show: Boolean) {
        _showHealthSheet.value = show
    }

    fun openCustomCategoryDialog(
        editing: CustomCategory? = null,
        assignToEditorDraft: Boolean = false
    ) {
        _customCategoryDialogState.value = CustomCategoryDialogState(
            editing = editing,
            assignToEditorDraft = assignToEditorDraft
        )
    }

    fun dismissCustomCategoryDialog() {
        _customCategoryDialogState.value = null
    }

    fun startNewCredential(
        prefillCategoryKey: String? = null,
        prefillSecret: String? = null,
        prefillIsPin: Boolean = false
    ) {
        val isCustom = prefillCategoryKey != null && CredentialCategory.isCustomKey(prefillCategoryKey)
        val builtIn = if (!isCustom && prefillCategoryKey != null) {
            CredentialCategory.entries.firstOrNull { it.name == prefillCategoryKey }
                ?: CredentialCategory.INTERNET_BANKING
        } else if (isCustom) {
            CredentialCategory.SECURE_NOTES
        } else {
            CredentialCategory.INTERNET_BANKING
        }
        val customId = if (isCustom) {
            prefillCategoryKey!!.removePrefix(CredentialCategory.CUSTOM_PREFIX).ifBlank { null }
        } else {
            null
        }
        val templates = if (customId != null) {
            CredentialCategory.defaultCustomTemplates()
        } else {
            builtIn.templates
        }
        _editorDraft.value = CredentialEditorDraft(
            selectedCategory = builtIn,
            selectedCustomCategoryId = customId,
            fields = buildTemplateFields(templates, prefillSecret, prefillIsPin),
            prefillSecret = prefillSecret,
            prefillIsPin = prefillIsPin
        )
        _showCategoryPickerSheet.value = false
        _currentTab.value = VaultTab.VAULT
        _overlayState.value = VaultOverlayState.AddEdit
    }

    fun startEditCredential(credential: DecryptedCredential, returnToDetail: Boolean = true) {
        val templatesByKey = if (credential.isCustomCategory) {
            CredentialCategory.defaultCustomTemplates().associateBy { it.key }
        } else {
            credential.category.templates.associateBy { it.key }
        }
        val editableFields = credential.payload.fields.map { f ->
            val t = templatesByKey[f.templateKey]
            val resolvedType = t?.inputType ?: if (f.isSecret) FieldInputType.SECRET else FieldInputType.TEXT
            val initialValue = when (resolvedType) {
                FieldInputType.CARD_NUMBER -> f.value.filter { it.isDigit() }.take(19)
                FieldInputType.EXPIRY -> f.value.filter { it.isDigit() }.take(4)
                else -> f.value
            }
            EditableField(
                id = f.id,
                label = f.label,
                value = initialValue,
                inputType = resolvedType,
                isSecret = f.isSecret,
                isCustom = f.isCustom,
                canGenerate = t?.canGenerate ?: f.isSecret,
                generatePin = t?.generatePin ?: false,
                templateKey = f.templateKey,
                placeholder = t?.placeholder ?: ""
            )
        }
        _editorDraft.value = CredentialEditorDraft(
            existingId = credential.id,
            existingIsFavorite = credential.isFavorite,
            existingCreatedAt = credential.createdAt,
            existingSortOrder = credential.sortOrder,
            selectedCategory = credential.category,
            selectedCustomCategoryId = credential.customCategoryId,
            title = credential.payload.title,
            notes = credential.payload.notes,
            accentKey = credential.payload.accentKey,
            tags = credential.payload.tags,
            fields = editableFields,
            returnToDetailId = if (returnToDetail) credential.id else null
        )
        _showHealthSheet.value = false
        _overlayState.value = VaultOverlayState.AddEdit
    }

    fun updateEditorDraft(transform: (CredentialEditorDraft) -> CredentialEditorDraft) {
        val current = _editorDraft.value ?: return
        _editorDraft.value = transform(current)
    }

    fun switchDraftCategory(newCategory: CredentialCategory) {
        val draft = _editorDraft.value ?: return
        if (draft.selectedCustomCategoryId == null && draft.selectedCategory == newCategory) return
        _editorDraft.value = draft.copy(
            selectedCustomCategoryId = null,
            selectedCategory = newCategory,
            fields = mergeTemplateFields(
                draft.fields,
                newCategory.templates,
                draft.prefillSecret,
                draft.prefillIsPin
            )
        )
    }

    fun switchDraftCustomCategory(customCategoryId: String) {
        val draft = _editorDraft.value ?: return
        if (draft.selectedCustomCategoryId == customCategoryId) return
        val wasCustom = draft.selectedCustomCategoryId != null
        _editorDraft.value = draft.copy(
            selectedCustomCategoryId = customCategoryId,
            selectedCategory = CredentialCategory.SECURE_NOTES,
            fields = if (!wasCustom) {
                mergeTemplateFields(
                    draft.fields,
                    CredentialCategory.defaultCustomTemplates(),
                    draft.prefillSecret,
                    draft.prefillIsPin
                )
            } else {
                draft.fields
            }
        )
    }

    fun saveEditorDraft(onSaved: () -> Unit = {}) {
        val draft = _editorDraft.value ?: return
        val cleanTitle = draft.title.trim()
        if (cleanTitle.isEmpty()) {
            _editorDraft.value = draft.copy(titleError = "Enter a label or bank/service name.")
            return
        }
        val savedFields = draft.fields
            .filter { it.value.isNotBlank() || it.isCustom }
            .map {
                val persistedValue = when (it.inputType) {
                    FieldInputType.CARD_NUMBER -> formatCardNumber(it.value)
                    FieldInputType.EXPIRY -> formatExpiry(it.value)
                    else -> it.value.trim()
                }
                CredentialField(
                    id = it.id,
                    label = it.label.trim(),
                    value = persistedValue,
                    isSecret = it.isSecret,
                    isCustom = it.isCustom,
                    templateKey = it.templateKey
                )
            }
        val isNew = draft.existingId == null
        val record = DecryptedCredential(
            id = draft.existingId ?: UUID.randomUUID().toString(),
            category = if (draft.selectedCustomCategoryId != null) {
                CredentialCategory.SECURE_NOTES
            } else {
                draft.selectedCategory
            },
            isFavorite = draft.existingIsFavorite,
            createdAt = draft.existingCreatedAt,
            updatedAt = System.currentTimeMillis(),
            payload = CredentialPayload(
                title = cleanTitle,
                fields = savedFields,
                notes = draft.notes.trim(),
                accentKey = draft.accentKey,
                tags = draft.tags
            ),
            customCategoryId = draft.selectedCustomCategoryId,
            sortOrder = draft.existingSortOrder
        )
        val returnId = draft.returnToDetailId
        saveCredential(record, isNew = isNew) {
            _editorDraft.value = null
            _overlayState.value = if (returnId != null) {
                VaultOverlayState.Detail(returnId)
            } else {
                VaultOverlayState.None
            }
            onSaved()
        }
    }

    private fun resetNavigationState() {
        _currentTab.value = VaultTab.VAULT
        _openedCategoryKey.value = null
        _overlayState.value = VaultOverlayState.None
        _editorDraft.value = null
        _customCategoryDialogState.value = null
        _showCategoryPickerSheet.value = false
        _showHealthSheet.value = false
        _filter.value = VaultHomeFilter()
    }

    // --- Recently Viewed & Health Ignore ---

    fun recordRecentlyViewed(credentialId: String) {
        val current = _recentCredentialIds.value.toMutableList()
        current.remove(credentialId)
        current.add(0, credentialId)
        val trimmed = current.take(MAX_RECENT_ITEMS)
        _recentCredentialIds.value = trimmed
        saveStringList(KEY_RECENT_IDS, trimmed)
    }

    fun toggleIgnoreHealthFinding(credentialId: String) {
        val next = _ignoredHealthIds.value.toMutableSet()
        val added = if (credentialId in next) {
            next.remove(credentialId)
            false
        } else {
            next.add(credentialId)
            true
        }
        _ignoredHealthIds.value = next
        saveStringList(KEY_IGNORED_HEALTH_IDS, next.toList())
        viewModelScope.launch {
            _messages.emit(
                if (added) "Marked as ignored in Vault Health"
                else "Restored to Vault Health overview"
            )
        }
    }

    // --- Drag-to-Reorder Persistence ---

    fun reorderCategoryGrid(orderedKeys: List<String>) {
        _categoryGridOrder.value = orderedKeys
        saveStringList(KEY_CATEGORY_GRID_ORDER, orderedKeys)
        val customOrderedIds = orderedKeys
            .filter { CredentialCategory.isCustomKey(it) }
            .map { it.removePrefix(CredentialCategory.CUSTOM_PREFIX) }
        if (customOrderedIds.isNotEmpty()) {
            viewModelScope.launch {
                repository.saveCustomCategoryOrders(customOrderedIds)
            }
        }
    }

    fun reorderCredentialsInVisibleList(orderedVisibleIds: List<String>) {
        if (orderedVisibleIds.size < 2) return
        val currentAll = _allCredentials.value
        val byId = currentAll.associateBy { it.id }
        val visibleSet = orderedVisibleIds.toSet()
        val reorderedQueue = ArrayDeque(orderedVisibleIds.mapNotNull { byId[it] })
        val mergedAll = currentAll.map { item ->
            if (item.id in visibleSet && reorderedQueue.isNotEmpty()) {
                reorderedQueue.removeFirst()
            } else {
                item
            }
        }
        _allCredentials.value = mergedAll.mapIndexed { idx, cred -> cred.copy(sortOrder = idx) }
        viewModelScope.launch {
            repository.saveCredentialOrders(mergedAll.map { it.id })
        }
    }

    // --- Multi-Select Batch Operations ---

    fun batchSetFavorites(ids: Set<String>, isFavorite: Boolean) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setFavorites(ids.toList(), isFavorite)
            _messages.emit(
                if (isFavorite) "Added ${ids.size} to Favorites"
                else "Removed ${ids.size} from Favorites"
            )
        }
    }

    fun batchMoveToCategory(ids: Set<String>, targetCategoryKey: String) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.moveCredentialsToCategory(ids.toList(), targetCategoryKey)
            _messages.emit("Moved ${ids.size} ${if (ids.size == 1) "entry" else "entries"}")
        }
    }

    fun batchDeleteCredentials(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deleteCredentials(ids.toList())
            val cleanedRecent = _recentCredentialIds.value.filterNot { it in ids }
            _recentCredentialIds.value = cleanedRecent
            saveStringList(KEY_RECENT_IDS, cleanedRecent)
            _messages.emit("Deleted ${ids.size} ${if (ids.size == 1) "entry" else "entries"}")
        }
    }

    // --- Session & Auth ---

    fun refreshBiometricAvailability() {
        _biometricSupported.value = BiometricKeyManager.isBiometricAvailable(getApplication())
    }

    private fun publishLockedState(cfg: VaultConfigEntity) {
        val now = System.currentTimeMillis()
        val remainingSec = ((cfg.lockedUntilMillis - now + 999L) / 1000L).toInt().coerceAtLeast(0)
        val blob = if (cfg.biometricEnabled &&
            !cfg.biometricWrappedKeyBase64.isNullOrBlank() &&
            !cfg.biometricWrapIvBase64.isNullOrBlank()
        ) {
            EncryptedBlob(cfg.biometricWrapIvBase64, cfg.biometricWrappedKeyBase64)
        } else {
            null
        }
        _sessionState.value = VaultSessionState.Locked(
            biometricAvailable = _biometricSupported.value,
            biometricEnabled = cfg.biometricEnabled && blob != null,
            failedAttempts = cfg.failedAttempts,
            cooldownSeconds = remainingSec,
            biometricBlob = blob
        )
        startCooldownTickerIfNeeded(cfg.lockedUntilMillis)
    }

    private fun startCooldownTickerIfNeeded(lockedUntilMillis: Long) {
        cooldownJob?.cancel()
        if (lockedUntilMillis <= System.currentTimeMillis()) return
        cooldownJob = viewModelScope.launch {
            while (true) {
                val left = ((lockedUntilMillis - System.currentTimeMillis() + 999L) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                val current = _sessionState.value
                if (current is VaultSessionState.Locked) {
                    _sessionState.value = current.copy(cooldownSeconds = left)
                }
                if (left <= 0) break
                delay(1_000L)
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun setupMasterPassword(password: String, confirm: String, acknowledged: Boolean) {
        if (password.length < 8) {
            _authError.value = "Master password must be at least 8 characters."
            return
        }
        if (password != confirm) {
            _authError.value = "Passwords do not match."
            return
        }
        if (!acknowledged) {
            _authError.value = "Please confirm you understand offline password recovery."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            _authError.value = null
            val chars = password.toCharArray()
            try {
                val key = repository.createVault(chars)
                activeVaultKey = key
                _allCredentials.value = emptyList()
                _customCategories.value = emptyList()
                resetNavigationState()
                _sessionState.value = VaultSessionState.Unlocked
                if (_biometricSupported.value) {
                    _promptBiometricSetup.value = true
                }
                _messages.emit("Vault created and sealed offline")
            } finally {
                VaultCrypto.zeroize(chars)
                _isBusy.value = false
            }
        }
    }

    fun dismissBiometricSetupPrompt() {
        _promptBiometricSetup.value = false
    }

    fun unlockWithPassword(password: String) {
        val current = _sessionState.value
        if (current is VaultSessionState.Locked && current.cooldownSeconds > 0) {
            _authError.value = "Too many attempts. Wait ${current.cooldownSeconds}s."
            return
        }
        if (password.isEmpty()) {
            _authError.value = "Enter your master password."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            _authError.value = null
            val chars = password.toCharArray()
            try {
                val key = repository.unlockWithPassword(chars)
                if (key != null) {
                    onVaultKeyUnlocked(key)
                } else {
                    val refreshed = repository.getConfig()
                    if (refreshed != null) {
                        publishLockedState(refreshed)
                        val wait = ((refreshed.lockedUntilMillis - System.currentTimeMillis() + 999L) / 1000L)
                            .toInt()
                            .coerceAtLeast(0)
                        _authError.value = if (wait > 0) {
                            "Incorrect password. Cooldown active (${wait}s)."
                        } else {
                            "Incorrect master password (${refreshed.failedAttempts} failed)."
                        }
                    } else {
                        _authError.value = "Incorrect master password."
                    }
                }
            } finally {
                VaultCrypto.zeroize(chars)
                _isBusy.value = false
            }
        }
    }

    fun onBiometricUnlocked(key: ByteArray) {
        viewModelScope.launch {
            repository.clearLockoutOnBiometricSuccess()
            _authError.value = null
            onVaultKeyUnlocked(key)
        }
    }

    fun onBiometricKeyInvalidated() {
        viewModelScope.launch {
            repository.disableBiometric()
            _authError.value = "Device biometrics changed. Unlock with master password to re-enable."
        }
    }

    fun onBiometricError(message: String) {
        _authError.value = message
    }

    private suspend fun onVaultKeyUnlocked(key: ByteArray) {
        activeVaultKey?.let { VaultCrypto.zeroize(it) }
        activeVaultKey = key
        _allCredentials.value = repository.decryptAll(latestEncryptedRows, key)
        _customCategories.value = repository.decryptAllCustomCategories(latestEncryptedCategories, key)
        recordUserActivity()
        _sessionState.value = VaultSessionState.Unlocked
    }

    fun getActiveVaultKeyCopy(): ByteArray? = activeVaultKey?.copyOf()

    fun completeBiometricEnrollment(wrappedBlob: EncryptedBlob) {
        viewModelScope.launch {
            repository.saveBiometricEnrollment(wrappedBlob)
            _promptBiometricSetup.value = false
            _messages.emit("Biometric unlock enabled")
        }
    }

    fun disableBiometricUnlock() {
        viewModelScope.launch {
            repository.disableBiometric()
            _messages.emit("Biometric unlock turned off")
        }
    }

    /**
     * Seals the vault by zeroizing the active AES key and purging decrypted lists immediately.
     * - On automatic lock (`manual = false`, e.g. switching apps / idle timeout): keeps the
     *   current route, opened category, search query, dialogs, and unsaved editor draft in
     *   volatile RAM so unlocking returns the user to the exact place they left off.
     * - On manual lock (`manual = true`): cleanly resets all navigation state and drafts.
     */
    fun lockVault(manual: Boolean = false) {
        if (!manual && suppressNextAutoLock) {
            return
        }
        activeVaultKey?.let { VaultCrypto.zeroize(it) }
        activeVaultKey = null
        _allCredentials.value = emptyList()
        _customCategories.value = emptyList()
        _pendingImport.value = null
        _authError.value = null
        _promptBiometricSetup.value = false
        if (manual) {
            resetNavigationState()
        }
        val cfg = _config.value
        if (cfg == null) {
            _sessionState.value = VaultSessionState.NeedsSetup
        } else {
            publishLockedState(cfg)
        }
    }

    fun updateSearchQuery(query: String) {
        _filter.value = _filter.value.copy(searchQuery = query)
    }

    fun saveCustomCategory(
        name: String,
        iconKey: String,
        accentKey: String,
        existingId: String? = null,
        onSaved: (CustomCategory) -> Unit = {}
    ) {
        val key = activeVaultKey ?: return
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val existing = existingId?.let { id -> _customCategories.value.firstOrNull { it.id == id } }
        val category = if (existing != null) {
            existing.copy(
                name = cleanName,
                iconKey = iconKey,
                accentKey = accentKey
            )
        } else {
            CustomCategory(
                name = cleanName,
                iconKey = iconKey,
                accentKey = accentKey
            )
        }
        viewModelScope.launch {
            repository.saveCustomCategory(category, key, isNew = existing == null)
            if (existing == null) {
                val updatedOrder = (_categoryGridOrder.value + category.storageKey).distinct()
                _categoryGridOrder.value = updatedOrder
                saveStringList(KEY_CATEGORY_GRID_ORDER, updatedOrder)
            }
            _messages.emit(if (existing != null) "Category updated" else "Category \"$cleanName\" added")
            onSaved(category)
        }
    }

    fun deleteCustomCategory(category: CustomCategory, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCustomCategory(category)
            if (_openedCategoryKey.value == category.storageKey) {
                _openedCategoryKey.value = null
            }
            val updatedOrder = _categoryGridOrder.value.filterNot { it == category.storageKey }
            _categoryGridOrder.value = updatedOrder
            saveStringList(KEY_CATEGORY_GRID_ORDER, updatedOrder)
            _messages.emit("Category removed — entries moved to Secure Notes")
            onDeleted()
        }
    }

    fun saveCredential(
        credential: DecryptedCredential,
        isNew: Boolean = false,
        onSaved: () -> Unit
    ) {
        val key = activeVaultKey ?: return
        viewModelScope.launch {
            repository.saveCredential(credential, key, isNew = isNew)
            _messages.emit("Saved securely offline")
            onSaved()
        }
    }

    fun toggleFavorite(credential: DecryptedCredential) {
        viewModelScope.launch {
            repository.setFavorite(credential.id, !credential.isFavorite)
        }
    }

    fun deleteCredential(id: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCredential(id)
            val cleanedRecent = _recentCredentialIds.value.filterNot { it == id }
            _recentCredentialIds.value = cleanedRecent
            saveStringList(KEY_RECENT_IDS, cleanedRecent)
            _messages.emit("Credential deleted")
            onDeleted()
        }
    }

    fun copySensitive(label: String, value: String) {
        if (value.isBlank()) return
        clipboardGuard.copySensitive(label, value)
    }

    fun clearClipboardNow() {
        clipboardGuard.clearNow()
        viewModelScope.launch {
            _messages.emit("Clipboard cleared")
        }
    }

    fun changeMasterPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val key = activeVaultKey ?: run {
            onResult(false, "Vault is locked.")
            return
        }
        if (newPassword.length < 8) {
            onResult(false, "New password must be at least 8 characters.")
            return
        }
        if (newPassword != confirmPassword) {
            onResult(false, "New passwords do not match.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val curChars = currentPassword.toCharArray()
            val newChars = newPassword.toCharArray()
            try {
                val ok = repository.changeMasterPassword(curChars, newChars, key)
                if (ok) {
                    onResult(true, "Master password updated.")
                    _messages.emit("Master password changed")
                } else {
                    onResult(false, "Current master password is incorrect.")
                }
            } finally {
                VaultCrypto.zeroize(curChars)
                VaultCrypto.zeroize(newChars)
                _isBusy.value = false
            }
        }
    }

    suspend fun buildEncryptedBackupJson(backupPassword: String): String? {
        val chars = backupPassword.toCharArray()
        return withContext(Dispatchers.Default) {
            try {
                BackupCodec.createEncryptedBackup(
                    credentials = _allCredentials.value,
                    backupPassword = chars,
                    customCategories = _customCategories.value
                )
            } catch (_: Exception) {
                null
            } finally {
                VaultCrypto.zeroize(chars)
            }
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch { _messages.emit(message) }
    }

    fun prepareBackupImport(
        rawContent: String,
        backupPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val chars = backupPassword.toCharArray()
            try {
                val decrypted = withContext(Dispatchers.Default) {
                    BackupCodec.decryptBackup(rawContent, chars)
                }
                _pendingImport.value = PendingBackupImport(decrypted)
                val catNote = if (decrypted.customCategories.isNotEmpty()) {
                    ", ${decrypted.customCategories.size} custom categories"
                } else ""
                onResult(true, "Backup verified (${decrypted.credentials.size} items$catNote).")
            } catch (e: Exception) {
                val msg = when (e) {
                    is IllegalArgumentException -> e.message ?: "Invalid backup file."
                    else -> "Wrong backup password or corrupted file."
                }
                onResult(false, msg)
            } finally {
                VaultCrypto.zeroize(chars)
                _isBusy.value = false
            }
        }
    }

    fun cancelPendingImport() {
        _pendingImport.value = null
    }

    fun commitPendingImport(replaceExisting: Boolean) {
        val pending = _pendingImport.value ?: return
        val key = activeVaultKey ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.importCredentials(
                    credentials = pending.backup.credentials,
                    vaultKey = key,
                    replaceExisting = replaceExisting,
                    customCategories = pending.backup.customCategories
                )
                _pendingImport.value = null
                val action = if (replaceExisting) "Restored" else "Merged"
                _messages.emit("$action ${pending.backup.credentials.size} encrypted items")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun wipeVault(currentPassword: String, confirmation: String, onResult: (Boolean, String) -> Unit) {
        if (confirmation.trim().uppercase() != "ERASE") {
            onResult(false, "Type ERASE to confirm permanent deletion.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val chars = currentPassword.toCharArray()
            try {
                val testKey = repository.unlockWithPassword(chars)
                if (testKey == null) {
                    onResult(false, "Current master password is incorrect.")
                    return@launch
                }
                VaultCrypto.zeroize(testKey)
                clipboardGuard.clearNow()
                repository.wipeVault()
                prefs.edit()
                    .remove(KEY_IDLE_AUTO_LOCK_SECONDS)
                    .remove(KEY_CATEGORY_GRID_ORDER)
                    .remove(KEY_RECENT_IDS)
                    .remove(KEY_IGNORED_HEALTH_IDS)
                    .apply()
                _idleAutoLockSeconds.value = IdleAutoLockOption.DEFAULT_SECONDS
                _categoryGridOrder.value = emptyList()
                _recentCredentialIds.value = emptyList()
                _ignoredHealthIds.value = emptySet()
                activeVaultKey?.let { VaultCrypto.zeroize(it) }
                activeVaultKey = null
                _allCredentials.value = emptyList()
                _customCategories.value = emptyList()
                resetNavigationState()
                _sessionState.value = VaultSessionState.NeedsSetup
                onResult(true, "Vault permanently erased.")
                _messages.emit("Vault erased from device")
            } finally {
                VaultCrypto.zeroize(chars)
                _isBusy.value = false
            }
        }
    }

    // --- Offline Generator Controls ---

    fun updateGeneratorOptions(transform: (GeneratorOptions) -> GeneratorOptions) {
        val next = transform(_generatorOptions.value)
        _generatorOptions.value = next
        _generatedSecret.value = PasswordGenerator.generate(next)
    }

    fun setGeneratorMode(mode: GeneratorMode) {
        updateGeneratorOptions { it.copy(mode = mode) }
    }

    fun regenerateSecret() {
        _generatedSecret.value = PasswordGenerator.generate(_generatorOptions.value)
    }

    private fun loadStringList(key: String): List<String> {
        val raw = prefs.getString(key, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    private fun saveStringList(key: String, values: List<String>) {
        prefs.edit().putString(key, values.joinToString(",")).apply()
    }

    override fun onCleared() {
        super.onCleared()
        activeVaultKey?.let { VaultCrypto.zeroize(it) }
        activeVaultKey = null
    }

    companion object {
        const val CATEGORY_KEY_ALL = "ALL"
        const val CATEGORY_KEY_FAVORITES = "FAVORITES"
        const val CATEGORY_KEY_RECENT = "RECENT"
        private const val MAX_RECENT_ITEMS = 5
        private const val PREFS_NAME = "ironvault_prefs"
        private const val KEY_IDLE_AUTO_LOCK_SECONDS = "idle_auto_lock_seconds"
        private const val KEY_IS_DARK_MODE = "is_dark_mode"
        private const val KEY_CATEGORY_GRID_ORDER = "category_grid_order"
        private const val KEY_RECENT_IDS = "recent_credential_ids"
        private const val KEY_IGNORED_HEALTH_IDS = "ignored_health_ids"
    }
}

private fun buildTemplateFields(
    templates: List<FieldTemplate>,
    prefillSecret: String?,
    prefillIsPin: Boolean
): List<EditableField> {
    var usedPrefill = false
    return templates.map { t ->
        val shouldPrefill = !usedPrefill &&
                !prefillSecret.isNullOrBlank() &&
                t.canGenerate &&
                (if (prefillIsPin) t.generatePin else !t.generatePin)
        if (shouldPrefill) usedPrefill = true
        EditableField(
            label = t.label,
            value = if (shouldPrefill) prefillSecret.orEmpty() else "",
            inputType = t.inputType,
            isSecret = t.isSecret,
            canGenerate = t.canGenerate,
            generatePin = t.generatePin,
            templateKey = t.key,
            placeholder = t.placeholder
        )
    }
}

private fun mergeTemplateFields(
    currentFields: List<EditableField>,
    newTemplates: List<FieldTemplate>,
    prefillSecret: String?,
    prefillIsPin: Boolean
): List<EditableField> {
    val existingCustom = currentFields.filter { it.isCustom }
    val nonEmptyByKey = currentFields.filter { !it.isCustom && it.value.isNotBlank() }
        .associateBy { it.templateKey }
    val merged = buildTemplateFields(newTemplates, prefillSecret, prefillIsPin).map { tmpl ->
        val kept = nonEmptyByKey[tmpl.templateKey]
        if (kept != null) tmpl.copy(value = kept.value) else tmpl
    }
    return merged + existingCustom
}
