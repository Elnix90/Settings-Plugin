package io.github.elnix90.core.settings

import java.util.concurrent.CopyOnWriteArrayList

public object Settings {
	@Volatile
	private var repositoryOrNull: SettingsRepository? = null

	private val registry = CopyOnWriteArrayList<Setting<*>>()

	public val isInitialized: Boolean
		get() = repositoryOrNull != null

	internal fun repository(): SettingsRepository =
		repositoryOrNull ?: error("Settings.init(repository) must be called before accessing settings")

	internal fun register(setting: Setting<*>) {
		registry.add(setting)
	}

	public suspend fun init(repository: SettingsRepository) {
		repository.load()
		repositoryOrNull = repository
	}

	public suspend fun reload() {
		val repo = repository()
		repo.load()
		registry.forEach { it.refreshFromRepository() }
	}

	internal fun refreshAllCachedValues() {
		registry.forEach { it.refreshFromRepository() }
	}

	internal fun clearRegistryForTests() {
		registry.clear()
		repositoryOrNull = null
	}
}
