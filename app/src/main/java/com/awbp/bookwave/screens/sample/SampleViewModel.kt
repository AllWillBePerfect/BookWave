package com.awbp.bookwave.screens.sample

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class SampleViewModel @Inject constructor() : ViewModel() {

    private val _value = MutableStateFlow(0)
    val value = _value.asStateFlow()

    fun inc() {
        _value.value++
    }

    fun dec() {
        _value.value--
    }
}