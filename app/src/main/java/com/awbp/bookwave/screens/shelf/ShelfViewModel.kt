package com.awbp.bookwave.screens.shelf

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class ShelfUiState(
    val list: List<String>
) {
    companion object {
        fun empty(): ShelfUiState =
            ShelfUiState(
                list = emptyList()
            )

        fun fake(): ShelfUiState =
            ShelfUiState(
                list = listOf(
                    "Мастер и Маргарита",
                    "Пикник на обочине",
                    "Маленький принц",
                    "Дюна",
                    "Марсианские хроники",
                    "Цветы для Элджернона",
                    "Сто лет одиночества",
                    "Автостопом по галактике",
                )
            )
    }
}

@HiltViewModel
class ShelfViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(ShelfUiState.fake())
    val state = _state.asStateFlow()


}