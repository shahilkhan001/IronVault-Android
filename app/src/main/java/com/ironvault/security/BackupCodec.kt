package com.ironvault.security

import com.ironvault.data.model.CredentialCategory
import com.ironvault.data.model.CredentialPayload
import com.ironvault.data.model.CustomCategory
import com.ironvault.data.model.DecryptedCredential
import org.json.JSONArray
import org.json.JSONObject

data class DecryptedBackup(
    val exportedAt: Long,
    val credentials: List<DecryptedCredential>,
    val customCategories: List<CustomCategory> = emptyList()
)

object BackupCodec {
    private const val MAGIC = "IRONVAULT_BACKUP"
    private const val FORMAT_VERSION = 1

    fun createEncryptedBackup(
        credentials: List<DecryptedCredential>,
        backupPassword: CharArray,
        customCategories: List<CustomCategory> = emptyList()
    ): String {
        val inner = JSONObject()
        inner.put("exportedAt", System.currentTimeMillis())

        val catArray = JSONArray()
        for (cat in customCategories) {
            val catObj = JSONObject()
            catObj.put("id", cat.id)
            catObj.put("name", cat.name)
            catObj.put("iconKey", cat.iconKey)
            catObj.put("accentKey", cat.accentKey)
            catObj.put("createdAt", cat.createdAt)
            catObj.put("sortOrder", cat.sortOrder)
            catArray.put(catObj)
        }
        inner.put("customCategories", catArray)

        val items = JSONArray()
        for (cred in credentials) {
            val item = JSONObject()
            item.put("id", cred.id)
            item.put("category", cred.category.name)
            item.put("categoryKey", cred.categoryStorageKey)
            item.put("isFavorite", cred.isFavorite)
            item.put("createdAt", cred.createdAt)
            item.put("updatedAt", cred.updatedAt)
            item.put("sortOrder", cred.sortOrder)
            item.put("payload", JSONObject(cred.payload.toJson()))
            items.put(item)
        }
        inner.put("credentials", items)

        val salt = VaultCrypto.generateSalt()
        val derivedKey = VaultCrypto.deriveKey(backupPassword, salt, VaultCrypto.DEFAULT_ITERATIONS)
        val blob = try {
            VaultCrypto.encryptString(inner.toString(), derivedKey)
        } finally {
            VaultCrypto.zeroize(derivedKey)
        }

        val envelope = JSONObject()
        envelope.put("magic", MAGIC)
        envelope.put("version", FORMAT_VERSION)
        envelope.put("salt", VaultCrypto.encodeBase64(salt))
        envelope.put("iterations", VaultCrypto.DEFAULT_ITERATIONS)
        envelope.put("iv", blob.ivBase64)
        envelope.put("ciphertext", blob.ciphertextBase64)
        return envelope.toString()
    }

    fun decryptBackup(
        rawFileContent: String,
        backupPassword: CharArray
    ): DecryptedBackup {
        val envelope = JSONObject(rawFileContent)
        if (envelope.optString("magic") != MAGIC) {
            throw IllegalArgumentException("This file is not a valid IronVault backup.")
        }
        val version = envelope.optInt("version", -1)
        if (version != FORMAT_VERSION) {
            throw IllegalArgumentException("Unsupported backup version ($version).")
        }
        val salt = VaultCrypto.decodeBase64(envelope.getString("salt"))
        val iterations = envelope.getInt("iterations")
        if (iterations < 10_000 || iterations > 2_000_000) {
            throw IllegalArgumentException("Invalid backup key parameters.")
        }
        val blob = EncryptedBlob(
            ivBase64 = envelope.getString("iv"),
            ciphertextBase64 = envelope.getString("ciphertext")
        )

        val derivedKey = VaultCrypto.deriveKey(backupPassword, salt, iterations)
        val decryptedJson = try {
            VaultCrypto.decryptString(blob, derivedKey)
        } finally {
            VaultCrypto.zeroize(derivedKey)
        }

        val inner = JSONObject(decryptedJson)
        val exportedAt = inner.optLong("exportedAt", System.currentTimeMillis())

        val customCatsArr = inner.optJSONArray("customCategories") ?: JSONArray()
        val customCategories = buildList {
            for (i in 0 until customCatsArr.length()) {
                val obj = customCatsArr.getJSONObject(i)
                val name = obj.optString("name").trim()
                val id = obj.optString("id").trim()
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    add(
                        CustomCategory(
                            id = id,
                            name = name,
                            iconKey = obj.optString("iconKey", "folder"),
                            accentKey = obj.optString("accentKey", "cyan"),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            sortOrder = obj.optInt("sortOrder", i)
                        )
                    )
                }
            }
        }

        val arr = inner.getJSONArray("credentials")
        val list = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val categoryKey = obj.optString("categoryKey")
                val rawCategory = obj.optString("category")
                val isCustom = CredentialCategory.isCustomKey(categoryKey)
                val resolvedCategory = if (isCustom) {
                    CredentialCategory.SECURE_NOTES
                } else {
                    CredentialCategory.fromName(rawCategory)
                }
                val customCategoryId = if (isCustom) {
                    categoryKey.removePrefix(CredentialCategory.CUSTOM_PREFIX).ifBlank { null }
                } else {
                    null
                }
                add(
                    DecryptedCredential(
                        id = obj.getString("id"),
                        category = resolvedCategory,
                        isFavorite = obj.optBoolean("isFavorite", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                        payload = CredentialPayload.fromJson(obj.getJSONObject("payload").toString()),
                        customCategoryId = customCategoryId,
                        sortOrder = obj.optInt("sortOrder", i)
                    )
                )
            }
        }
        return DecryptedBackup(
            exportedAt = exportedAt,
            credentials = list,
            customCategories = customCategories
        )
    }
}
