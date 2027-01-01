package io.github.elnix90.core.settings

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
public data class SettingEntity(
	@PrimaryKey
	@ColumnInfo(name = "setting_key")
	public val fullKey: String,
	@ColumnInfo(name = "setting_value")
	public val value: String
)
