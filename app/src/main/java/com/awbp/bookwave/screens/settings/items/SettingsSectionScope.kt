package com.awbp.bookwave.screens.settings.items

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.screens.settings.items.models.SettingsShape

@Stable
class SettingsSectionScope internal constructor() {

    internal val items = mutableListOf<Entry>()

    internal data class Entry(
        val key: Any?,
        val content: @Composable (Shape) -> Unit,
    )

    /** Одиночный элемент секции. */
    fun item(
        key: Any? = null,
        content: @Composable (Shape) -> Unit,
    ) {
        items.add(Entry(key, content))
    }

    /** Список элементов. */
    fun <T> items(
        items: List<T>,
        key: ((T) -> Any?)? = null,
        content: @Composable (T, Shape) -> Unit,
    ) {
        items.forEach { value ->
            this.items.add(
                Entry(
                    key = key?.invoke(value),
                    content = { shape -> content(value, shape) },
                )
            )
        }
    }

    /** Список элементов (массив). */
    fun <T> items(
        items: Array<T>,
        key: ((T) -> Any?)? = null,
        content: @Composable (T, Shape) -> Unit,
    ) = items(items.asList(), key, content)

    /** Список элементов с индексом. */
    fun <T> itemsIndexed(
        items: List<T>,
        key: ((index: Int, item: T) -> Any?)? = null,
        content: @Composable (index: Int, item: T, shape: Shape) -> Unit,
    ) {
        items.forEachIndexed { index, value ->
            this.items.add(
                Entry(
                    key = key?.invoke(index, value),
                    content = { shape -> content(index, value, shape) },
                )
            )
        }
    }

    /** Список элементов с индексом (массив). */
    fun <T> itemsIndexed(
        items: Array<T>,
        key: ((index: Int, item: T) -> Any?)? = null,
        content: @Composable (index: Int, item: T, shape: Shape) -> Unit,
    ) = itemsIndexed(items.asList(), key, content)
}

val LocalSettingsItemShape = compositionLocalOf<Shape> { SettingsShape.SINGLE }

@Composable
fun SettingsSection(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(2.dp),
    content: SettingsSectionScope.() -> Unit
) {
    val scope = remember { SettingsSectionScope() }.apply {
        items.clear()
        content()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = verticalArrangement
    ) {
        scope.items.forEachIndexed { index, entry ->
            val shape = SettingsShape.forIndex(index, scope.items.size)
            CompositionLocalProvider(LocalSettingsItemShape provides shape) {
                entry.content(shape)
            }
        }
    }
}

fun LazyListScope.settingsSection(
    content: SettingsSectionScope.() -> Unit
) {
    val scope = SettingsSectionScope().apply { content() }
    scope.items.forEachIndexed { index, entry ->
        val shape = SettingsShape.forIndex(index, scope.items.size)
        item {
            CompositionLocalProvider(LocalSettingsItemShape provides shape) {
                entry.content(shape)
            }
        }
    }
}