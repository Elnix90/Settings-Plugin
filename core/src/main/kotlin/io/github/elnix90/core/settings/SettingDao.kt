package io.github.elnix90.core.settings

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
public interface SettingDao {
	@Query("SELECT setting_key, setting_value FROM settings")
	public suspend fun loadAll(): List<SettingEntity>

	@Insert(onConflict = OnConflictStrategy.REPLACE)
	public suspend fun upsert(row: SettingEntity)

	@Insert(onConflict = OnConflictStrategy.REPLACE)
	public suspend fun upsertAll(rows: List<SettingEntity>)

	@Insert(onConflict = OnConflictStrategy.IGNORE)
	public suspend fun insertMissing(rows: List<SettingEntity>): List<Long>

	@Query("DELETE FROM settings WHERE setting_key = :key")
	public suspend fun delete(key: String)

	@Query("DELETE FROM settings WHERE setting_key IN (:keys)")
	public suspend fun deleteAll(keys: List<String>)

	@Query("DELETE FROM settings")
	public suspend fun clear()

	@Query("SELECT COUNT(*) FROM settings")
	public suspend fun count(): Int

	@Transaction
	public suspend fun replaceAll(rows: List<SettingEntity>, keysToDelete: List<String>) {
		if (keysToDelete.isNotEmpty()) deleteAll(keysToDelete)
		if (rows.isNotEmpty()) upsertAll(rows)
	}

	@Transaction
	public suspend fun insertMissingRows(rows: List<SettingEntity>): List<Long> =
		if (rows.isEmpty()) emptyList() else insertMissing(rows)
}
