package io.github.elnix90.core.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.elnix90.core.stores.MapSettingsStore
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SettingTypeTest {
	@Test
	fun `boolean strict decoding matches legacy rules`() {
		assertEquals(true, BooleanSettingType.decodeBackup("yes", false))
		assertEquals(false, BooleanSettingType.decodeBackup("off", true))
		assertEquals(true, BooleanSettingType.decodeBackup(1, false))
		assertEquals(false, BooleanSettingType.decodeBackup(0, true))
		assertEquals(true, BooleanSettingType.decodeBackup("nope", true))
		assertEquals(true, BooleanSettingType.decodeStorage("TRUE", false))
		assertEquals(false, BooleanSettingType.decodeStorage("garbage", false))
		assertEquals("true", BooleanSettingType.encodeStorage(true))
	}

	@Test
	fun `numeric types coerce ranges and reject garbage`() {
		val intType = IntSettingType(0..10)
		assertEquals(10, intType.decodeBackup("99", 5))
		assertEquals(0, intType.decodeBackup(-4, 5))
		assertEquals(5, intType.decodeBackup("bad", 5))
		assertEquals(7, intType.decodeStorage("7", 5))
		assertEquals(10, intType.decodeStorage("100", 5))

		val longType = LongSettingType(0L..10L)
		assertEquals(10L, longType.decodeBackup(99, 5L))
		assertEquals(5L, longType.decodeBackup("bad", 5L))

		val floatType = FloatSettingType(0f..1f)
		assertEquals(1f, floatType.decodeBackup("5.5", 0.5f))
		assertEquals(0.5f, floatType.decodeBackup("x", 0.5f))

		val doubleType = DoubleSettingType(0.0..1.0)
		assertEquals(1.0, doubleType.decodeBackup(2.5, 0.5))
		assertEquals(0.5, doubleType.decodeBackup("x", 0.5))
	}

	@Test
	fun `dp and color use legacy storage and backup shapes`() {
		val dpType = DpSettingType(0.dp..100.dp)
		assertEquals(12.dp, dpType.decodeBackup("12", 0.dp))
		assertEquals(100.dp, dpType.decodeBackup(120, 0.dp))
		assertEquals(5.dp, dpType.decodeBackup("bad", 5.dp))
		assertEquals(12, dpType.encodeBackup(12.dp))
		assertEquals("12", dpType.encodeStorage(12.dp))

		val color = Color(0xFF6650A4.toInt())
		assertEquals("FF6650A4", ColorSettingType.encodeBackup(color))
		assertEquals("FF6650A4", ColorSettingType.encodeStorage(color))
		assertEquals(color, ColorSettingType.decodeBackup("FF6650A4", Color.Unspecified))
		assertEquals(color, ColorSettingType.decodeBackup(0xFF6650A4.toInt(), Color.Unspecified))
		assertEquals(Color.Unspecified, ColorSettingType.decodeBackup("not-hex", Color.Unspecified))
		assertEquals(color, ColorSettingType.decodeStorage("FF6650A4", Color.Unspecified))
	}

	@Test
	fun `enums decode case sensitively from strings and JSON arrays`() {
		val enumType = EnumSettingType(CodecMode::class.java)
		assertEquals(CodecMode.SECOND, enumType.decodeBackup("SECOND", CodecMode.FIRST))
		assertEquals(CodecMode.FIRST, enumType.decodeBackup("second", CodecMode.FIRST))
		assertEquals("SECOND", enumType.encodeBackup(CodecMode.SECOND))
		assertEquals("SECOND", enumType.encodeStorage(CodecMode.SECOND))

		val listType = EnumListSettingType(CodecMode::class.java)
		assertEquals(listOf(CodecMode.SECOND, CodecMode.THIRD), listType.decodeBackup("SECOND,BOGUS, THIRD", emptyList()))
		assertEquals(emptyList(), listType.decodeBackup("", listOf(CodecMode.FIRST)))
		assertEquals(listOf(CodecMode.FIRST), listType.decodeBackup(42, listOf(CodecMode.FIRST)))
		assertEquals("SECOND,THIRD", listType.encodeBackup(listOf(CodecMode.SECOND, CodecMode.THIRD)))

		val setType = EnumSetSettingType(CodecMode::class.java)
		assertEquals(setOf(CodecMode.SECOND, CodecMode.THIRD), setType.decodeBackup("SECOND,THIRD,UNKNOWN", emptySet()))
		assertEquals(
			setOf(CodecMode.FIRST, CodecMode.THIRD),
			setType.decodeBackup(JSONArray().put("FIRST").put("THIRD"), emptySet())
		)
		assertEquals(
			setOf(CodecMode.FIRST, CodecMode.SECOND),
			setType.decodeLegacyPreference(setOf("FIRST", "SECOND", "UNKNOWN"), emptySet())
		)
		assertEquals(setOf("SECOND"), setType.encodeBackup(setOf(CodecMode.SECOND)))
	}

	@Test
	fun `string lists and sets keep old coercion rules`() {
		assertEquals(listOf("a", "b", "c"), StringListSettingType.decodeBackup(" a, \"b\", 'c' ", emptyList()))
		assertEquals(emptyList(), StringListSettingType.decodeBackup("   ", listOf("default")))
		assertEquals("a,b", StringListSettingType.encodeBackup(listOf("a", "b")))
		assertEquals("a,b", StringListSettingType.encodeStorage(listOf("a", "b")))

		val setDefault = setOf("def")
		assertEquals(setOf("a", "b"), StringSetSettingType.decodeBackup("[\"a\", \"b\"]", setDefault))
		assertEquals(setOf("a", "b"), StringSetSettingType.decodeBackup(JSONArray().put("a").put("b"), setDefault))
		assertEquals(setOf("a", "b"), StringSetSettingType.decodeBackup(listOf("a", "b"), setDefault))
		assertEquals(setOf("a", "b"), StringSetSettingType.decodeLegacyPreference(setOf("a", "b", ""), setDefault))
		assertEquals(setDefault, StringSetSettingType.decodeBackup(42, setDefault))
		assertEquals(setOf("a", "b"), StringSetSettingType.encodeBackup(setOf("a", "b")))

		val encoded = StringSetSettingType.encodeStorage(setOf("a,b", "c"))
		assertEquals(setOf("a,b", "c"), StringSetSettingType.decodeStorage(encoded, emptySet()))
		assertEquals(setOf("x", "y"), StringSetSettingType.decodeStorage("x,y", emptySet()))
	}

	@Test
	fun `backup export and import round trip through json text`() {
		val repo = FakeDaoForCodec()
		Settings.clearRegistryForTests()
		runBlocking { Settings.init(SettingsRepository(repo)) }
		val store = CodecTestStore()
		kotlinx.coroutines.runBlocking {
			store.flag.set(true)
			store.count.set(8)
			store.label.set("line")
			store.mode.set(CodecMode.THIRD)
			store.modeList.set(listOf(CodecMode.SECOND, CodecMode.THIRD))
			store.modeSet.set(setOf(CodecMode.FIRST, CodecMode.THIRD))
			store.stringList.set(listOf("one", "two"))
			store.stringSet.set(setOf("alpha", "beta"))
			store.dp.set(42.dp)
			store.color.set(Color(0xFF112233.toInt()))
			store.long.set(9_000_000_000L)
			store.floatValue.set(0.75f)
			store.doubleValue.set(2.5)
		}

		val exported = store.exportForBackup(false)!!
		val reparsed = JSONObject(exported.toString())
		assertEquals(true, reparsed.get("flag"))
		assertEquals(8, reparsed.get("count"))
		assertEquals("THIRD", reparsed.get("mode"))
		assertEquals(
			setOf("FIRST", "THIRD"),
			reparsed.getJSONArray("modeSet").let { arr ->
				(0 until arr.length()).map { arr.getString(it) }.toSet()
			}
		)
		assertEquals(
			setOf("alpha", "beta"),
			reparsed.getJSONArray("stringSet").let { arr ->
				(0 until arr.length()).map { arr.getString(it) }.toSet()
			}
		)

		val target = CodecTestStore()
		kotlinx.coroutines.runBlocking {
			target.importFromBackup(reparsed)
			assertEquals(true, target.flag.get())
			assertEquals(8, target.count.get())
			assertEquals("line", target.label.get())
			assertEquals(CodecMode.THIRD, target.mode.get())
			assertEquals(listOf(CodecMode.SECOND, CodecMode.THIRD), target.modeList.get())
			assertEquals(setOf(CodecMode.FIRST, CodecMode.THIRD), target.modeSet.get())
			assertEquals(listOf("one", "two"), target.stringList.get())
			assertEquals(setOf("alpha", "beta"), target.stringSet.get())
			assertEquals(42.dp, target.dp.get())
			assertEquals(Color(0xFF112233.toInt()), target.color.get())
			assertEquals(9_000_000_000L, target.long.get())
			assertEquals(0.75f, target.floatValue.get())
			assertEquals(2.5, target.doubleValue.get())
		}
		Settings.clearRegistryForTests()
	}

	@Test
	fun `legacy json fixture values decode through types`() {
		val fixture = javaClass.classLoader!!.getResourceAsStream("backup-4.0.0-witness.json")
		if (fixture == null) return
		val root = JSONObject(fixture.bufferedReader().use { it.readText() })
		val backup = root.getJSONObject("backup")
		assertEquals(false, BooleanSettingType.decodeBackup(backup.opt("autoBackupEnabled"), true))
		assertEquals("", StringSettingType.decodeBackup(backup.opt("autoBackupUri"), "x"))
		assertEquals(emptySet(), StringSetSettingType.decodeBackup(backup.opt("backupStores"), setOf("x")))

		val color = root.getJSONObject("color").getString("primaryColor")
		assertEquals(Color(0xFF6650A4.toInt()), ColorSettingType.decodeBackup(color, Color.Unspecified))
	}

	class FakeDaoForCodec : SettingDao {
		private val rows = LinkedHashMap<String, String>()

		override suspend fun loadAll(): List<SettingEntity> =
			rows.map { SettingEntity(it.key, it.value) }

		override suspend fun upsert(row: SettingEntity) {
			rows[row.fullKey] = row.value
		}

		override suspend fun upsertAll(rows: List<SettingEntity>) {
			rows.forEach { this.rows[it.fullKey] = it.value }
		}

		override suspend fun insertMissing(rows: List<SettingEntity>): List<Long> =
			rows.map { row -> if (this.rows.putIfAbsent(row.fullKey, row.value) == null) 1L else -1L }

		override suspend fun delete(key: String) {
			rows.remove(key)
		}

		override suspend fun deleteAll(keys: List<String>) {
			keys.forEach { rows.remove(it) }
		}

		override suspend fun clear() {
			rows.clear()
		}

		override suspend fun count(): Int = rows.size
	}
}

internal class CodecTestStore : MapSettingsStore() {
	val flag = boolean(default = false, key = "flag")
	val count = int(default = 5, allowedRange = 0..10, key = "count")
	val label = string(default = "hello", key = "label")
	val long = long(default = 1L, allowedRange = 0L..10_000_000_000L, key = "long")
	val floatValue = float(default = 0.5f, allowedRange = 0f..1f, key = "floatValue")
	val doubleValue = double(default = 1.5, allowedRange = 0.0..5.0, key = "doubleValue")
	val dp = dp(default = 0.dp, allowedRange = 0.dp..100.dp, key = "dp")
	val color = color(default = Color.Black, key = "color")
	val mode = enum<CodecMode>(default = CodecMode.FIRST, key = "mode")
	val modeList = enumList<CodecMode>(default = emptyList(), key = "modeList")
	val modeSet = enumSet<CodecMode>(default = emptySet(), key = "modeSet")
	val stringList = stringList(default = emptyList(), key = "stringList")
	val stringSet = stringSet(default = emptySet(), key = "stringSet")

	@Suppress("ktlint:standard:property-naming")
	override val ALL: Set<Setting<*>> = setOf(
		flag,
		count,
		label,
		long,
		floatValue,
		doubleValue,
		dp,
		color,
		mode,
		modeList,
		modeSet,
		stringList,
		stringSet
	)
}

internal enum class CodecMode { FIRST, SECOND, THIRD }
