package io.github.elnix90.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import io.github.elnix90.core.settings.Setting
import io.github.elnix90.runtime.asState
import io.github.elnix90.shared.ui.dragon.components.DragonGroupScope
import io.github.elnix90.shared.ui.dragon.generic.ActionSelectorRow
import kotlinx.coroutines.launch

@Composable
internal fun DragonGroupScope.EnumSettingRow(
	setting: Setting<Any?>,
	enumClass: Class<*>,
	enabled: Boolean = true,
	desc: (@Composable (Any?) -> String)? = null,
	customDesc: (@Composable (Any?) -> String?)? = null
) {
	val scope = rememberCoroutineScope()

	val state by setting.asState()

	val actions: List<Enum<*>> =
		enumClass.enumConstants?.map { it as Enum<*> }.orEmpty()

	ActionSelectorRow(
		options = actions,
		selected = state as Enum<*>,
		label = stringResource(setting.title!!),
		icon = setting.icon!!,
		optionDesc = { option ->
			desc?.invoke(option) ?: customDesc?.invoke(option) ?: option.name
		},
		optionLabel = { it.name },
		enabled = enabled,
		resetEnabled = state != setting.default,
		onReset = {
			scope.launch {
				setting.reset()
			}
		}
	) {
		scope.launch {
			setting.set(it)
		}
	}
}
