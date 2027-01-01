package io.github.elnix90.core.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.elnix90.core.util.SETTINGS_TAG
import io.github.elnix90.core.util.toHexWithAlpha
import io.github.elnix90.logging.logE
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.json.JSONArray

public enum class SettingKind {
	BOOLEAN,
	INT,
	LONG,
	FLOAT,
	DOUBLE,
	STRING,
	DP,
	COLOR,
	ENUM,
	ENUM_LIST,
	ENUM_SET,
	STRING_LIST,
	STRING_SET,
	JSON_ARRAY,
	JSON_OBJECT,
	CUSTOM
}

/**
 * Custom setting codec used with [io.github.elnix90.core.stores.MapSettingsStore.custom].
 *
 * Implementations must keep [encodeBackup]/[decodeBackup] compatible with the
 * old `SettingObject.encode`/`decode` pair.
 */
public interface SettingCodec<T> {
	public fun encodeStorage(value: T): String?

	public fun decodeStorage(raw: String?, default: T): T

	public fun encodeBackup(value: T): Any?

	public fun decodeBackup(raw: Any?, default: T): T

	public fun decodeLegacyPreference(raw: Any?, default: T): T = decodeBackup(raw, default)
}

public sealed class SettingType<T>(
	public val kind: SettingKind
) {
	public abstract fun encodeStorage(value: T): String?

	public abstract fun decodeStorage(raw: String?, default: T): T

	public abstract fun encodeBackup(value: T): Any?

	public abstract fun decodeBackup(raw: Any?, default: T): T

	public open fun decodeLegacyPreference(raw: Any?, default: T): T = decodeBackup(raw, default)
}

public object BooleanSettingType : SettingType<Boolean>(SettingKind.BOOLEAN) {
	override fun encodeStorage(value: Boolean): String = value.toString()

	override fun decodeStorage(raw: String?, default: Boolean): Boolean =
		if (raw == null) default else getBooleanStrict(raw, default)

	override fun encodeBackup(value: Boolean): Any = value

	override fun decodeBackup(raw: Any?, default: Boolean): Boolean = getBooleanStrict(raw, default)
}

public data class IntSettingType(
	public val allowedRange: IntRange
) : SettingType<Int>(SettingKind.INT) {
	override fun encodeStorage(value: Int): String = value.toString()

	override fun decodeStorage(raw: String?, default: Int): Int =
		if (raw == null) default else getIntStrict(raw, default).coerceIn(allowedRange)

	override fun encodeBackup(value: Int): Any = value

	override fun decodeBackup(raw: Any?, default: Int): Int =
		getIntStrict(raw, default).coerceIn(allowedRange)
}

public data class LongSettingType(
	public val allowedRange: ClosedRange<Long>
) : SettingType<Long>(SettingKind.LONG) {
	override fun encodeStorage(value: Long): String = value.toString()

	override fun decodeStorage(raw: String?, default: Long): Long =
		if (raw == null) default else getLongStrict(raw, default).coerceIn(allowedRange)

	override fun encodeBackup(value: Long): Any = value

	override fun decodeBackup(raw: Any?, default: Long): Long =
		getLongStrict(raw, default).coerceIn(allowedRange)
}

public data class FloatSettingType(
	public val allowedRange: ClosedFloatingPointRange<Float>
) : SettingType<Float>(SettingKind.FLOAT) {
	override fun encodeStorage(value: Float): String = value.toString()

	override fun decodeStorage(raw: String?, default: Float): Float =
		if (raw == null) default else getFloatStrict(raw, default).coerceIn(allowedRange)

	override fun encodeBackup(value: Float): Any = value

	override fun decodeBackup(raw: Any?, default: Float): Float =
		getFloatStrict(raw, default).coerceIn(allowedRange)
}

public data class DoubleSettingType(
	public val allowedRange: ClosedRange<Double>
) : SettingType<Double>(SettingKind.DOUBLE) {
	override fun encodeStorage(value: Double): String = value.toString()

	override fun decodeStorage(raw: String?, default: Double): Double =
		if (raw == null) default else getDoubleStrict(raw, default).coerceIn(allowedRange)

	override fun encodeBackup(value: Double): Any = value

	override fun decodeBackup(raw: Any?, default: Double): Double =
		getDoubleStrict(raw, default).coerceIn(allowedRange)
}

public object StringSettingType : SettingType<String>(SettingKind.STRING) {
	override fun encodeStorage(value: String): String = value

	override fun decodeStorage(raw: String?, default: String): String = raw ?: default

	override fun encodeBackup(value: String): Any = value

	override fun decodeBackup(raw: Any?, default: String): String = getStringStrict(raw, default)
}

public data class DpSettingType(
	public val allowedRange: ClosedRange<Dp>
) : SettingType<Dp>(SettingKind.DP) {
	override fun encodeStorage(value: Dp): String = value.value.toInt().toString()

	override fun decodeStorage(raw: String?, default: Dp): Dp =
		if (raw == null) default else getDpStrict(raw, default).coerceIn(allowedRange)

	override fun encodeBackup(value: Dp): Any = value.value.toInt()

	override fun decodeBackup(raw: Any?, default: Dp): Dp =
		getDpStrict(raw, default).coerceIn(allowedRange)
}

public object ColorSettingType : SettingType<Color>(SettingKind.COLOR) {
	override fun encodeStorage(value: Color): String = value.toHexWithAlpha(false)

	override fun decodeStorage(raw: String?, default: Color): Color =
		if (raw == null) default else getColorStrict(raw, default)

	override fun encodeBackup(value: Color): Any = value.toHexWithAlpha(false)

	override fun decodeBackup(raw: Any?, default: Color): Color = getColorStrict(raw, default)
}

public data class EnumSettingType<E : Enum<E>>(
	public val enumClass: Class<E>
) : SettingType<E>(SettingKind.ENUM) {
	override fun encodeStorage(value: E): String = value.name

	override fun decodeStorage(raw: String?, default: E): E =
		if (raw == null) default else getEnumStrict(raw, default, enumClass)

	override fun encodeBackup(value: E): Any = value.name

	override fun decodeBackup(raw: Any?, default: E): E =
		getEnumStrict(raw, default, enumClass)
}

public data class EnumListSettingType<E : Enum<E>>(
	public val enumClass: Class<E>
) : SettingType<List<E>>(SettingKind.ENUM_LIST) {
	override fun encodeStorage(value: List<E>): String =
		value.joinToString(",") { it.name }

	override fun decodeStorage(raw: String?, default: List<E>): List<E> =
		if (raw == null) default else getEnumListStrict(raw, default, enumClass)

	override fun encodeBackup(value: List<E>): Any =
		value.joinToString(",") { it.name }

	override fun decodeBackup(raw: Any?, default: List<E>): List<E> =
		getEnumListStrict(raw, default, enumClass)
}

public data class EnumSetSettingType<E : Enum<E>>(
	public val enumClass: Class<E>
) : SettingType<Set<E>>(SettingKind.ENUM_SET) {
	override fun encodeStorage(value: Set<E>): String =
		value.joinToString(",") { it.name }

	override fun decodeStorage(raw: String?, default: Set<E>): Set<E> =
		if (raw == null) default else getEnumSetStrict(raw, default, enumClass)

	override fun encodeBackup(value: Set<E>): Any =
		value.mapTo(mutableSetOf()) { it.name }

	override fun decodeBackup(raw: Any?, default: Set<E>): Set<E> =
		getEnumSetStrict(raw, default, enumClass)

	override fun decodeLegacyPreference(raw: Any?, default: Set<E>): Set<E> =
		when (raw) {
			is Collection<*> -> raw.mapNotNullTo(mutableSetOf()) { elem ->
				enumClass.enumConstants?.firstOrNull { it.name == (elem as? String)?.trim() }
			}

			else -> getEnumSetStrict(raw, default, enumClass)
		}
}

public object StringListSettingType : SettingType<List<String>>(SettingKind.STRING_LIST) {
	override fun encodeStorage(value: List<String>): String = value.joinToString(",")

	override fun decodeStorage(raw: String?, default: List<String>): List<String> =
		if (raw == null) default else getStringListStrict(raw, default)

	override fun encodeBackup(value: List<String>): Any = value.joinToString(",")

	override fun decodeBackup(raw: Any?, default: List<String>): List<String> =
		getStringListStrict(raw, default)
}

public object StringSetSettingType : SettingType<Set<String>>(SettingKind.STRING_SET) {
	override fun encodeStorage(value: Set<String>): String =
		storageJson.encodeToString(ListSerializer(String.serializer()), value.toList())

	override fun decodeStorage(raw: String?, default: Set<String>): Set<String> {
		if (raw == null) return default
		return try {
			storageJson.decodeFromString(ListSerializer(String.serializer()), raw).toSet()
		} catch (_: Exception) {
			getStringSetStrict(raw, default)
		}
	}

	override fun encodeBackup(value: Set<String>): Any = value

	override fun decodeBackup(raw: Any?, default: Set<String>): Set<String> =
		getStringSetStrict(raw, default)
}

public class CustomSettingType<T>(
	private val codec: SettingCodec<T>
) : SettingType<T>(SettingKind.CUSTOM) {
	override fun encodeStorage(value: T): String? = codec.encodeStorage(value)

	override fun decodeStorage(raw: String?, default: T): T = codec.decodeStorage(raw, default)

	override fun encodeBackup(value: T): Any? = codec.encodeBackup(value)

	override fun decodeBackup(raw: Any?, default: T): T = codec.decodeBackup(raw, default)

	override fun decodeLegacyPreference(raw: Any?, default: T): T =
		codec.decodeLegacyPreference(raw, default)
}

private val storageJson = Json

private fun getBooleanStrict(
	raw: Any?,
	def: Boolean
): Boolean = when (raw) {
	is Boolean -> raw

	is Number -> raw.toInt() != 0

	is String -> when (raw.trim().lowercase()) {
		"true", "1", "yes", "y", "on" -> true
		"false", "0", "no", "n", "off" -> false
		else -> null
	}

	else -> null
} ?: def

private fun getIntStrict(raw: Any?, def: Int): Int = when (raw) {
	is Int -> raw
	is Number -> raw.toInt()
	is String -> raw.toIntOrNull()
	else -> null
} ?: def

private fun getLongStrict(raw: Any?, def: Long): Long = when (raw) {
	is Long -> raw
	is Number -> raw.toLong()
	is String -> raw.toLongOrNull()
	else -> null
} ?: def

private fun getFloatStrict(raw: Any?, def: Float): Float = when (raw) {
	is Float -> raw
	is Number -> raw.toFloat()
	is String -> raw.toFloatOrNull()
	else -> null
} ?: def

private fun getDoubleStrict(raw: Any?, def: Double): Double = when (raw) {
	is Double -> raw
	is Number -> raw.toDouble()
	is String -> raw.toDoubleOrNull()
	else -> null
} ?: def

private fun getStringStrict(raw: Any?, def: String): String = when (raw) {
	is String -> raw
	null -> def
	else -> raw.toString()
}

private fun getDpStrict(raw: Any?, def: Dp): Dp = when (raw) {
	is Int -> raw.dp
	is Number -> raw.toInt().dp
	is String -> raw.toIntOrNull()?.dp
	else -> null
} ?: def

private fun getColorStrict(raw: Any?, def: Color): Color = when (raw) {
	null -> null
	is Int -> Color(raw)
	is Number -> Color(raw.toInt())
	is String -> raw.toLongOrNull(16)?.let { Color(it.toInt()) }
	else -> null
} ?: def

private fun <E : Enum<E>> getEnumStrict(raw: Any?, def: E, enumClass: Class<E>): E =
	enumClass.enumConstants?.firstOrNull { it.name == raw } ?: def

private fun <E : Enum<E>> getEnumListStrict(
	raw: Any?,
	def: List<E>,
	enumClass: Class<E>
): List<E> = when (raw) {
	is String -> {
		try {
			raw
				.takeIf { it.isNotEmpty() }
				?.split(",")
				?.mapNotNull { elem ->
					enumClass.enumConstants?.firstOrNull { it.name == elem.trim() }
				}.orEmpty()
		} catch (e: Exception) {
			logE(SETTINGS_TAG, e) { "Failed to decode enumClass $enumClass object, using default value" }
			null
		}
	}

	else -> {
		null
	}
} ?: def

private fun <E : Enum<E>> getEnumSetStrict(
	raw: Any?,
	def: Set<E>,
	enumClass: Class<E>
): Set<E> = when (raw) {
	is JSONArray -> {
		(0 until raw.length())
			.mapNotNull { index ->
				val name = raw.opt(index) as? String
				enumClass.enumConstants?.firstOrNull { it.name == name }
			}.toSet()
	}

	is String -> {
		try {
			raw
				.takeIf { it.isNotEmpty() }
				?.split(",")
				?.mapNotNull { elem ->
					enumClass.enumConstants?.firstOrNull { it.name == elem.trim() }
				}.orEmpty()
				.toSet()
		} catch (e: Exception) {
			logE(SETTINGS_TAG, e) { "Failed to decode enumClass $enumClass object, using default value" }
			null
		}
	}

	else -> {
		null
	}
} ?: def

private fun getStringListStrict(raw: Any?, def: List<String>): List<String> {
	return try {
		with(raw.toString()) {
			val clean = trim()
			if (clean.isBlank()) return emptyList()
			clean
				.split(",")
				.map { it.trim().trim('"').trim('\'') }
				.filter { it.isNotBlank() }
		}
	} catch (_: Exception) {
		def
	}
}

private fun getStringSetStrict(raw: Any?, def: Set<String>): Set<String> {
	return when (raw) {
		is JSONArray -> {
			(0 until raw.length())
				.mapNotNull { raw.opt(it) as? String }
				.filter { it.isNotBlank() }
				.toSet()
		}

		is Set<*> -> {
			raw.flattenStrings().toSet()
		}

		is List<*> -> {
			raw.flattenStrings().toSet()
		}

		is String -> {
			try {
				val clean = raw.trim().removeSurrounding("[", "]")
				if (clean.isBlank()) return emptySet()
				clean
					.split(",")
					.map { it.trim().trim('"').trim('\'') }
					.filter { it.isNotBlank() }
					.toSet()
			} catch (_: Exception) {
				setOf(raw)
			}
		}

		else -> {
			null
		}
	} ?: def
}

private fun Collection<*>.flattenStrings(): List<String> = flatMap { item ->
	when (item) {
		is String -> listOf(item)
		is Collection<*> -> item.flattenStrings()
		else -> emptyList()
	}
}.filter { it.isNotBlank() }
