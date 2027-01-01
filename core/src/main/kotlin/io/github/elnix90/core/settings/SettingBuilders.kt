package io.github.elnix90.core.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import io.github.elnix90.core.stores.MapSettingsStore
import io.github.elnix90.core.util.isNotBlankKey

public fun MapSettingsStore.boolean(
	default: Boolean,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<Boolean> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = BooleanSettingType,
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun MapSettingsStore.int(
	default: Int,
	allowedRange: IntRange,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<Int> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = IntSettingType(allowedRange),
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun MapSettingsStore.long(
	default: Long,
	allowedRange: ClosedRange<Long>,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<Long> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = LongSettingType(allowedRange),
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun MapSettingsStore.float(
	default: Float,
	allowedRange: ClosedFloatingPointRange<Float>,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<Float> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = FloatSettingType(allowedRange),
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun MapSettingsStore.double(
	default: Double,
	allowedRange: ClosedRange<Double>,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<Double> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = DoubleSettingType(allowedRange),
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun MapSettingsStore.string(
	default: String,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<String> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = StringSettingType,
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun MapSettingsStore.dp(
	default: Dp,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	allowedRange: ClosedRange<Dp>,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<Dp> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = DpSettingType(allowedRange),
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun MapSettingsStore.color(
	default: Color,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<Color> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = ColorSettingType,
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public inline fun <reified E : Enum<E>> MapSettingsStore.enum(
	default: E,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	noinline onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<E> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = EnumSettingType(E::class.java),
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public inline fun <reified E : Enum<E>> MapSettingsStore.enumList(
	default: List<E>,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	noinline onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<List<E>> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = EnumListSettingType(E::class.java),
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public inline fun <reified E : Enum<E>> MapSettingsStore.enumSet(
	default: Set<E>,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	noinline onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<Set<E>> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = EnumSetSettingType(E::class.java),
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun MapSettingsStore.stringList(
	default: List<String>,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<List<String>> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = StringListSettingType,
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun MapSettingsStore.stringSet(
	default: Set<String>,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<Set<String>> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = StringSetSettingType,
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)

public fun <T> MapSettingsStore.custom(
	default: T,
	codec: SettingCodec<T>,
	title: Int? = null,
	description: Int? = null,
	icon: Int? = null,
	key: String = "",
	onChanged: (() -> Unit)? = null,
	backupable: Boolean = true
): Setting<T> = Setting(
	key = key.isNotBlankKey,
	default = default,
	type = CustomSettingType(codec),
	title = title,
	description = description,
	icon = icon,
	onChanged = onChanged,
	backupable = backupable,
	settingsStore = this
)
