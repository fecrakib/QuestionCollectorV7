package com.questioncollector.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.questioncollector.accessibility.*

@Composable
fun CollectionControls() {
    val context = LocalContext.current
    val session by Session.state.collectAsStateWithLifecycle()
    var allowed by remember { mutableStateOf(Allowlist.get(context)) }
    var choosing by remember { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (Session.canNotify(context)) Session.start(context) else blocked = true
    }

    if (!session.connected) {
        Text("To collect, turn on Question Collector in Accessibility settings. " +
            "During a session it reads visible text only in apps you choose. " +
            "Extracted questions are saved on this phone and sent to the Google Sheet you set up.")
        OutlinedButton({ context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
            Text("Open Accessibility settings")
        }
    }
    OutlinedButton({ choosing = true }, enabled = session.status == Status.IDLE) {
        Text("Choose source apps (${allowed.size})")
    }
    if (session.status == Status.IDLE) {
        Button(
            onClick = {
                blocked = false
                if (Session.canNotify(context)) Session.start(context)
                else if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else blocked = true
            },
            enabled = session.connected && allowed.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Start collection") }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button({ Session.togglePause(context) }) {
                Text(if (session.status == Status.PAUSED) "Resume" else "Pause")
            }
            OutlinedButton({ Session.stop(context) }) { Text("Stop") }
        }
    }
    if (blocked) Text("Allow notifications for this app in system settings, then start again.")
    if (session.preview.isNotEmpty()) {
        Text("Last screen read", style = MaterialTheme.typography.titleMedium)
        session.preview.take(30).forEach { Text(it) }
    }

    if (choosing) {
        val apps = remember {
            val pm = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .filter { it.first != context.packageName }
                .distinctBy { it.first }
                .sortedBy { it.second.lowercase() }
        }
        AlertDialog(
            onDismissRequest = { choosing = false },
            confirmButton = { TextButton({ choosing = false }) { Text("Done") } },
            title = { Text("Choose only apps you may extract from") },
            text = {
                LazyColumn {
                    items(apps, key = { it.first }) { (id, name) ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(value = id in allowed) { on ->
                                    allowed = if (on) allowed + id else allowed - id
                                    Allowlist.set(context, allowed)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = id in allowed, onCheckedChange = null)
                            Spacer(Modifier.width(12.dp))
                            Text(name)
                        }
                    }
                }
            },
        )
    }
}
