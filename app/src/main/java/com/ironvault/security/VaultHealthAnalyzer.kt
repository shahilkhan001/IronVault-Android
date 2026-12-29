package com.ironvault.security

import com.ironvault.data.model.DecryptedCredential

enum class HealthIssueType(val label: String) {
    WEAK_PASSWORD("Weak password"),
    WEAK_PIN("Weak or short PIN"),
    REUSED_PASSWORD("Reused password")
}

data class HealthFinding(
    val credentialId: String,
    val title: String,
    val fieldLabel: String,
    val issueType: HealthIssueType,
    val detail: String,
    val isIgnored: Boolean = false
)

data class VaultHealthReport(
    val score: Int,
    val totalChecked: Int,
    val strongCount: Int,
    val weakCount: Int,
    val reusedCount: Int,
    val ignoredCount: Int,
    val activeFindings: List<HealthFinding>,
    val ignoredFindings: List<HealthFinding>,
    val flaggedCredentialIds: Set<String>
)

/**
 * Purely informational, 100% offline password hygiene analyzer running solely in memory.
 * Never persists plaintext passwords or fingerprints to disk.
 */
object VaultHealthAnalyzer {

    private val passwordTemplateKeys = setOf(
        "login_password",
        "txn_password",
        "password",
        "admin_pass"
    )

    private val pinTemplateKeys = setOf(
        "login_pin",
        "mpin",
        "atm_pin",
        "pin"
    )

    private val commonWeakPins = setOf(
        "0000", "1111", "2222", "3333", "4444", "5555", "6666", "7777", "8888", "9999",
        "1234", "4321", "1212", "2580", "123456", "654321", "000000", "111111"
    )

    fun analyze(
        credentials: List<DecryptedCredential>,
        ignoredCredentialIds: Set<String> = emptySet()
    ): VaultHealthReport {
        if (credentials.isEmpty()) {
            return VaultHealthReport(
                score = 100,
                totalChecked = 0,
                strongCount = 0,
                weakCount = 0,
                reusedCount = 0,
                ignoredCount = 0,
                activeFindings = emptyList(),
                ignoredFindings = emptyList(),
                flaggedCredentialIds = emptySet()
            )
        }

        val allFindings = mutableListOf<HealthFinding>()
        val passwordOccurrences = mutableMapOf<String, MutableList<Pair<DecryptedCredential, String>>>()
        var totalSecretFields = 0
        var strongFields = 0

        for (cred in credentials) {
            val title = cred.payload.title.ifBlank { cred.category.displayName }
            for (field in cred.payload.fields) {
                val value = field.value.trim()
                if (value.isEmpty() || !field.isSecret) continue

                val key = field.templateKey
                val labelLower = field.label.lowercase()
                val isPin = key in pinTemplateKeys ||
                    labelLower.contains("mpin") ||
                    (labelLower.contains("pin") && !labelLower.contains("shipping"))
                val isPassword = key in passwordTemplateKeys ||
                    (!isPin && (labelLower.contains("password") || labelLower.contains("passphrase")))

                if (isPin) {
                    totalSecretFields++
                    val digits = value.filter { it.isDigit() }
                    val isWeakPin = digits.length < 4 ||
                        digits in commonWeakPins ||
                        (digits.isNotEmpty() && digits.toSet().size == 1) ||
                        isSequentialDigits(digits)
                    if (isWeakPin) {
                        allFindings.add(
                            HealthFinding(
                                credentialId = cred.id,
                                title = title,
                                fieldLabel = field.label,
                                issueType = HealthIssueType.WEAK_PIN,
                                detail = "Easy-to-guess or repeated digit pattern",
                                isIgnored = cred.id in ignoredCredentialIds
                            )
                        )
                    } else {
                        strongFields++
                    }
                } else if (isPassword) {
                    totalSecretFields++
                    passwordOccurrences.getOrPut(value) { mutableListOf() }.add(cred to field.label)
                    val strength = VaultCrypto.analyzePasswordStrength(value)
                    if (strength.score <= 2) {
                        allFindings.add(
                            HealthFinding(
                                credentialId = cred.id,
                                title = title,
                                fieldLabel = field.label,
                                issueType = HealthIssueType.WEAK_PASSWORD,
                                detail = "${strength.label} (${value.length} chars) — ${strength.feedback}",
                                isIgnored = cred.id in ignoredCredentialIds
                            )
                        )
                    } else {
                        strongFields++
                    }
                }
            }
        }

        // Reuse check across distinct credentials
        for ((_, uses) in passwordOccurrences) {
            val distinctCredIds = uses.map { it.first.id }.toSet()
            if (distinctCredIds.size > 1) {
                for ((cred, fieldLabel) in uses) {
                    val title = cred.payload.title.ifBlank { cred.category.displayName }
                    allFindings.add(
                        HealthFinding(
                            credentialId = cred.id,
                            title = title,
                            fieldLabel = fieldLabel,
                            issueType = HealthIssueType.REUSED_PASSWORD,
                            detail = "Shared across ${distinctCredIds.size} different entries",
                            isIgnored = cred.id in ignoredCredentialIds
                        )
                    )
                }
            }
        }

        val active = allFindings.filterNot { it.isIgnored }
        val ignored = allFindings.filter { it.isIgnored }
        val activeWeak = active.count {
            it.issueType == HealthIssueType.WEAK_PASSWORD || it.issueType == HealthIssueType.WEAK_PIN
        }
        val activeReused = active.count { it.issueType == HealthIssueType.REUSED_PASSWORD }
        val flaggedIds = active.map { it.credentialId }.toSet()

        val score = if (totalSecretFields == 0) {
            100
        } else {
            val penalty = activeWeak * 14 + activeReused * 10
            (100 - penalty).coerceIn(10, 100)
        }

        return VaultHealthReport(
            score = score,
            totalChecked = totalSecretFields,
            strongCount = strongFields,
            weakCount = activeWeak,
            reusedCount = activeReused,
            ignoredCount = ignored.size,
            activeFindings = active,
            ignoredFindings = ignored,
            flaggedCredentialIds = flaggedIds
        )
    }

    private fun isSequentialDigits(digits: String): Boolean {
        if (digits.length < 4) return false
        var asc = true
        var desc = true
        for (i in 1 until digits.length) {
            val diff = digits[i] - digits[i - 1]
            if (diff != 1) asc = false
            if (diff != -1) desc = false
        }
        return asc || desc
    }
}
