package io.github.elnix90.runtime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.elnix90.core.settings.Setting
import kotlinx.coroutines.launch

/**
 * Collects the current value of this setting as a Compose [State].
 */
@Composable
public fun <T> Setting<T>.asState(default: T? = null): State<T> =
	flow().collectAsStateWithLifecycle(initialValue = default ?: get())

/**
 * Collects the current value of this setting as a Compose [MutableState].
 */
@Composable
public fun <T> Setting<T>.asMutableState(default: T? = null): MutableState<T> {
	val scope = rememberCoroutineScope()

	val state by flow().collectAsStateWithLifecycle(initialValue = default ?: get())

	return remember(state) {
		object : MutableState<T> {
			override var value: T
				get() = state
				set(value) {
					scope.launch {
						this@asMutableState.set(value)
					}
				}

			override fun component1() = value

			override fun component2(): (T) -> Unit = { value = it }
		}
	}
}

/**
 * Collects the current value of this setting as a Compose [State] that allows null values.
 */
@Composable
public fun <T> Setting<T>.asStateNull(): State<T?> =
	flow().collectAsStateWithLifecycle(initialValue = null)

/**
 * Collects the current value of this setting as a Compose [MutableState] that allows null values.
 */
@Composable
public fun <T> Setting<T>.asMutableStateNull(): MutableState<T?> {
	val scope = rememberCoroutineScope()

	val state by flow().collectAsStateWithLifecycle(initialValue = null)

	return remember(state) {
		object : MutableState<T?> {
			override var value: T?
				get() = state
				set(value) {
					scope.launch {
						this@asMutableStateNull.set(value)
					}
				}

			override fun component1() = value

			override fun component2(): (T?) -> Unit = { value = it }
		}
	}
}
