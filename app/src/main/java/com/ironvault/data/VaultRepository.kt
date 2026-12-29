package com.ironvault.data

import com.ironvault.data.local.CustomCategoryEntity
import com.ironvault.data.local.EncryptedCredentialEntity
import com.ironvault.data.local.VaultConfigEntity
import com.ironvault.data.local.VaultDao
import com.ironvault.data.model.CredentialCategory
import com.ironvault.data.model.CredentialPayload
import com.ironvault.data.model.CustomCategory
import com.ironvault.data.model.DecryptedCredential
import com.ironvault.security.BiometricKeyManager
import com.ironvault.security.EncryptedBlob
import com.ironvault.security.VaultCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class VaultRepository(private val dao: VaultDao) {

    fun observeConfig(): Flow<VaultConfigEntity?> = dao.observeConfig()

    suspend fun getConfig(): VaultConfigEntity? = withContext(Dispatchers.IO) { dao.getConfig() }

    fun observeEncryptedCredentials(): Flow<List<EncryptedCredentialEntity>> =
        dao.observeAllCredentials()

    fun observeCustomCategories(): Flow<List<CustomCategoryEntity>> =
        dao.observeCustomCategories()

    /**
     * Initializes a brand-new vault with a random 256-bit Vault Key wrapped under a
     * PBKDF2-derived key from the user's master password. Returns the in-memory Vault Key.
     */
    suspend fun createVault(masterPassword: CharArray): ByteArray = withContext(Dispatchers.IO) {
        val salt = VaultCrypto.generateSalt()
        val vaultKey = VaultCrypto.generateVaultKey()
        val wrappingKey = VaultCrypto.deriveKey(masterPassword, salt, VaultCrypto.DEFAULT_ITERATIONS)
        val wrapped = try {
            VaultCrypto.encrypt(vaultKey, wrappingKey)
        } finally {
            VaultCrypto.zeroize(wrappingKey)
        }
        dao.deleteAllCredentials()
        dao.deleteAllCustomCategories()
        dao.saveConfig(
            VaultConfigEntity(
                id = 1,
                saltBase64 = VaultCrypto.encodeBase64(salt),
                iterations = VaultCrypto.DEFAULT_ITERATIONS,
                passwordWrappedKeyBase64 = wrapped.ciphertextBase64,
                passwordWrapIvBase64 = wrapped.ivBase64,
                biometricEnabled = false,
                failedAttempts = 0,
                lockedUntilMillis = 0L
            )
        )
        vaultKey
    }

    /**
     * Verifies the master password by attempting AES-GCM decryption of the wrapped Vault Key.
     * Returns the Vault Key on success, or null if invalid.
     */
    suspend fun unlockWithPassword(masterPassword: CharArray): ByteArray? =
        withContext(Dispatchers.IO) {
            val config = dao.getConfig() ?: return@withContext null
            val salt = VaultCrypto.decodeBase64(config.saltBase64)
            val wrappingKey = VaultCrypto.deriveKey(masterPassword, salt, config.iterations)
            return@withContext try {
                val blob = EncryptedBlob(
                    ivBase64 = config.passwordWrapIvBase64,
                    ciphertextBase64 = config.passwordWrappedKeyBase64
                )
                val vaultKey = VaultCrypto.decrypt(blob, wrappingKey)
                if (config.failedAttempts > 0 || config.lockedUntilMillis > 0L) {
                    dao.updateLockout(0, 0L)
                }
                vaultKey
            } catch (_: Exception) {
                val nextAttempts = config.failedAttempts + 1
                val lockedUntil = VaultCrypto.computeLockoutMillis(
                    nextAttempts,
                    System.currentTimeMillis()
                )
                dao.updateLockout(nextAttempts, lockedUntil)
                null
            } finally {
                VaultCrypto.zeroize(wrappingKey)
            }
        }

    suspend fun clearLockoutOnBiometricSuccess() = withContext(Dispatchers.IO) {
        dao.updateLockout(0, 0L)
    }

    suspend fun saveBiometricEnrollment(wrappedBlob: EncryptedBlob) = withContext(Dispatchers.IO) {
        val config = dao.getConfig() ?: return@withContext
        dao.saveConfig(
            config.copy(
                biometricEnabled = true,
                biometricWrappedKeyBase64 = wrappedBlob.ciphertextBase64,
                biometricWrapIvBase64 = wrappedBlob.ivBase64,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun disableBiometric() = withContext(Dispatchers.IO) {
        BiometricKeyManager.deleteBiometricKey()
        val config = dao.getConfig() ?: return@withContext
        dao.saveConfig(
            config.copy(
                biometricEnabled = false,
                biometricWrappedKeyBase64 = null,
                biometricWrapIvBase64 = null,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun changeMasterPassword(
        currentPassword: CharArray,
        newPassword: CharArray,
        activeVaultKey: ByteArray
    ): Boolean = withContext(Dispatchers.IO) {
        val config = dao.getConfig() ?: return@withContext false
        // Verify current password first
        val currentSalt = VaultCrypto.decodeBase64(config.saltBase64)
        val currentWrapKey = VaultCrypto.deriveKey(currentPassword, currentSalt, config.iterations)
        val verified = try {
            val testKey = VaultCrypto.decrypt(
                EncryptedBlob(config.passwordWrapIvBase64, config.passwordWrappedKeyBase64),
                currentWrapKey
            )
            VaultCrypto.zeroize(testKey)
            true
        } catch (_: Exception) {
            false
        } finally {
            VaultCrypto.zeroize(currentWrapKey)
        }
        if (!verified) return@withContext false

        // Re-wrap the existing Vault Key with a fresh salt and new derived key
        val newSalt = VaultCrypto.generateSalt()
        val newWrapKey = VaultCrypto.deriveKey(newPassword, newSalt, VaultCrypto.DEFAULT_ITERATIONS)
        val newWrapped = try {
            VaultCrypto.encrypt(activeVaultKey, newWrapKey)
        } finally {
            VaultCrypto.zeroize(newWrapKey)
        }
        dao.saveConfig(
            config.copy(
                saltBase64 = VaultCrypto.encodeBase64(newSalt),
                iterations = VaultCrypto.DEFAULT_ITERATIONS,
                passwordWrappedKeyBase64 = newWrapped.ciphertextBase64,
                passwordWrapIvBase64 = newWrapped.ivBase64,
                updatedAt = System.currentTimeMillis()
            )
        )
        true
    }

    suspend fun decryptAllCustomCategories(
        entities: List<CustomCategoryEntity>,
        vaultKey: ByteArray
    ): List<CustomCategory> = withContext(Dispatchers.Default) {
        entities.mapNotNull { entity ->
            runCatching {
                val name = VaultCrypto.decryptString(
                    EncryptedBlob(entity.ivBase64, entity.encryptedNameBase64),
                    vaultKey
                )
                CustomCategory(
                    id = entity.id,
                    name = name,
                    iconKey = entity.iconKey,
                    accentKey = entity.accentKey,
                    createdAt = entity.createdAt,
                    sortOrder = entity.sortOrder
                )
            }.getOrNull()
        }
    }

    suspend fun saveCustomCategory(
        customCategory: CustomCategory,
        vaultKey: ByteArray,
        isNew: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val blob = VaultCrypto.encryptString(customCategory.name.trim(), vaultKey)
        val sortOrder = if (isNew) {
            (dao.getMaxCustomCategorySortOrder() ?: -1) + 1
        } else {
            customCategory.sortOrder
        }
        dao.upsertCustomCategory(
            CustomCategoryEntity(
                id = customCategory.id,
                iconKey = customCategory.iconKey,
                accentKey = customCategory.accentKey,
                createdAt = customCategory.createdAt,
                ivBase64 = blob.ivBase64,
                encryptedNameBase64 = blob.ciphertextBase64,
                sortOrder = sortOrder
            )
        )
    }

    suspend fun deleteCustomCategory(customCategory: CustomCategory) = withContext(Dispatchers.IO) {
        dao.reassignCategory(
            oldCategory = customCategory.storageKey,
            newCategory = CredentialCategory.SECURE_NOTES.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.deleteCustomCategoryById(customCategory.id)
    }

    suspend fun decryptAll(
        entities: List<EncryptedCredentialEntity>,
        vaultKey: ByteArray
    ): List<DecryptedCredential> = withContext(Dispatchers.Default) {
        entities.mapNotNull { entity ->
            runCatching {
                val json = VaultCrypto.decryptString(
                    EncryptedBlob(entity.ivBase64, entity.encryptedPayloadBase64),
                    vaultKey
                )
                val isCustom = CredentialCategory.isCustomKey(entity.category)
                val resolvedCategory = if (isCustom) {
                    CredentialCategory.SECURE_NOTES
                } else {
                    CredentialCategory.fromName(entity.category)
                }
                val customCategoryId = if (isCustom) {
                    entity.category.removePrefix(CredentialCategory.CUSTOM_PREFIX).ifBlank { null }
                } else {
                    null
                }
                DecryptedCredential(
                    id = entity.id,
                    category = resolvedCategory,
                    isFavorite = entity.isFavorite,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt,
                    payload = CredentialPayload.fromJson(json),
                    customCategoryId = customCategoryId,
                    sortOrder = entity.sortOrder
                )
            }.getOrNull()
        }
    }

    suspend fun saveCredential(
        credential: DecryptedCredential,
        vaultKey: ByteArray,
        isNew: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val blob = VaultCrypto.encryptString(credential.payload.toJson(), vaultKey)
        val sortOrder = if (isNew) {
            (dao.getMaxCredentialSortOrder() ?: -1) + 1
        } else {
            credential.sortOrder
        }
        dao.upsertCredential(
            EncryptedCredentialEntity(
                id = credential.id,
                category = credential.categoryStorageKey,
                isFavorite = credential.isFavorite,
                createdAt = credential.createdAt,
                updatedAt = System.currentTimeMillis(),
                ivBase64 = blob.ivBase64,
                encryptedPayloadBase64 = blob.ciphertextBase64,
                sortOrder = sortOrder
            )
        )
    }

    suspend fun importCredentials(
        credentials: List<DecryptedCredential>,
        vaultKey: ByteArray,
        replaceExisting: Boolean,
        customCategories: List<CustomCategory> = emptyList()
    ) = withContext(Dispatchers.IO) {
        val baseCatOrder = if (replaceExisting) 0 else (dao.getMaxCustomCategorySortOrder() ?: -1) + 1
        val encryptedCategories = customCategories.mapIndexed { idx, cat ->
            val blob = VaultCrypto.encryptString(cat.name.trim(), vaultKey)
            CustomCategoryEntity(
                id = cat.id,
                iconKey = cat.iconKey,
                accentKey = cat.accentKey,
                createdAt = cat.createdAt,
                ivBase64 = blob.ivBase64,
                encryptedNameBase64 = blob.ciphertextBase64,
                sortOrder = if (replaceExisting) cat.sortOrder else baseCatOrder + idx
            )
        }
        val baseCredOrder = if (replaceExisting) 0 else (dao.getMaxCredentialSortOrder() ?: -1) + 1
        val encrypted = credentials.mapIndexed { idx, cred ->
            val blob = VaultCrypto.encryptString(cred.payload.toJson(), vaultKey)
            EncryptedCredentialEntity(
                id = cred.id,
                category = cred.categoryStorageKey,
                isFavorite = cred.isFavorite,
                createdAt = cred.createdAt,
                updatedAt = cred.updatedAt,
                ivBase64 = blob.ivBase64,
                encryptedPayloadBase64 = blob.ciphertextBase64,
                sortOrder = if (replaceExisting) cred.sortOrder else baseCredOrder + idx
            )
        }
        if (replaceExisting) {
            dao.deleteAllCredentials()
            dao.deleteAllCustomCategories()
        }
        if (encryptedCategories.isNotEmpty()) {
            dao.upsertCustomCategories(encryptedCategories)
        }
        dao.upsertCredentials(encrypted)
    }

    suspend fun setFavorite(id: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        dao.updateFavorite(id, isFavorite, System.currentTimeMillis())
    }

    suspend fun setFavorites(ids: List<String>, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        dao.updateFavoritesByIds(ids, isFavorite, System.currentTimeMillis())
    }

    suspend fun moveCredentialsToCategory(ids: List<String>, categoryStorageKey: String) =
        withContext(Dispatchers.IO) {
            if (ids.isEmpty()) return@withContext
            dao.moveCredentialsToCategory(ids, categoryStorageKey, System.currentTimeMillis())
        }

    suspend fun deleteCredential(id: String) = withContext(Dispatchers.IO) {
        dao.deleteCredentialById(id)
    }

    suspend fun deleteCredentials(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        dao.deleteCredentialsByIds(ids)
    }

    suspend fun saveCredentialOrders(orderedIds: List<String>) = withContext(Dispatchers.IO) {
        orderedIds.forEachIndexed { index, id ->
            dao.updateCredentialSortOrder(id, index)
        }
    }

    suspend fun saveCustomCategoryOrders(orderedIds: List<String>) = withContext(Dispatchers.IO) {
        orderedIds.forEachIndexed { index, id ->
            dao.updateCustomCategorySortOrder(id, index)
        }
    }

    suspend fun wipeVault() = withContext(Dispatchers.IO) {
        BiometricKeyManager.deleteBiometricKey()
        dao.deleteAllCredentials()
        dao.deleteAllCustomCategories()
        dao.deleteConfig()
    }
}
