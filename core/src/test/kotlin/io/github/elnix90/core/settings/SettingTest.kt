package io.github.elnix90.core.settings

import io.github.elnix90.core.stores.MapSettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class SettingTest {
	private class FakeSettingDao(
		initial: Map<String, String> = emptyMap()
	) : SettingDao {
		val rows = LinkedHashMap<String, String>().apply { putAll(initial) }
		var loadAllCalls = 0
		var upsertCalls = 0
		var deleteCalls = 0
		var replaceAllCalls = 0
		var clearCalls = 0
		var failWrites = false

		override suspend fun loadAll(): List<SettingEntity> {
			loadAllCalls++
			return rows.map { SettingEntity(it.key, it.value) }
		}

		override suspend fun upsert(row: SettingEntity) {
			check(!failWrites) { "write failed" }
			upsertCalls++
			rows[row.fullKey] = row.value
		}

		override suspend fun upsertAll(rows: List<SettingEntity>) {
			check(!failWrites) { "write failed" }
			rows.forEach { this.rows[it.fullKey] = it.value }
		}

		override suspend fun insertMissing(rows: List<SettingEntity>): List<Long> {
			check(!failWrites) { "write failed" }
			return rows.map { row ->
				if (this.rows.putIfAbsent(row.fullKey, row.value) == null) 1L else -1L
			}
		}

		override suspend fun delete(key: String) {
			check(!failWrites) { "write failed" }
			deleteCalls++
			rows.remove(key)
		}

		override suspend fun deleteAll(keys: List<String>) {
			check(!failWrites) { "write failed" }
			keys.forEach { rows.remove(it) }
		}

		override suspend fun clear() {
			check(!failWrites) { "write failed" }
			clearCalls++
			rows.clear()
		}

		override suspend fun count(): Int = rows.size

		override suspend fun replaceAll(rows: List<SettingEntity>, keysToDelete: List<String>) {
			check(!failWrites) { "write failed" }
			replaceAllCalls++
			keysToDelete.forEach { this.rows.remove(it) }
			rows.forEach { this.rows[it.fullKey] = it.value }
		}
	}

	private enum class Mode { FIRST, SECOND, THIRD }

	private class TestMapSettingsStore : MapSettingsStore() {
		val flag = boolean(default = false, key = "flag")
		val count = int(default = 5, allowedRange = 0..10, key = "count")
		val label = string(default = "hello", key = "label")
		val mode = enum(default = Mode.FIRST, key = "mode")
		val hidden = string(default = "secret", key = "hidden", backupable = false)
		val custom = custom(
			default = Mode.FIRST,
			codec = object : SettingCodec<Mode> {
				override fun encodeStorage(value: Mode): String = value.name.lowercase()

				override fun decodeStorage(raw: String?, default: Mode): Mode =
					raw?.let { name -> enumValues<Mode>().firstOrNull { it.name.lowercase() == name } } ?: default

				override fun encodeBackup(value: Mode): Any = value.name

				override fun decodeBackup(raw: Any?, default: Mode): Mode =
					enumValues<Mode>().firstOrNull { it.name == raw } ?: default
			},
			key = "custom"
		)

		@Suppress("ktlint:standard:property-naming")
		override val ALL: Set<Setting<*>> = setOf(flag, count, label, mode, hidden, custom)
	}

	private class TestJsonObjectSettingsStore : io.github.elnix90.core.stores.JsonObjectSettingsStore()

	private class TestJsonArraySettingsStore : io.github.elnix90.core.stores.JsonArraySettingsStore()

	private lateinit var dao: FakeSettingDao
	private lateinit var store: TestMapSettingsStore

	@BeforeTest
	fun setUp(): Unit = runBlocking {
		Settings.clearRegistryForTests()
		dao = FakeSettingDao()
		Settings.init(SettingsRepository(dao))
		store = TestMapSettingsStore()
	}

	@AfterTest
	fun tearDown() {
		Settings.clearRegistryForTests()
	}

	@Test
	fun `init loads once and reads stored values synchronously`(): Unit = runBlocking {
		val store = store
		val rawName = store.flag.fullKey
		val seeded = FakeSettingDao(mapOf(rawName to "true", store.count.fullKey to "9"))
		Settings.clearRegistryForTests()
		Settings.init(SettingsRepository(seeded))

		val seededStore = TestMapSettingsStore()
		assertEquals(1, seeded.loadAllCalls)
		assertTrue(seededStore.flag.get())
		assertEquals(9, seededStore.count.get())
		assertEquals("hello", seededStore.label.get())
		assertEquals(1, seeded.loadAllCalls)
	}

	@Test
	fun `writeMissing inserts only absent rows and refreshes cache`(): Unit = runBlocking {
		dao.rows["existing"] = "kept"
		Settings.repository().load()

		assertEquals(1, Settings.repository().writeMissing(mapOf("existing" to "replaced", "new" to "value")))
		assertEquals("kept", Settings.repository().raw("existing"))
		assertEquals("value", Settings.repository().raw("new"))
		assertEquals("kept", dao.rows["existing"])
		dao.failWrites = true
		assertNull(Settings.repository().writeMissing(mapOf("failed" to "value")))
		assertNull(Settings.repository().raw("failed"))
	}

	@Test
	fun `init fails fast when settings accessed first`() {
		Settings.clearRegistryForTests()
		val before = store.flag
		assertFailsWith<IllegalStateException> { before.get() }
	}

	@Test
	fun `getOrNull returns null only for default`(): Unit = runBlocking {
		assertNull(store.flag.getOrNull())
		store.flag.set(true)
		assertEquals(true, store.flag.getOrNull())
	}

	@Test
	fun `set updates cache immediately persists single row and fires onChanged once`(): Unit = runBlocking {
		var changes = 0
		store.flag.onChanged = { changes++ }
		val loadsBefore = dao.loadAllCalls

		store.flag.set(true)

		assertTrue(store.flag.get())
		assertEquals("true", dao.rows[store.flag.fullKey])
		assertEquals(1, dao.upsertCalls)
		assertEquals(loadsBefore, dao.loadAllCalls)
		assertEquals(1, changes)

		store.flag.set(true)
		assertEquals(1, dao.upsertCalls)
		assertEquals(1, changes)
	}

	@Test
	fun `set null and reset delete row and restore default`(): Unit = runBlocking {
		var changes = 0
		store.label.onChanged = { changes++ }

		store.label.set("changed")
		assertEquals("changed", dao.rows[store.label.fullKey])
		assertEquals(1, changes)

		store.label.set(null)
		assertEquals("hello", store.label.get())
		assertNull(dao.rows[store.label.fullKey])
		assertEquals(1, dao.deleteCalls)
		assertEquals(2, changes)

		store.label.set("again")
		store.label.reset()
		assertEquals("hello", store.label.get())
		assertEquals(2, dao.deleteCalls)
		assertEquals(4, changes)
	}

	@Test
	fun `flow emits cached updates and shares state`(): Unit = runBlocking {
		val flow = store.count.flow()
		assertEquals(5, flow.first())
		assertEquals(flow, store.count.stateFlow())

		store.count.set(8)
		assertEquals(8, flow.first())
	}

	@Test
	fun `failed write keeps cached value and skips onChanged`(): Unit = runBlocking {
		var changes = 0
		store.flag.onChanged = { changes++ }
		dao.failWrites = true

		store.flag.set(true)

		assertTrue(store.flag.get())
		assertEquals(0, changes)
		assertTrue(dao.rows.isEmpty())
	}

	@Test
	fun `write failure on reset keeps cache default and skips onChanged`(): Unit = runBlocking {
		store.flag.set(true)
		var changes = 0
		store.flag.onChanged = { changes++ }
		dao.failWrites = true

		store.flag.reset()

		assertFalse(store.flag.get())
		assertEquals(0, changes)
	}

	@Test
	fun `setAll persists all in one batch transaction and supports backup rules`(): Unit = runBlocking {
		store.setAll(
			mapOf(
				"flag" to true,
				"count" to 99,
				"label" to "world",
				"mode" to "SECOND",
				"hidden" to "updated",
				"unknown" to "ignored"
			)
		)

		assertEquals(1, dao.replaceAllCalls)
		assertEquals(0, dao.upsertCalls)
		assertTrue(store.flag.get())
		assertEquals(10, store.count.get())
		assertEquals("world", store.label.get())
		assertEquals(Mode.SECOND, store.mode.get())
		assertEquals("updated", store.hidden.get())
		assertEquals(5, dao.rows.size)

		val normal = store.getAll(false)
		assertEquals(setOf("flag", "count", "label", "mode"), normal.keys)
		assertEquals(true, normal["flag"])
		assertEquals(10, normal["count"])
		assertEquals("world", normal["label"])
		assertEquals("SECOND", normal["mode"])
		assertEquals(false, normal.containsKey("hidden"))
		assertEquals(false, normal.containsKey("custom"))

		val forced = store.getAll(true)
		assertEquals(
			setOf("flag", "count", "label", "mode", "hidden", "custom"),
			forced.keys
		)
		assertEquals("FIRST", forced["custom"])
	}

	@Test
	fun `importFromBackup decodes old json values ignores unknown keys and batches once`(): Unit = runBlocking {
		val backup = JSONObject(
			mapOf(
				"flag" to "yes",
				"count" to "42",
				"label" to 123,
				"mode" to "THIRD",
				"hidden" to "imported",
				"custom" to "SECOND",
				"unknown" to "ignored"
			)
		)
		store.importFromBackup(backup)

		assertEquals(1, dao.replaceAllCalls)
		assertTrue(store.flag.get())
		assertEquals(10, store.count.get())
		assertEquals("123", store.label.get())
		assertEquals(Mode.THIRD, store.mode.get())
		assertEquals("imported", store.hidden.get())
		assertEquals(Mode.SECOND, store.custom.get())
		assertEquals(6, dao.rows.size)
	}

	@Test
	fun `resetAll resets every setting in one batch`(): Unit = runBlocking {
		store.setAll(mapOf("flag" to true, "count" to 7, "label" to "x", "mode" to "SECOND"))
		val before = dao.replaceAllCalls
		var changes = 0
		store.ALL.forEach { it.onChanged = { changes++ } }

		store.resetAll()

		assertEquals(before + 1, dao.replaceAllCalls)
		assertFalse(store.flag.get())
		assertEquals(5, store.count.get())
		assertEquals("hello", store.label.get())
		assertEquals(Mode.FIRST, store.mode.get())
		assertTrue(dao.rows.isEmpty())
		assertEquals(store.ALL.size, changes)
	}

	@Test
	fun `reload refreshes initialized settings from repository`(): Unit = runBlocking {
		assertFalse(store.flag.get())
		dao.rows[store.flag.fullKey] = "true"
		Settings.reload()
		assertTrue(store.flag.get())
	}

	@Test
	fun `clearAllData clears rows cache and refreshes cached settings`(): Unit = runBlocking {
		store.label.set("changed")
		io.github.elnix90.core.util
			.clearAllData()

		assertEquals(1, dao.clearCalls)
		assertTrue(dao.rows.isEmpty())
		assertEquals("hello", store.label.get())
	}

	@Test
	fun `json object store round trips raw json through repository`(): Unit = runBlocking {
		val jsonStore = TestJsonObjectSettingsStore()
		assertNull(jsonStore.getAll(false))

		val payload = JSONObject().put("a", 1).put("b", "two")
		jsonStore.setAll(payload)
		assertEquals(payload.toString(), jsonStore.getAll(false)?.toString())
		assertEquals(1, dao.upsertCalls)

		jsonStore.importFromBackup(JSONObject().put("c", true))
		assertEquals("""{"c":true}""", jsonStore.exportForBackup(false)?.toString())
		assertEquals("""{"c":true}""", dao.rows[jsonStore.jsonSetting.fullKey])
	}

	@Test
	fun `json array store round trips raw json through repository`(): Unit = runBlocking {
		val jsonStore = TestJsonArraySettingsStore()
		assertNull(jsonStore.getAll(false))

		val payload = JSONArray().put("a").put(2)
		jsonStore.setAll(payload)
		assertEquals(payload.toString(), jsonStore.getAll(false)?.toString())
		assertEquals(1, dao.upsertCalls)

		jsonStore.importFromBackup(JSONArray().put(true))
		assertEquals("[true]", jsonStore.exportForBackup(false)?.toString())
		assertEquals("[true]", dao.rows[jsonStore.jsonSetting.fullKey])
	}

	@Test
	fun `custom codec preserves storage and backup formats`(): Unit = runBlocking {
		store.custom.set(Mode.THIRD)
		assertEquals("third", dao.rows[store.custom.fullKey])
		assertEquals("THIRD", store.custom.getEncoded())

		store.importFromBackup(JSONObject(mapOf("custom" to "SECOND")))
		assertEquals(Mode.SECOND, store.custom.get())
		assertEquals("second", dao.rows[store.custom.fullKey])
		assertNotNull(store.exportForBackup(false))
	}
}
