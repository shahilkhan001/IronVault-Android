package com.ironvault.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.ironvault.data.model.CredentialCategory
import com.ironvault.data.model.CredentialPayload
import com.ironvault.data.model.CustomCategory
import com.ironvault.data.model.FieldInputType
import com.ironvault.security.GeneratorMode
import com.ironvault.security.GeneratorOptions
import com.ironvault.security.PasswordGenerator
import com.ironvault.ui.components.CategoryIconBadge
import com.ironvault.ui.components.CustomCategoryIconBadge
import com.ironvault.ui.components.HardenDialogWindow
import com.ironvault.ui.components.ObsidianCard
import com.ironvault.ui.components.credentialAccentStripeColor
import com.ironvault.ui.components.customCategoryAccentChoices
import com.ironvault.ui.components.customCategoryAccentColor
import com.ironvault.ui.components.vaultAmbientBackground
import com.ironvault.ui.state.CredentialEditorDraft
import com.ironvault.ui.state.EditableField
import com.ironvault.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditCredentialScreen(
    draft: CredentialEditorDraft,
    customCategories: List<CustomCategory> = emptyList(),
    onUpdateDraft: ((CredentialEditorDraft) -> CredentialEditorDraft) -> Unit,
    onSwitchCategory: (CredentialCategory) -> Unit,
    onSwitchCustomCategory: (String) -> Unit,
    onCreateCustomCategory: () -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    BackHandler(onBack = onBack)
    val haptics = LocalHapticFeedback.current

    val isEditing = draft.existingId != null
    val selectedCustomCategory = draft.selectedCustomCategoryId?.let { id ->
        customCategories.firstOrNull { it.id == id }
    }
    val activeCategoryDisplayName = selectedCustomCategory?.name ?: draft.selectedCategory.displayName
    val accentChoices = customCategoryAccentChoices()
    val chosenStripeColor = credentialAccentStripeColor(draft.accentKey)

    var showCustomFieldDialog by remember { mutableStateOf(false) }
    var showCustomTagDialog by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .vaultAmbientBackground()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Cancel",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (isEditing) "Edit Credential" else "New Credential",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("editor_save_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save", style = MaterialTheme.typography.labelLarge)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Compact selected category banner (category picker stays collapsed unless user taps Change)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (selectedCustomCategory != null) {
                            CustomCategoryIconBadge(customCategory = selectedCustomCategory, sizeDp = 36)
                        } else {
                            CategoryIconBadge(category = draft.selectedCategory, sizeDp = 36)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Category",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = activeCategoryDisplayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(
                            onClick = { showCategoryPicker = !showCategoryPicker },
                            modifier = Modifier.testTag("editor_toggle_category_picker")
                        ) {
                            Text(
                                text = if (showCategoryPicker) "Done" else "Change",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showCategoryPicker,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (cat in CredentialCategory.entries) {
                            val selected = draft.selectedCustomCategoryId == null && draft.selectedCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onSwitchCategory(cat)
                                    showCategoryPicker = false
                                },
                                label = { Text(cat.shortName, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                )
                            )
                        }
                        for (custom in customCategories) {
                            val selected = draft.selectedCustomCategoryId == custom.id
                            val accent = customCategoryAccentColor(custom.accentKey)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onSwitchCustomCategory(custom.id)
                                    showCategoryPicker = false
                                },
                                label = { Text(custom.name, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.2f),
                                    selectedLabelColor = accent,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = accent.copy(alpha = 0.35f),
                                    selectedBorderColor = accent.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.testTag("editor_chip_custom_${custom.id}")
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = {
                                showCategoryPicker = false
                                onCreateCustomCategory()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("New", style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MaterialTheme.colorScheme.primary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = false,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("editor_new_custom_category_chip")
                        )
                    }
                }

                // Title
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { next ->
                        onUpdateDraft { it.copy(title = next, titleError = null) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_title_input"),
                    label = { Text("Title / Bank / Service Name") },
                    placeholder = {
                        Text(
                            when (draft.selectedCategory) {
                                CredentialCategory.INTERNET_BANKING -> "e.g. HDFC Net Banking"
                                CredentialCategory.MOBILE_BANKING -> "e.g. SBI YONO App"
                                CredentialCategory.ATM_CARDS -> "e.g. Axis Debit Card"
                                CredentialCategory.EMAILS -> "e.g. Primary Gmail"
                                else -> "Enter a clear name"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    isError = draft.titleError != null,
                    supportingText = draft.titleError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )

                // Tailored fields card
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = chosenStripeColor?.copy(alpha = 0.45f)
                        ?: MaterialTheme.colorScheme.outlineVariant
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "$activeCategoryDisplayName Fields",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        draft.fields.forEachIndexed { idx, field ->
                            val isShown = !field.isSecret || (field.id in draft.visibleSecretIds)
                            val kbType = when (field.inputType) {
                                FieldInputType.NUMBER, FieldInputType.CARD_NUMBER, FieldInputType.EXPIRY -> KeyboardType.Number
                                FieldInputType.EMAIL -> KeyboardType.Email
                                FieldInputType.PHONE -> KeyboardType.Phone
                                FieldInputType.SECRET -> KeyboardType.Password
                                else -> KeyboardType.Text
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (field.isSecret) "${field.label} • Masked" else field.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (field.canGenerate) {
                                        TextButton(
                                            onClick = {
                                                val generated = if (field.generatePin) {
                                                    PasswordGenerator.generate(
                                                        GeneratorOptions(
                                                            mode = GeneratorMode.PIN,
                                                            pinLength = 6,
                                                            avoidWeakPinPatterns = true
                                                        )
                                                    ).value
                                                } else {
                                                    PasswordGenerator.generate(
                                                        GeneratorOptions(
                                                            mode = GeneratorMode.PASSWORD,
                                                            length = 18
                                                        )
                                                    ).value
                                                }
                                                onUpdateDraft { cur ->
                                                    val updatedFields = cur.fields.toMutableList()
                                                    if (idx in updatedFields.indices) {
                                                        updatedFields[idx] = field.copy(value = generated)
                                                    }
                                                    cur.copy(
                                                        fields = updatedFields,
                                                        visibleSecretIds = cur.visibleSecretIds + field.id
                                                    )
                                                }
                                            },
                                            modifier = Modifier.testTag("editor_generate_${field.templateKey}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (field.generatePin) "Gen PIN" else "Generate",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    if (field.isCustom) {
                                        IconButton(
                                            onClick = {
                                                onUpdateDraft { cur ->
                                                    cur.copy(fields = cur.fields.filterNot { it.id == field.id })
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remove custom field",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = field.value,
                                    onValueChange = { raw ->
                                        val nextValue = when (field.inputType) {
                                            FieldInputType.CARD_NUMBER -> raw.filter { it.isDigit() }.take(19)
                                            FieldInputType.EXPIRY -> raw.filter { it.isDigit() }.take(4)
                                            else -> raw
                                        }
                                        onUpdateDraft { cur ->
                                            val updatedFields = cur.fields.toMutableList()
                                            if (idx in updatedFields.indices) {
                                                updatedFields[idx] = field.copy(value = nextValue)
                                            }
                                            cur.copy(fields = updatedFields)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = {
                                        if (field.placeholder.isNotBlank()) {
                                            Text(field.placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    trailingIcon = if (field.isSecret) {
                                        {
                                            IconButton(onClick = {
                                                onUpdateDraft { cur ->
                                                    val nextVis = if (field.id in cur.visibleSecretIds) {
                                                        cur.visibleSecretIds - field.id
                                                    } else {
                                                        cur.visibleSecretIds + field.id
                                                    }
                                                    cur.copy(visibleSecretIds = nextVis)
                                                }
                                            }) {
                                                Icon(
                                                    imageVector = if (isShown) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                    contentDescription = if (isShown) "Hide value" else "Show value",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    } else null,
                                    singleLine = field.inputType != FieldInputType.MULTILINE,
                                    minLines = if (field.inputType == FieldInputType.MULTILINE) 3 else 1,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    visualTransformation = when {
                                        !isShown -> PasswordVisualTransformation()
                                        field.inputType == FieldInputType.CARD_NUMBER -> CardNumberVisualTransformation()
                                        field.inputType == FieldInputType.EXPIRY -> ExpiryVisualTransformation()
                                        else -> VisualTransformation.None
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = kbType),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = obsidianFieldColors()
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showCustomFieldDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("editor_add_custom_field_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Custom Field", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Personalize Card: Accent Color Stripe & Quick Tags (encrypted & backed up)
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Card Style & Tags",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // "Default" swatch — visually distinct neutral slate with Check when selected
                            val isDefault = draft.accentKey.isBlank()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onUpdateDraft { it.copy(accentKey = "") } }
                                    .semantics { contentDescription = "Default card accent" }
                                    .testTag("editor_accent_default"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .requiredSize(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                                        .border(
                                            width = if (isDefault) 2.5.dp else 0.dp,
                                            color = if (isDefault) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isDefault) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            accentChoices.forEach { option ->
                                val selected = draft.accentKey == option.key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onUpdateDraft { it.copy(accentKey = option.key) } }
                                        .semantics { contentDescription = "${option.label} card stripe" }
                                        .testTag("editor_accent_${option.key}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .requiredSize(28.dp)
                                            .clip(CircleShape)
                                            .background(option.color)
                                            .border(
                                                width = if (selected) 2.5.dp else 0.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val allTagChips = (CredentialPayload.suggestedQuickTags + draft.tags).distinct()
                            allTagChips.forEach { tag ->
                                val selected = draft.tags.contains(tag)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateDraft { cur ->
                                            val nextTags = if (selected) cur.tags - tag else cur.tags + tag
                                            cur.copy(tags = nextTags)
                                        }
                                    },
                                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = (chosenStripeColor ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.2f),
                                        selectedLabelColor = chosenStripeColor ?: MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        selectedBorderColor = (chosenStripeColor ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.testTag("editor_tag_$tag")
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = { showCustomTagDialog = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                label = { Text("Tag", style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.primary,
                                    iconColor = MaterialTheme.colorScheme.primary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.testTag("editor_add_custom_tag_chip")
                            )
                        }
                    }
                }

                // Encrypted notes
                OutlinedTextField(
                    value = draft.notes,
                    onValueChange = { next -> onUpdateDraft { it.copy(notes = next) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_notes_input"),
                    label = { Text("Encrypted Notes") },
                    placeholder = { Text("Security questions, recovery tips, branch address…", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianFieldColors()
                )

                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (showCustomFieldDialog) {
        AddCustomFieldDialog(
            onDismiss = { showCustomFieldDialog = false },
            onAdd = { label, secret ->
                onUpdateDraft { cur ->
                    cur.copy(
                        fields = cur.fields + EditableField(
                            label = label,
                            inputType = if (secret) FieldInputType.SECRET else FieldInputType.TEXT,
                            isSecret = secret,
                            isCustom = true,
                            canGenerate = secret
                        )
                    )
                }
                showCustomFieldDialog = false
            }
        )
    }

    if (showCustomTagDialog) {
        AddCustomTagDialog(
            onDismiss = { showCustomTagDialog = false },
            onAdd = { tag ->
                onUpdateDraft { cur ->
                    if (cur.tags.any { it.equals(tag, ignoreCase = true) }) cur
                    else cur.copy(tags = cur.tags + tag)
                }
                showCustomTagDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomFieldDialog(
    onDismiss: () -> Unit,
    onAdd: (label: String, isSecret: Boolean) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var maskAsSecret by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Add Custom Field", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            HardenDialogWindow()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Field Label") },
                    placeholder = { Text("e.g. TPIN, Security Code", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = obsidianFieldColors()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mask as secret", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = maskAsSecret,
                        onCheckedChange = { maskAsSecret = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (label.isNotBlank()) onAdd(label.trim(), maskAsSecret) },
                enabled = label.isNotBlank()
            ) {
                Text("Add", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun AddCustomTagDialog(
    onDismiss: () -> Unit,
    onAdd: (tag: String) -> Unit
) {
    var tag by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Add Quick Tag", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            HardenDialogWindow()
            OutlinedTextField(
                value = tag,
                onValueChange = { if (it.length <= 18) tag = it },
                label = { Text("Tag Name") },
                placeholder = { Text("e.g. Travel, Tax, Joint", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = obsidianFieldColors()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (tag.isNotBlank()) onAdd(tag.trim()) },
                enabled = tag.isNotBlank()
            ) {
                Text("Add", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

private class CardNumberVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val formatted = digits.chunked(4).joinToString(" ")
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, digits.length)
                if (clamped == 0) return 0
                return (clamped + (clamped - 1) / 4).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                val spacesBefore = formatted.take(clamped).count { it == ' ' }
                return (clamped - spacesBefore).coerceIn(0, digits.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

private class ExpiryVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val formatted = if (digits.length > 2) "${digits.take(2)}/${digits.drop(2)}" else digits
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, digits.length)
                return if (clamped <= 2) clamped else (clamped + 1).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                return if (clamped <= 2) clamped else (clamped - 1).coerceIn(0, digits.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}
