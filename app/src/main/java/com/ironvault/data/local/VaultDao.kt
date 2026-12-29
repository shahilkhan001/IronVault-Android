package com.ironvault.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<VaultConfigEntity?>

    @Query("SELECT * FROM vault_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): VaultConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConfig(config: VaultConfigEntity)

    @Query("UPDATE vault_config SET failedAttempts = :attempts, lockedUntilMillis = :lockedUntil WHERE id = 1")
    suspend fun updateLockout(attempts: Int, lockedUntil: Long)

    @Query("DELETE FROM vault_config")
    suspend fun deleteConfig()

    @Query("SELECT * FROM credentials ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAllCredentials(): Flow<List<EncryptedCredentialEntity>>

    @Query("SELECT * FROM credentials ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllCredentials(): List<EncryptedCredentialEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM credentials")
    suspend fun getMaxCredentialSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCredential(entity: EncryptedCredentialEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCredentials(entities: List<EncryptedCredentialEntity>)

    @Query("UPDATE credentials SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFavorite(id: String, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE credentials SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun updateFavoritesByIds(ids: List<String>, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE credentials SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateCredentialSortOrder(id: String, sortOrder: Int)

    @Query("UPDATE credentials SET category = :categoryKey, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun moveCredentialsToCategory(ids: List<String>, categoryKey: String, updatedAt: Long)

    @Query("DELETE FROM credentials WHERE id = :id")
    suspend fun deleteCredentialById(id: String)

    @Query("DELETE FROM credentials WHERE id IN (:ids)")
    suspend fun deleteCredentialsByIds(ids: List<String>)

    @Query("DELETE FROM credentials")
    suspend fun deleteAllCredentials()

    @Query("SELECT * FROM custom_categories ORDER BY sortOrder ASC, createdAt ASC")
    fun observeCustomCategories(): Flow<List<CustomCategoryEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM custom_categories")
    suspend fun getMaxCustomCategorySortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomCategory(entity: CustomCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomCategories(entities: List<CustomCategoryEntity>)

    @Query("UPDATE custom_categories SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateCustomCategorySortOrder(id: String, sortOrder: Int)

    @Query("DELETE FROM custom_categories WHERE id = :id")
    suspend fun deleteCustomCategoryById(id: String)

    @Query("DELETE FROM custom_categories")
    suspend fun deleteAllCustomCategories()

    @Query("UPDATE credentials SET category = :newCategory, updatedAt = :updatedAt WHERE category = :oldCategory")
    suspend fun reassignCategory(oldCategory: String, newCategory: String, updatedAt: Long)
}
