package io.github.elnix90.core.settings

import androidx.compose.runtime.Stable
import io.github.elnix90.core.stores.SettingsStore
import io.github.elnix90.core.util.BACKUP_TAG
import io.github.elnix90.core.util.SETTINGS_TAG
import io.github.elnix90.core.util.prefixes
import io.github.elnix90.logging.logE
import io.github.elnix90.logging.logW
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A strongly-typed setting persisted in Room through [SettingsRepository].
 *
 * The value is cached in a per-setting [MutableStateFlow], initialized lazily
 * from the repository snapshot loaded once at startup. Reads are synchronous,
 * writes update the cache immediately and persist only the affected row.
 */
@Stable
public data class Setting<T>(
	public val key: String,
	public val default: T,
	public val type: SettingType<T>,
	public val title: Int? = null,
	public val description: Int? = null,
	public val icon: Int? = null,
	public var onChanged: (() -> Unit)? = null,
	public val backupable: Boolean = true,
	public val settingsStore: SettingsStore<*, *>
) {
	public val fullKey: String = settingsStore prefixes key

	init {
		Settings.register(this)
	}

	private val stateDelegate: Lazy<MutableStateFlow<T>> = lazy {
		MutableStateFlow(type.decodeStorage(Settings.repository().raw(fullKey), default))
	}

	private val state: MutableStateFlow<T>
		get() = stateDelegate.value

	public fun get(): T = state.value

	public fun getOrNull(): T? {
		val value = get()
		return if (value != default) value else null
	}

	internal fun getEncoded(): Any? =
		try {
			type.encodeBackup(get())
		} catch (e: Exception) {
			logE(BACKUP_TAG, e) { "FAILED encoding setting: $key" }
			null
		}

	public fun flow(): Flow<T> = state

	public fun stateFlow(): StateFlow<T> = state

	public suspend fun set(value: T?) {
		if (value == null) {
			reset()
			return
		}
		try {
			if (value == state.value) return

			val encoded = type.encodeStorage(value)
			if (encoded == null) {
				logW(SETTINGS_TAG) { "FAILED to encode value for key: $key, resetting it" }
				reset()
				return
			}

			state.value = value
			val persisted = Settings.repository().write(fullKey, encoded)
			if (persisted) onChanged?.invoke()
		} catch (e: Exception) {
			logE(BACKUP_TAG, e) { "FAILED persisting setting for key: $key\nasked value: $value" }
		}
	}

	public suspend fun reset() {
		try {
			state.value = default
			val persisted = Settings.repository().write(fullKey, null)
			if (persisted) onChanged?.invoke()
		} catch (e: Exception) {
			logE(BACKUP_TAG, e) { "FAILED resetting setting: $key" }
		}
	}

	internal fun stageDecoded(raw: Any?): StagedWrite? {
		val decoded = try {
			type.decodeBackup(raw, default)
		} catch (e: Exception) {
			logE(BACKUP_TAG, e) { "FAILED decoding setting: $key" }
			default
		}
		return stageValue(decoded)
	}

	internal fun stageValue(value: T?): StagedWrite? {
		if (value == null) return stageReset()
		try {
			if (value == state.value) return null

			val encoded = type.encodeStorage(value)
			if (encoded == null) {
				logW(SETTINGS_TAG) { "FAILED to encode value for key: $key, resetting it" }
				return stageReset()
			}

			state.value = value
			return StagedWrite(fullKey, encoded)
		} catch (e: Exception) {
			logE(BACKUP_TAG, e) { "FAILED persisting setting for key: $key\nasked value: $value" }
			return null
		}
	}

	internal fun stageReset(): StagedWrite {
		state.value = default
		return StagedWrite(fullKey, null)
	}

	internal fun notifyChanged() {
		onChanged?.invoke()
	}

	internal fun refreshFromRepository() {
		if (stateDelegate.isInitialized()) {
			state.value = type.decodeStorage(Settings.repository().raw(fullKey), default)
		}
	}
}

internal data class StagedWrite(
	val fullKey: String,
	val encoded: String?
)
