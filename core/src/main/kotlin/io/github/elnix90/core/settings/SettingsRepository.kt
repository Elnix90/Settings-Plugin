package io.github.elnix90.core.settings

import io.github.elnix90.core.util.BACKUP_TAG
import io.github.elnix90.logging.logE
import java.util.concurrent.ConcurrentHashMap

public class SettingsRepository(
	public val dao: SettingDao
) {
	private val rawValues: ConcurrentHashMap<String, String> = ConcurrentHashMap()

	public suspend fun load() {
		val loaded = dao.loadAll()
		rawValues.clear()
		loaded.forEach { rawValues[it.fullKey] = it.value }
	}

	public fun raw(fullKey: String): String? = rawValues[fullKey]

	public fun rawSnapshot(): Map<String, String> = HashMap(rawValues)

	public suspend fun write(fullKey: String, value: String?): Boolean {
		if (value == null) rawValues.remove(fullKey) else rawValues[fullKey] = value
		return try {
			if (value == null) dao.delete(fullKey) else dao.upsert(SettingEntity(fullKey, value))
			true
		} catch (e: Exception) {
			logE(BACKUP_TAG, e) { "FAILED persisting setting for key: $fullKey" }
			false
		}
	}

	public suspend fun writeAll(values: Map<String, String?>): Boolean {
		if (values.isEmpty()) return true
		val rows = ArrayList<SettingEntity>(values.size)
		val deletes = ArrayList<String>()
		values.forEach { (key, value) ->
			if (value == null) {
				rawValues.remove(key)
				deletes += key
			} else {
				rawValues[key] = value
				rows += SettingEntity(key, value)
			}
		}
		return try {
			dao.replaceAll(rows, deletes)
			true
		} catch (e: Exception) {
			logE(BACKUP_TAG, e) { "FAILED persisting ${values.size} settings" }
			false
		}
	}

	public suspend fun writeMissing(values: Map<String, String>): Int? {
		val rows = values
			.filterKeys { !rawValues.containsKey(it) }
			.map { (key, value) -> SettingEntity(key, value) }
		if (rows.isEmpty()) return 0
		return try {
			val inserted = dao.insertMissingRows(rows).count { it != -1L }
			load()
			inserted
		} catch (e: Exception) {
			logE(BACKUP_TAG, e) { "FAILED inserting missing settings" }
			null
		}
	}

	public suspend fun clear(): Boolean =
		try {
			dao.clear()
			rawValues.clear()
			true
		} catch (e: Exception) {
			logE(BACKUP_TAG, e) { "FAILED clearing all settings" }
			false
		}

	public suspend fun count(): Int = dao.count()
}
