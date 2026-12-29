package com.ironvault.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.AddModerator
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironvault.security.GeneratedSecret
import com.ironvault.security.GeneratorMode
import com.ironvault.security.GeneratorOptions
import com.ironvault.ui.components.ObsidianCard
import com.ironvault.ui.components.OfflineStatusPill
import com.ironvault.ui.components.PasswordStrengthBar
import com.ironvault.ui.components.buildColorizedSecret
import com.ironvault.ui.components.vaultAmbientBackground
import com.ironvault.ui.theme.JetBrainsMonoFamily
import com.ironvault.ui.theme.VaultTheme
import kotlin.math.roundToInt

@Composable
fun GeneratorScreen(
    options: GeneratorOptions,
    generated: GeneratedSecret,
    onModeChange: (GeneratorMode) -> Unit,
    onUpdateOptions: ((GeneratorOptions) -> GeneratorOptions) -> Unit,
    onRegenerate: () -> Unit,
    onCopy: (label: String, value: String) -> Unit,
    onSaveToVault: (value: String, isPin: Boolean) -> Unit
) {
    val ext = VaultTheme.extended
    val haptics = LocalHapticFeedback.current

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Generator",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Strong unique secrets via offline SecureRandom",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OfflineStatusPill(text = "Offline RNG")
            }

            // Mode selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GeneratorMode.entries.forEach { mode ->
                    val selected = options.mode == mode
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onModeChange(mode)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("gen_mode_${mode.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Output Display Card
            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        AnimatedContent(
                            targetState = generated.value,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "generated_secret_anim",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 22.dp)
                        ) { secret ->
                            Text(
                                text = buildColorizedSecret(
                                    secret = secret,
                                    digitColor = ext.digitChar,
                                    symbolColor = ext.symbolChar,
                                    letterColor = MaterialTheme.colorScheme.onSurface
                                ),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = when {
                                        options.mode == GeneratorMode.PIN -> 32.sp
                                        secret.length > 34 -> 17.sp
                                        secret.length > 24 -> 19.sp
                                        else -> 22.sp
                                    },
                                    lineHeight = 30.sp,
                                    letterSpacing = if (options.mode == GeneratorMode.PIN) 4.sp else 0.8.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generator_output_text")
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    PasswordStrengthBar(
                        score = generated.strengthScore,
                        label = generated.strengthLabel,
                        subtitle = "${generated.entropyBits.roundToInt()} bits of entropy"
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRegenerate()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("generator_regenerate_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("New", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCopy(options.mode.label, generated.value)
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("generator_copy_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Copy (30s)", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onSaveToVault(generated.value, options.mode == GeneratorMode.PIN)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generator_save_to_vault_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            Icons.Rounded.AddModerator,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Save Directly to Vault",
                            color = ext.primaryBright,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Options Card
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (options.mode) {
                        GeneratorMode.PASSWORD -> PasswordOptionsContent(options, onUpdateOptions)
                        GeneratorMode.PASSPHRASE -> PassphraseOptionsContent(options, onUpdateOptions)
                        GeneratorMode.PIN -> PinOptionsContent(options, onUpdateOptions)
                    }
                }
            }

            Spacer(Modifier.height(84.dp))
        }
    }
}

@Composable
private fun PasswordOptionsContent(
    options: GeneratorOptions,
    onUpdateOptions: ((GeneratorOptions) -> GeneratorOptions) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Length", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = "${options.length} chars",
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.primary
        )
    }
    Slider(
        value = options.length.toFloat(),
        onValueChange = { value ->
            onUpdateOptions { it.copy(length = value.roundToInt()) }
        },
        valueRange = 8f..48f,
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
        )
    )

    Text("Include Characters", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GenToggleChip("A–Z", options.includeUpper, Modifier.weight(1f)) {
            onUpdateOptions { o -> o.copy(includeUpper = ensureAtLeastOne(o, upper = !o.includeUpper)) }
        }
        GenToggleChip("a–z", options.includeLower, Modifier.weight(1f)) {
            onUpdateOptions { o -> o.copy(includeLower = ensureAtLeastOne(o, lower = !o.includeLower)) }
        }
        GenToggleChip("0–9", options.includeDigits, Modifier.weight(1f)) {
            onUpdateOptions { o -> o.copy(includeDigits = ensureAtLeastOne(o, digits = !o.includeDigits)) }
        }
        GenToggleChip("!@#", options.includeSymbols, Modifier.weight(1f)) {
            onUpdateOptions { o -> o.copy(includeSymbols = ensureAtLeastOne(o, symbols = !o.includeSymbols)) }
        }
    }

    GenSwitchRow(
        title = "Avoid look-alike characters",
        subtitle = "Skip ambiguous O, 0, I, l, 1",
        checked = options.excludeAmbiguous,
        onCheckedChange = { checked -> onUpdateOptions { it.copy(excludeAmbiguous = checked) } }
    )
}

private fun ensureAtLeastOne(
    o: GeneratorOptions,
    upper: Boolean = o.includeUpper,
    lower: Boolean = o.includeLower,
    digits: Boolean = o.includeDigits,
    symbols: Boolean = o.includeSymbols
): Boolean {
    val anyEnabled = upper || lower || digits || symbols
    return when {
        !anyEnabled -> true
        upper != o.includeUpper -> upper
        lower != o.includeLower -> lower
        digits != o.includeDigits -> digits
        else -> symbols
    }
}

@Composable
private fun PassphraseOptionsContent(
    options: GeneratorOptions,
    onUpdateOptions: ((GeneratorOptions) -> GeneratorOptions) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Words", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = "${options.wordCount} words",
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.primary
        )
    }
    Slider(
        value = options.wordCount.toFloat(),
        onValueChange = { value ->
            onUpdateOptions { it.copy(wordCount = value.roundToInt()) }
        },
        valueRange = 3f..8f,
        steps = 4,
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
        )
    )

    Text("Separator", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("-" to "Hyphen", "_" to "Underscore", "." to "Dot", " " to "Space").forEach { (sep, lbl) ->
            GenToggleChip(lbl, options.separator == sep, Modifier.weight(1f)) {
                onUpdateOptions { it.copy(separator = sep) }
            }
        }
    }

    GenSwitchRow(
        title = "Capitalize each word",
        subtitle = "Improves readability when typing",
        checked = options.capitalizeWords,
        onCheckedChange = { c -> onUpdateOptions { it.copy(capitalizeWords = c) } }
    )
    GenSwitchRow(
        title = "Append random 2-digit number",
        subtitle = "Adds extra entropy and meets digit rules",
        checked = options.appendNumber,
        onCheckedChange = { c -> onUpdateOptions { it.copy(appendNumber = c) } }
    )
}

@Composable
private fun PinOptionsContent(
    options: GeneratorOptions,
    onUpdateOptions: ((GeneratorOptions) -> GeneratorOptions) -> Unit
) {
    Text("PIN Length", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(4, 6, 8, 10).forEach { len ->
            GenToggleChip("$len digits", options.pinLength == len, Modifier.weight(1f)) {
                onUpdateOptions { it.copy(pinLength = len) }
            }
        }
    }
    GenSwitchRow(
        title = "Avoid weak PIN patterns",
        subtitle = "Blocks repeats (0000), triples, and runs (1234)",
        checked = options.avoidWeakPinPatterns,
        onCheckedChange = { c -> onUpdateOptions { it.copy(avoidWeakPinPatterns = c) } }
    )
}

@Composable
private fun GenToggleChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        shape = RoundedCornerShape(10.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        ),
        modifier = modifier
    )
}

@Composable
private fun GenSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}
