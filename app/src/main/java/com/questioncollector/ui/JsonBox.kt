package com.questioncollector.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.questioncollector.database.QuestionStore

@Composable
fun JsonBox() {
    val context = LocalContext.current
    val version by QuestionStore.version.collectAsStateWithLifecycle()
    var exam by remember { mutableStateOf("") }
    LifecycleResumeEffect(Unit) {
        exam = context.getSharedPreferences("exam", Context.MODE_PRIVATE)
            .getString("name", "").orEmpty()
        onPauseOrDispose {}
    }
    val entries = remember(version) { QuestionStore.newestFirst() }

    Text("শেষ পাওয়া পরীক্ষার নাম: ${exam.ifEmpty { "নেই" }}")
    Spacer(Modifier.height(8.dp))
    Text("JSON ডাটা (নতুনগুলো উপরে)", style = MaterialTheme.typography.titleMedium)
    OutlinedCard(
        Modifier.fillMaxWidth().height(320.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
    ) {
        SelectionContainer {
            LazyColumn(Modifier.fillMaxSize().padding(12.dp)) {
                items(entries) {
                    Text(it, fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}
