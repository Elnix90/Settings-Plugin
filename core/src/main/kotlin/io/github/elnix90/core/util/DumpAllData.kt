package io.github.elnix90.core.util

import io.github.elnix90.core.settings.Settings

public suspend fun dumpALlData(): String = Settings.repository().rawSnapshot().toString()
