package com.questioncollector.sheets

import android.content.Context
import com.questioncollector.database.QuestionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SheetsClient {
    private fun prefs(c: Context) = c.getSharedPreferences("sheets", Context.MODE_PRIVATE)

    fun settings(c: Context) =
        prefs(c).getString("url", "").orEmpty() to prefs(c).getString("token", "").orEmpty()

    fun save(c: Context, url: String, token: String) =
        prefs(c).edit().putString("url", url.trim()).putString("token", token.trim()).apply()

    /** Sends everything pending. Returns null on success, otherwise what went wrong. */
    suspend fun syncAll(context: Context): String? = withContext(Dispatchers.Main) {
        QuestionStore.load(context)
        val (url, token) = settings(context)
        if (!url.startsWith("https://script.google.com/")) return@withContext "URL ঠিক নয়"
        while (true) {
            val batch = QuestionStore.pending(50)
            if (batch.isEmpty()) break
            val error = withContext(Dispatchers.IO) { upload(url, token, batch.values) }
            if (error != null) return@withContext error
            QuestionStore.markSynced(batch)
        }
        null
    }

    private fun upload(url: String, token: String, items: Collection<String>): String? = try {
        val body = JSONObject().put("token", token)
            .put("questions", JSONArray(items.map { JSONObject(it) }))
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 20_000
        connection.readTimeout = 60_000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = connection.responseCode
        val text = if (code == 200) connection.inputStream.bufferedReader().use { it.readText() } else ""
        when {
            code != 200 -> "সার্ভার কোড $code"
            !text.startsWith("{") -> "স্ক্রিপ্টের ত্রুটি বা Access: Anyone দেওয়া নেই"
            JSONObject(text).getBoolean("ok") -> null
            else -> "টোকেন মিলছে না"
        }
    } catch (e: Exception) {
        "সংযোগ ব্যর্থ: ${e.message}"
    }
}
