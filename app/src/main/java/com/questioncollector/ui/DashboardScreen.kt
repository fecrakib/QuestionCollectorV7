package com.questioncollector.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun DashboardRoute(viewModel: DashboardViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val total by com.questioncollector.database.QuestionStore.count.collectAsStateWithLifecycle()
    DashboardScreen(state.copy(total = total))
}

@Composable
fun DashboardScreen(state: DashboardState) {
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState()).padding(24.dp)
        ) {
            Text("Question Collector", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(32.dp))
            Text("${state.total}", style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary)
            Text("Total questions")
            Spacer(Modifier.height(24.dp))
            JsonBox()
            Spacer(Modifier.height(32.dp))
            CollectionControls()
            ExportButtons()
        }
    }
}

