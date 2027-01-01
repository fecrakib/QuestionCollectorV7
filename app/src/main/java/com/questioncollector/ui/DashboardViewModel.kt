package com.questioncollector.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DashboardState(
    val total: Int = 0,
    val new: Int = 0,
    val duplicates: Int = 0,
    val pendingReview: Int = 0,
    val synced: Int = 0,
)

class DashboardViewModel : ViewModel() {
    // Phase 4 replaces these zeros with a Flow from the Room repository.
    private val _state = MutableStateFlow(DashboardState())
    val state = _state.asStateFlow()
}
