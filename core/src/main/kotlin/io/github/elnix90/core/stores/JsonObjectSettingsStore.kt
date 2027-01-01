package io.github.elnix90.core.stores

import io.github.elnix90.core.settings.Setting
import io.github.elnix90.core.settings.StringSettingType
import io.github.elnix90.core.util.BACKUP_TAG
import io.github.elnix90.logging.logE
import org.json.JSONException
import org.json.JSONObject

/**
 * Settings store backed by a single JSON object value stored as a string row.
 */
public abstract class JsonObjectSettingsStore(
	override val backupable: Boolean = true
) : SettingsStore<JSONObject?, JSONObject>(backupable) {
	public val jsonSetting: Setting<String> = Setting(
		key = name,
		default = "",
		type = StringSettingType,
		title = null,
		description = null,
		icon = null,
		onChanged = null,
		backupable = true,
		settingsStore = this
	)

	@Suppress("ktlint:standard:property-naming")
	final override val ALL: Set<Setting<*>> = setOf(jsonSetting)

	final override fun getAll(forceAllKeys: Boolean): JSONObject? {
		if (jsonSetting.getOrNull() == null) return null

		val raw = jsonSetting.getEncoded()?.toString()?.trim() ?: return null

		return try {
			if (raw.isEmpty()) null else JSONObject(raw)
		} catch (e: JSONException) {
			logE(BACKUP_TAG, e) { "Error while creating json object of backup" }
			null
		}
	}

	final override suspend fun setAll(value: JSONObject?) {
		jsonSetting.set(value?.toString())
	}

	final override fun exportForBackup(forceAllKeys: Boolean): JSONObject? =
		getAll(forceAllKeys)

	final override suspend fun importFromBackup(json: JSONObject?) {
		setAll(json)
	}
}
