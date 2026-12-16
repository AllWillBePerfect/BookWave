package com.awbp.bookwave.screens.settings

import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.model.ShelfLayout
import com.awbp.bookwave.core.model.ThemeMode
import com.awbp.bookwave.core.model.UserSettings
import com.awbp.bookwave.testing.MainDispatcherRule
import com.awbp.bookwave.testing.repository.FakeSettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val initial = UserSettings.default().copy(
        themeMode = ThemeMode.DARK,
        shelfLayout = ShelfLayout.LIST,
    )
    private val repository = FakeSettingsRepository(initial)
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        viewModel = SettingsViewModel(repository)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
    }

    private fun TestScope.subscribe() {
        // WhileSubscribed starts collecting the repository only with an active observer.
        backgroundScope.launch { viewModel.uiState.collect() }
        runCurrent()
    }

    @Test
    fun loadingIsReplacedBySavedSettings() = runTest {
        assertEquals(SettingsUiState.Loading, viewModel.uiState.value)
        subscribe()
        assertEquals(SettingsUiState.Success(initial), viewModel.uiState.value)
    }

    @Test
    fun changingThemePreservesOtherPreferences() = runTest {
        subscribe()
        viewModel.onAction(SettingsUiAction.SetThemeMode(ThemeMode.LIGHT))
        runCurrent()
        val expected = initial.copy(themeMode = ThemeMode.LIGHT)
        assertEquals(expected, repository.userSettings.value)
        assertEquals(SettingsUiState.Success(expected), viewModel.uiState.value)
    }

    @Test
    fun switchesUpdateIndependently() = runTest {
        subscribe()
        viewModel.onAction(SettingsUiAction.SwitchIsOledMode)
        runCurrent()
        val oled = initial.copy(isOledMode = true)
        assertEquals(SettingsUiState.Success(oled), viewModel.uiState.value)

        viewModel.onAction(SettingsUiAction.SwitchIsDynamicColor)
        runCurrent()
        assertEquals(SettingsUiState.Success(oled.copy(isDynamicColor = false)), viewModel.uiState.value)
    }

    @Test
    fun failedWriteKeepsPreviousSettingsAndSuccessfulRetryClearsError() = runTest {
        subscribe()
        repository.failWrites = true
        val action = SettingsUiAction.SetThemeMode(ThemeMode.SYSTEM)
        viewModel.onAction(action)
        runCurrent()
        assertEquals(initial, repository.userSettings.value)
        assertEquals(SettingsUiState.Success(initial, themeWriteFailed = true), viewModel.uiState.value)

        repository.failWrites = false
        viewModel.onAction(action)
        runCurrent()
        assertEquals(SettingsUiState.Success(initial.copy(themeMode = ThemeMode.SYSTEM)), viewModel.uiState.value)
    }

    @Test
    fun externalChangesAreReflectedWithoutUiAction() = runTest {
        subscribe()
        repository.toggleShelfLayout()
        runCurrent()
        assertEquals(SettingsUiState.Success(initial.copy(shelfLayout = ShelfLayout.GRID)), viewModel.uiState.value)
    }
}
