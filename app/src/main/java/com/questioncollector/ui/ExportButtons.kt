package com.questioncollector.ui

import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import com.questioncollector.sheets.SheetsClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.questioncollector.database.QuestionStore

@Composable
fun ExportButtons() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun write(uri: Uri?, content: String) {
        if (uri != null) context.contentResolver.openOutputStream(uri, "wt")
            ?.use { it.write(content.toByteArray()) }
    }
    val json = rememberLauncherForActivityResult(CreateDocument("application/json")) {
        write(it, QuestionStore.json())
    }
    val csv = rememberLauncherForActivityResult(CreateDocument("text/csv")) {
        write(it, QuestionStore.csv())
    }
    val zip = rememberLauncherForActivityResult(CreateDocument("application/zip")) { uri ->
        if (uri != null) context.contentResolver.openOutputStream(uri, "wt")
            ?.use { QuestionStore.subjectZip(it) }
    }
    OutlinedButton({ zip.launch("subjects.zip") }) { Text("Export JSON by subject") }
    var url by remember { mutableStateOf(SheetsClient.settings(context).first) }
    var token by remember { mutableStateOf(SheetsClient.settings(context).second) }
    OutlinedTextField(url, { url = it }, label = { Text("Apps Script web app URL") }, singleLine = true)
    OutlinedTextField(token, { token = it }, label = { Text("Secret token") }, singleLine = true)
    OutlinedButton({
        SheetsClient.save(context, url, token)
        scope.launch {
            QuestionStore.load(context)
            QuestionStore.resendAll()
            val error = SheetsClient.syncAll(context.applicationContext)
            val message = error ?: "Sheet-এ ${QuestionStore.count.value}টি প্রশ্ন পাঠানো হয়েছে"
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }) { Text("Save and sync") }
    OutlinedButton({ json.launch("questions.json") }) { Text("Export JSON") }
    OutlinedButton({ csv.launch("questions.csv") }) { Text("Export CSV for Google Sheets") }
}
