package com.awbp.bookwave.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.BuildConfig
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.component.BookWaveScaffoldWrapper
import com.awbp.bookwave.core.designsystem.model.ImageSourceType
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.ThemeMode
import com.awbp.bookwave.screens.settings.items.SettingsOptionItem
import com.awbp.bookwave.screens.settings.items.SettingsPressItem
import com.awbp.bookwave.screens.settings.items.SettingsSectionItem
import com.awbp.bookwave.screens.settings.items.models.SettingsItemBehaviour
import com.awbp.bookwave.screens.settings.items.settingsSection

private val coverOptions = listOf(
    false to R.string.settings_cover_illustrated,
    true to R.string.settings_cover_document,
)

private val themeOptions = listOf(
    ThemeMode.SYSTEM to R.string.settings_theme_system,
    ThemeMode.LIGHT to R.string.settings_theme_light,
    ThemeMode.DARK to R.string.settings_theme_dark,
)

@Composable
fun SettingsRoute(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
private fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
    onBackClick: () -> Unit,
) {

    BookWaveScaffoldWrapper(
        title = stringResource(R.string.settings_title),
        onNavigationIconClick = onBackClick,
        isLoading = uiState is SettingsUiState.Loading
    ) {
        if (uiState is SettingsUiState.Success) {
            val darkTheme = uiState.userSettings.themeMode.isDark(isSystemInDarkTheme())
            LazyColumn {
                item {
                    SettingsSectionItem(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        title = "Оформление"
                    )
                }
                settingsSection {
                    item {
                        SettingsPressItem(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            title = "Динамические цвета",
                            subTitle = "Использовать системную палитру Android для оформления приложения. Доступно на Android 12 и новее.",
                            sourceType = ImageSourceType.PainterResource(R.drawable.icon_palette),
                            behaviour = SettingsItemBehaviour.Switch(
                                isEnable = uiState.userSettings.isDynamicColor,
                                onClick = { onAction(SettingsUiAction.SwitchIsDynamicColor) }
                            )
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.padding(vertical = 4.dp))
                }

                settingsSection {
                    items(themeOptions) { pair, shape ->
                        val selected = uiState.userSettings.themeMode == pair.first
                        SettingsOptionItem(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            title = stringResource(pair.second),
                            selected = selected,
                            value = pair.first,
                            cornerShape = shape,
                            onClick = { onAction(SettingsUiAction.SetThemeMode(pair.first)) }
                        )
                    }
                }

                item {
                    if (uiState.themeWriteFailed) {
                        Text(
                            text = stringResource(R.string.settings_theme_save_error),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }

                if (darkTheme) {
                    item { Spacer(modifier = Modifier.padding(vertical = 4.dp)) }
                }
                settingsSection {
                    item {
                        AnimatedVisibility(
                            visible = darkTheme,
                            enter = fadeIn(
                                animationSpec = tween(durationMillis = 300)
                            ) + slideInVertically(
                                animationSpec = tween(durationMillis = 300),
                                initialOffsetY = { fullHeight -> fullHeight / 4 }
                            ) + scaleIn(
                                animationSpec = tween(durationMillis = 300),
                                initialScale = 0.95f,
                                transformOrigin = TransformOrigin.Center
                            ),
                            exit = fadeOut(
                                animationSpec = tween(durationMillis = 200)
                            ) + slideOutVertically(
                                animationSpec = tween(durationMillis = 200),
                                targetOffsetY = { fullHeight -> fullHeight / 6 }
                            ) + scaleOut(
                                animationSpec = tween(durationMillis = 200),
                                targetScale = 0.95f
                            )
                        ) {
                            SettingsPressItem(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                title = "Полностью черный",
                                subTitle = "Работает на OLED-экранах и включенной темной теме. \nЭкономит заряд батареи устройства.",
                                sourceType = ImageSourceType.PainterResource(R.drawable.icon_battery_save),
                                behaviour = SettingsItemBehaviour.Switch(
                                    isEnable = uiState.userSettings.isOledMode,
                                    onClick = { onAction(SettingsUiAction.SwitchIsOledMode) }
                                )
                            )
                        }

                    }

                }

                item {
                    Spacer(modifier = Modifier.padding(vertical = 4.dp))
                }
                item {
                    SettingsSectionItem(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        title = stringResource(R.string.settings_covers),
                    )
                }
                settingsSection {
                    items(coverOptions) { option, shape ->
                        SettingsOptionItem(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            title = stringResource(option.second),
                            selected = uiState.userSettings.useDocumentCovers == option.first,
                            value = option.first,
                            cornerShape = shape,
                            onClick = { onAction(SettingsUiAction.SetDocumentCovers(it)) },
                        )
                    }
                }
                item {
                    Text(
                        text = if (BuildConfig.DEBUG) {
                            stringResource(R.string.settings_app_version_debug, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
                        } else {
                            stringResource(R.string.settings_app_version, BuildConfig.VERSION_NAME)
                        },
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                    )
                }
            }

        }
    }
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {

    val uiState = SettingsUiState.Success()

    SettingsScreen(
        uiState = uiState,
        onAction = {},
        onBackClick = {},
    )
}
