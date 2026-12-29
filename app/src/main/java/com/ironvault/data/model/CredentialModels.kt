package com.ironvault.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class FieldInputType {
    TEXT,
    SECRET,
    NUMBER,
    CARD_NUMBER,
    EXPIRY,
    MULTILINE,
    EMAIL,
    PHONE
}

data class FieldTemplate(
    val key: String,
    val label: String,
    val inputType: FieldInputType = FieldInputType.TEXT,
    val isSecret: Boolean = false,
    val canGenerate: Boolean = false,
    val generatePin: Boolean = false,
    val placeholder: String = ""
)

enum class CredentialCategory(
    val displayName: String,
    val shortName: String,
    val templates: List<FieldTemplate>
) {
    INTERNET_BANKING(
        displayName = "Internet Banking",
        shortName = "Net Banking",
        templates = listOf(
            FieldTemplate("customer_id", "Customer ID / User ID", FieldInputType.TEXT, isSecret = false, placeholder = "e.g. 48291034"),
            FieldTemplate("login_password", "Login Password", FieldInputType.SECRET, isSecret = true, canGenerate = true, placeholder = "Enter login password"),
            FieldTemplate("txn_password", "Transaction / Profile Password", FieldInputType.SECRET, isSecret = true, canGenerate = true, placeholder = "Enter profile password"),
            FieldTemplate("account_number", "Account Number", FieldInputType.NUMBER, isSecret = true, placeholder = "Account number"),
            FieldTemplate("branch_code", "IFSC / Routing / Branch", FieldInputType.TEXT, isSecret = false, placeholder = "e.g. HDFC0001234"),
            FieldTemplate("reg_mobile", "Registered Mobile", FieldInputType.PHONE, isSecret = false, placeholder = "Phone linked to account"),
            FieldTemplate("portal_url", "Banking Website", FieldInputType.TEXT, isSecret = false, placeholder = "https://...")
        )
    ),
    MOBILE_BANKING(
        displayName = "Mobile Banking",
        shortName = "Mobile Bank",
        templates = listOf(
            FieldTemplate("user_id", "Registered Mobile / User ID", FieldInputType.TEXT, isSecret = false, placeholder = "Mobile or user ID"),
            FieldTemplate("login_pin", "App Login PIN / Password", FieldInputType.SECRET, isSecret = true, canGenerate = true, generatePin = true, placeholder = "4–6 digit PIN or password"),
            FieldTemplate("mpin", "MPIN / UPI / Transaction PIN", FieldInputType.SECRET, isSecret = true, canGenerate = true, generatePin = true, placeholder = "Transaction PIN"),
            FieldTemplate("recovery_hint", "Security Q&A / Recovery Hint", FieldInputType.SECRET, isSecret = true, placeholder = "Optional hint"),
            FieldTemplate("device_binding", "Linked SIM / Device Note", FieldInputType.TEXT, isSecret = false, placeholder = "e.g. SIM 1")
        )
    ),
    ATM_CARDS(
        displayName = "ATM & Cards",
        shortName = "ATM & Cards",
        templates = listOf(
            FieldTemplate("card_type", "Card Type (Debit / Credit)", FieldInputType.TEXT, isSecret = false, placeholder = "Debit / Credit / Forex"),
            FieldTemplate("card_holder", "Cardholder Name", FieldInputType.TEXT, isSecret = false, placeholder = "Name on card"),
            FieldTemplate("card_number", "Card Number", FieldInputType.CARD_NUMBER, isSecret = true, placeholder = "0000 0000 0000 0000"),
            FieldTemplate("expiry", "Expiry (MM/YY)", FieldInputType.EXPIRY, isSecret = false, placeholder = "MM/YY"),
            FieldTemplate("cvv", "CVV / Security Code", FieldInputType.SECRET, isSecret = true, placeholder = "3–4 digits"),
            FieldTemplate("atm_pin", "ATM / Card PIN", FieldInputType.SECRET, isSecret = true, canGenerate = true, generatePin = true, placeholder = "4 or 6 digit PIN"),
            FieldTemplate("daily_limit", "Daily Limit / Helpline", FieldInputType.TEXT, isSecret = false, placeholder = "e.g. 50,000 / 1800...")
        )
    ),
    EMAILS(
        displayName = "Emails",
        shortName = "Emails",
        templates = listOf(
            FieldTemplate("email", "Email Address", FieldInputType.EMAIL, isSecret = false, placeholder = "name@example.com"),
            FieldTemplate("password", "Password", FieldInputType.SECRET, isSecret = true, canGenerate = true, placeholder = "Strong password"),
            FieldTemplate("recovery_contact", "Recovery Email / Phone", FieldInputType.TEXT, isSecret = false, placeholder = "Backup email or mobile"),
            FieldTemplate("backup_codes", "2FA Backup Codes", FieldInputType.MULTILINE, isSecret = true, placeholder = "One code per line")
        )
    ),
    APPS_SOCIAL(
        displayName = "Apps & Social",
        shortName = "Apps",
        templates = listOf(
            FieldTemplate("username", "Username / Email / Phone", FieldInputType.TEXT, isSecret = false, placeholder = "Login handle"),
            FieldTemplate("password", "Password", FieldInputType.SECRET, isSecret = true, canGenerate = true, placeholder = "Unique strong password"),
            FieldTemplate("website", "Website / App Link", FieldInputType.TEXT, isSecret = false, placeholder = "https://..."),
            FieldTemplate("two_fa", "2FA / Recovery Codes", FieldInputType.MULTILINE, isSecret = true, placeholder = "Backup codes")
        )
    ),
    WIFI_DEVICES(
        displayName = "Wi-Fi & Devices",
        shortName = "Wi-Fi",
        templates = listOf(
            FieldTemplate("network_name", "Network / Device Name (SSID)", FieldInputType.TEXT, isSecret = false, placeholder = "e.g. Home_5G"),
            FieldTemplate("password", "Password / Unlock PIN", FieldInputType.SECRET, isSecret = true, canGenerate = true, placeholder = "Wi-Fi or device secret"),
            FieldTemplate("admin_ip", "Admin URL / Router IP", FieldInputType.TEXT, isSecret = false, placeholder = "192.168.1.1"),
            FieldTemplate("admin_pass", "Router Admin Password", FieldInputType.SECRET, isSecret = true, canGenerate = true, placeholder = "Admin panel password")
        )
    ),
    SECURE_NOTES(
        displayName = "Secure Notes",
        shortName = "Notes",
        templates = listOf(
            FieldTemplate("reference", "Reference / Label", FieldInputType.TEXT, isSecret = false, placeholder = "Optional reference")
        )
    );

    companion object {
        const val CUSTOM_PREFIX = "CUSTOM:"

        fun fromName(name: String): CredentialCategory =
            entries.firstOrNull { it.name == name } ?: SECURE_NOTES

        fun isCustomKey(rawKey: String): Boolean = rawKey.startsWith(CUSTOM_PREFIX)

        fun defaultCustomTemplates(): List<FieldTemplate> = listOf(
            FieldTemplate("username", "Username / ID / Reference", FieldInputType.TEXT, isSecret = false, placeholder = "Login ID or reference"),
            FieldTemplate("password", "Password / Secret", FieldInputType.SECRET, isSecret = true, canGenerate = true, placeholder = "Enter password or secret"),
            FieldTemplate("pin", "PIN / Security Code", FieldInputType.SECRET, isSecret = true, canGenerate = true, generatePin = true, placeholder = "Optional PIN or code"),
            FieldTemplate("website", "Website / Portal", FieldInputType.TEXT, isSecret = false, placeholder = "https://...")
        )
    }
}

data class CustomCategory(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val iconKey: String = "folder",
    val accentKey: String = "cyan",
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
) {
    /** Stable storage key written into EncryptedCredentialEntity.category. */
    val storageKey: String get() = "${CredentialCategory.CUSTOM_PREFIX}$id"
}

data class CredentialField(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val value: String,
    val isSecret: Boolean = false,
    val isCustom: Boolean = false,
    val templateKey: String = ""
)

data class CredentialPayload(
    val title: String,
    val subtitle: String = "",
    val fields: List<CredentialField> = emptyList(),
    val notes: String = "",
    val accentKey: String = "",
    val tags: List<String> = emptyList()
) {
    fun toJson(): String {
        val obj = JSONObject()
        obj.put("title", title)
        obj.put("subtitle", subtitle)
        obj.put("notes", notes)
        if (accentKey.isNotBlank()) obj.put("accentKey", accentKey)
        if (tags.isNotEmpty()) {
            val tagArr = JSONArray()
            tags.forEach { tag ->
                val clean = tag.trim()
                if (clean.isNotEmpty()) tagArr.put(clean)
            }
            obj.put("tags", tagArr)
        }
        val arr = JSONArray()
        for (f in fields) {
            val fo = JSONObject()
            fo.put("id", f.id)
            fo.put("label", f.label)
            fo.put("value", f.value)
            fo.put("isSecret", f.isSecret)
            fo.put("isCustom", f.isCustom)
            fo.put("templateKey", f.templateKey)
            arr.put(fo)
        }
        obj.put("fields", arr)
        return obj.toString()
    }

    companion object {
        val suggestedQuickTags = listOf("Personal", "Work", "Primary", "Family", "Bills", "Backup")

        fun fromJson(json: String): CredentialPayload {
            val obj = JSONObject(json)
            val arr = obj.optJSONArray("fields") ?: JSONArray()
            val fields = buildList {
                for (i in 0 until arr.length()) {
                    val fo = arr.getJSONObject(i)
                    add(
                        CredentialField(
                            id = fo.optString("id", UUID.randomUUID().toString()),
                            label = fo.optString("label"),
                            value = fo.optString("value"),
                            isSecret = fo.optBoolean("isSecret", false),
                            isCustom = fo.optBoolean("isCustom", false),
                            templateKey = fo.optString("templateKey", "")
                        )
                    )
                }
            }
            val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
            val tags = buildList {
                for (i in 0 until tagsArr.length()) {
                    val t = tagsArr.optString(i).trim()
                    if (t.isNotEmpty() && !contains(t)) add(t)
                }
            }
            return CredentialPayload(
                title = obj.optString("title"),
                subtitle = obj.optString("subtitle"),
                fields = fields,
                notes = obj.optString("notes"),
                accentKey = obj.optString("accentKey", ""),
                tags = tags
            )
        }
    }
}

data class DecryptedCredential(
    val id: String,
    val category: CredentialCategory,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val payload: CredentialPayload,
    val customCategoryId: String? = null,
    val sortOrder: Int = 0
) {
    /** Key persisted in EncryptedCredentialEntity.category (e.g. "INTERNET_BANKING" or "CUSTOM:<uuid>"). */
    val categoryStorageKey: String
        get() = if (!customCategoryId.isNullOrBlank()) {
            "${CredentialCategory.CUSTOM_PREFIX}$customCategoryId"
        } else {
            category.name
        }

    val isCustomCategory: Boolean
        get() = !customCategoryId.isNullOrBlank()

    fun categoryDisplayName(customCategoryNames: Map<String, String>): String {
        val customId = customCategoryId
        if (!customId.isNullOrBlank()) {
            return customCategoryNames[customId] ?: category.displayName
        }
        return category.displayName
    }

    fun categoryShortName(customCategoryNames: Map<String, String>): String {
        val customId = customCategoryId
        if (!customId.isNullOrBlank()) {
            return customCategoryNames[customId] ?: category.shortName
        }
        return category.shortName
    }

    /** Returns the first non-empty secret value for fast one-tap copy on list cards. */
    val primarySecret: CredentialField?
        get() = payload.fields.firstOrNull { it.isSecret && it.value.isNotBlank() }
            ?: payload.fields.firstOrNull { it.value.isNotBlank() }

    /**
     * Shows non-secret identifiers (email, username, customer ID, cardholder, SSID) in FULL
     * so users can distinguish multiple accounts at a glance, while keeping secrets masked.
     */
    val subtitlePreview: String
        get() {
            if (payload.subtitle.isNotBlank()) return payload.subtitle.trim()
            val firstPublic = payload.fields.firstOrNull { !it.isSecret && it.value.isNotBlank() }?.value
            if (!firstPublic.isNullOrBlank()) return firstPublic.trim()
            val firstCard = payload.fields.firstOrNull { it.templateKey == "card_number" && it.value.isNotBlank() }?.value
            if (!firstCard.isNullOrBlank()) {
                val digits = firstCard.filter { it.isDigit() }
                return if (digits.length >= 4) "•••• •••• •••• ${digits.takeLast(4)}" else "••••••••"
            }
            return if (payload.fields.any { it.value.isNotBlank() } || payload.notes.isNotBlank()) {
                "Encrypted entry"
            } else {
                category.displayName
            }
        }

    /** Alias retained for readability across existing callers. */
    val maskedSubtitle: String get() = subtitlePreview
}

fun formatCardNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(19)
    return digits.chunked(4).joinToString(" ")
}

fun formatExpiry(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(4)
    return if (digits.length > 2) "${digits.take(2)}/${digits.drop(2)}" else digits
}

