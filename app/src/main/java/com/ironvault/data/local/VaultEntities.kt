package com.ironvault.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_config")
data class VaultConfigEntity(
    @PrimaryKey val id: Int = 1,
    val saltBase64: String,
    val iterations: Int,
    val passwordWrappedKeyBase64: String,
    val passwordWrapIvBase64: String,
    val biometricEnabled: Boolean = false,
    val biometricWrappedKeyBase64: String? = null,
    val biometricWrapIvBase64: String? = null,
    val failedAttempts: Int = 0,
    val lockedUntilMillis: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Only non-sensitive structural columns are stored in plaintext for indexing.
 * Titles, usernames, emails, bank names, passwords, PINs, card numbers, accent colors,
 * quick tags, and notes live exclusively inside [encryptedPayloadBase64] sealed with AES-256-GCM.
 */
@Entity(tableName = "credentials")
data class EncryptedCredentialEntity(
    @PrimaryKey val id: String,
    val category: String,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val ivBase64: String,
    val encryptedPayloadBase64: String,
    val sortOrder: Int = 0
)

/**
 * Custom categories also encrypt their display name with the Vault Key
 * so even category labels (e.g., "Crypto", "Tax") remain confidential on disk.
 */
@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    @PrimaryKey val id: String,
    val iconKey: String,
    val accentKey: String,
    val createdAt: Long,
    val ivBase64: String,
    val encryptedNameBase64: String,
    val sortOrder: Int = 0
)
