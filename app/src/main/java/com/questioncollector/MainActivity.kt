package com.questioncollector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.questioncollector.ui.AppTheme
import com.questioncollector.ui.DashboardRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.questioncollector.database.QuestionStore.load(this)
        setContent { AppTheme { DashboardRoute() } }
    }
}
