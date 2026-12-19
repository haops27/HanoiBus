package com.hanoibus.app.ui.navigation

import com.hanoibus.app.domain.RouteOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the currently selected RouteOption shared across SCR-03 (Search),
 * SCR-04 (Map), and SCR-05 (Route Detail) without serializing complex objects
 * through Navigation Compose route arguments.
 */
class JourneySelectionHolder {

    private val _selectedOption = MutableStateFlow<RouteOption?>(null)
    val selectedOption: StateFlow<RouteOption?> = _selectedOption.asStateFlow()

    private val _selectedLegIndex = MutableStateFlow(0)
    val selectedLegIndex: StateFlow<Int> = _selectedLegIndex.asStateFlow()

    fun select(option: RouteOption, initialLegIndex: Int = 0) {
        _selectedOption.value = option
        _selectedLegIndex.value = initialLegIndex.coerceIn(0, (option.legs.size - 1).coerceAtLeast(0))
    }

    fun setLegIndex(index: Int) {
        val maxIdx = (_selectedOption.value?.legs?.lastIndex ?: 0).coerceAtLeast(0)
        _selectedLegIndex.value = index.coerceIn(0, maxIdx)
    }

    fun clear() {
        _selectedOption.value = null
        _selectedLegIndex.value = 0
    }
}
