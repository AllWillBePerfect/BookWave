package com.awbp.bookwave.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.R
import com.awbp.bookwave.core.settings.ThemeMode
import com.awbp.bookwave.core.widget.BookWaveScaffoldWrapper
import com.awbp.bookwave.ui.theme.PreviewTheme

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
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val themeWriteFailed by viewModel.themeWriteFailed.collectAsStateWithLifecycle()

    SettingsScreen(
        themeMode = themeMode,
        themeWriteFailed = themeWriteFailed,
        onThemeModeSelected = viewModel::setThemeMode,
        onBackClick = onBackClick,
    )
}

@Composable
private fun SettingsScreen(
    themeMode: ThemeMode,
    themeWriteFailed: Boolean,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onBackClick: () -> Unit,
) {
    BookWaveScaffoldWrapper(
        title = stringResource(R.string.settings_title),
        onNavigationIconClick = onBackClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            Column(modifier = Modifier.selectableGroup()) {
                for ((mode, label) in themeOptions) {
                    val selected = themeMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(
                                selected = selected,
                                onClick = { onThemeModeSelected(mode) },
                                role = Role.RadioButton,
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(16.dp))
                        Text(stringResource(label))
                    }
                }
            }

            if (themeWriteFailed) {
                Text(
                    text = stringResource(R.string.settings_theme_save_error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {
    SettingsScreen(
        themeMode = ThemeMode.SYSTEM,
        themeWriteFailed = false,
        onThemeModeSelected = {},
        onBackClick = {},
    )
}
