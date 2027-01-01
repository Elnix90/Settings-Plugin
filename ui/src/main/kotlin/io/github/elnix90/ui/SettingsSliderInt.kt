package io.github.elnix90.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.elnix90.core.settings.IntSettingType
import io.github.elnix90.core.settings.Setting
import io.github.elnix90.runtime.asState
import io.github.elnix90.shared.ui.dragon.components.DragonGroupScope
import io.github.elnix90.shared.ui.dragon.components.SliderWithLabel
import kotlinx.coroutines.launch

@Composable
internal fun DragonGroupScope.IntSettingRow(
	setting: Setting<Int>,
	enabled: Boolean = true,
	customDesc: (@Composable (Int) -> String?)? = null,
	onChange: ((Int) -> Unit)? = null
) {
	val scope = rememberCoroutineScope()

	val state by setting.asState()

	var tempState by remember { mutableIntStateOf(state) }

	LaunchedEffect(state) { tempState = state }

	SliderWithLabel(
		label = stringResource(setting.title!!),
		description = customDesc?.invoke(state) ?: stringResource(setting.description!!),
		value = tempState,
		valueRange = (setting.type as IntSettingType).allowedRange,
		enabled = enabled,
		resetEnabled = tempState != setting.default,
		onReset = { scope.launch { setting.reset() } },
		onDragStateChange = {
			scope.launch { setting.set(tempState) }
		}
	) {
		tempState = it
		onChange?.invoke(it)
	}
}
