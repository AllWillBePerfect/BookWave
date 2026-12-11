package com.awbp.bookwave.core.model

sealed interface AppResult<out T, out E> {
    data class Success<T>(val value: T) : AppResult<T, Nothing>

    data class Failure<E>(val error: E) : AppResult<Nothing, E>
}
