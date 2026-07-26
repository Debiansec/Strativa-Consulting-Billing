package com.example.core.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.navigation.NavigationEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Base ViewModel providing standardized UI state handling (Loading, Error, Success)
 * and decoupled navigation events for feature ViewModels.
 */
abstract class BaseViewModel<T>(initialState: UiState<T> = UiState.Idle) : ViewModel() {

    protected val _uiState = MutableStateFlow<UiState<T>>(initialState)
    val uiState: StateFlow<UiState<T>> = _uiState.asStateFlow()

    protected val _navigationEvent = MutableSharedFlow<NavigationEvent>()
    val navigationEvent: SharedFlow<NavigationEvent> = _navigationEvent.asSharedFlow()

    protected fun setState(newState: UiState<T>) {
        _uiState.value = newState
    }

    fun navigateTo(route: String, popUpToRoute: String? = null, inclusive: Boolean = false) {
        viewModelScope.launch {
            _navigationEvent.emit(NavigationEvent.NavigateTo(route, popUpToRoute, inclusive))
        }
    }

    fun navigateBack() {
        viewModelScope.launch {
            _navigationEvent.emit(NavigationEvent.NavigateBack)
        }
    }
}
