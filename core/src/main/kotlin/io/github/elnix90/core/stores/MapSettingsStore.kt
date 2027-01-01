package io.github.elnix90.core.stores

import io.github.elnix90.core.settings.Setting
import org.json.JSONObject

/**
 * Settings store backed by multiple independent Room rows.
 *
 * Each setting is stored under its own key and exposed collectively as a map.
 */
public abstract class MapSettingsStore(
	override val backupable: Boolean = true
) : SettingsStore<Map<String, Any?>, JSONObject>(backupable) {
	final override fun getAll(forceAllKeys: Boolean): Map<String, Any> =
		buildMap {
			ALL.forEach { setting ->
				if (forceAllKeys) {
					if (setting.get() != null) {
						setting.getEncoded()?.let { put(setting.key, it) }
					}
				} else if (setting.backupable) {
					val value = setting.get()
					if (value != null && value != setting.default) {
						setting.getEncoded()?.let { put(setting.key, it) }
					}
				}
			}
		}

	final override suspend fun setAll(value: Map<String, Any?>) {
		val collector = StagedCollector()
		ALL.forEach { setting ->
			collector.add(setting, setting.stageDecoded(value[setting.key]))
		}
		commitStagedWrites(collector.changed, collector.writes)
	}

	final override fun exportForBackup(forceAllKeys: Boolean): JSONObject? {
		val map = getAll(forceAllKeys)
		return if (map.isNotEmpty()) JSONObject(map) else null
	}

	final override suspend fun importFromBackup(json: JSONObject?) {
		json ?: return
		val collector = StagedCollector()
		json.keys().forEach { key ->
			val setting = ALL.find { it.key == key } ?: return@forEach
			collector.add(setting, setting.stageDecoded(json.opt(key)))
		}
		commitStagedWrites(collector.changed, collector.writes)
	}
}
