package io.github.elnix90.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.elnix90.annotations.SettingCall
import io.github.elnix90.core.settings.EnumSettingType
import io.github.elnix90.core.settings.Setting
import io.github.elnix90.core.settings.SettingKind
import io.github.elnix90.shared.ui.dragon.components.DragonGroupScope

@SettingCall
@Composable
public fun <T> DragonGroupScope.Setting(
	setting: Setting<T>,
	enabled: Boolean = true,
	modifier: Modifier = Modifier,
	decimals: Int = 2,
	singleChar: Boolean = true,
	singleLine: Boolean = false,
	needValidationToEnable: Boolean = false,
	needValidationToDisable: Boolean = false,
	confirmText: String = "Are you sure?",
	onChange: ((T) -> Unit)? = null,
	customDesc: (@Composable (T) -> String?)? = null,
	desc: (@Composable (T) -> String)? = null,
	onCheck: ((Boolean) -> Unit)? = null
) {
	@Suppress("UNCHECKED_CAST")
	when (setting.type.kind) {
		SettingKind.BOOLEAN -> BooleanSettingRow(
			setting = setting as Setting<Boolean>,
			enabled = enabled,
			needValidationToEnable = needValidationToEnable,
			needValidationToDisable = needValidationToDisable,
			confirmText = confirmText,
			onCheck = onCheck
		)

		SettingKind.INT -> IntSettingRow(
			setting = setting as Setting<Int>,
			enabled = enabled,
			customDesc = customDesc as (@Composable (Int) -> String?)?,
			onChange = onChange as ((Int) -> Unit)?
		)

		SettingKind.FLOAT -> FloatSettingRow(
			setting = setting as Setting<Float>,
			modifier = modifier,
			decimals = decimals,
			enabled = enabled,
			customDesc = customDesc as (@Composable (Float) -> String?)?
		)

		SettingKind.DP -> DpSettingRow(
			setting = setting as Setting<androidx.compose.ui.unit.Dp>,
			enabled = enabled,
			customDesc = customDesc as (@Composable (androidx.compose.ui.unit.Dp) -> String?)?
		)

		SettingKind.STRING -> StringSettingRow(
			setting = setting as Setting<String>,
			enabled = enabled,
			singleChar = singleChar,
			singleLine = singleLine
		)

		SettingKind.ENUM -> EnumSettingRow(
			setting = setting as Setting<Any?>,
			enumClass = (setting.type as EnumSettingType<*>).enumClass,
			enabled = enabled,
			desc = desc as (@Composable (Any?) -> String)?,
			customDesc = customDesc as (@Composable (Any?) -> String?)?
		)

		else -> Unit
	}
}
