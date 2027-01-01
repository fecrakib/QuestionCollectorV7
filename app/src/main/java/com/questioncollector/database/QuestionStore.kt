package com.questioncollector.database

import android.content.Context
import android.util.AtomicFile
import com.questioncollector.extraction.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One JSON file keyed by fingerprint. Used from the main thread only. */
object QuestionStore {
    private val items = LinkedHashMap<String, JSONObject>()
    private var file: AtomicFile? = null
    private val _count = MutableStateFlow(0)
    val count = _count.asStateFlow()
    private val _version = MutableStateFlow(0)
    val version = _version.asStateFlow()

    fun newestFirst(): List<String> = items.values.reversed().map {
        JSONObject(it.toString()).apply { remove("synced") }.toString(2)
    }

    fun load(context: Context) {
        if (file != null) return
        val target = File(context.filesDir, "questions.json")
        val atomic = AtomicFile(target)
        if (target.exists() || File(target.path + ".bak").exists()) {
            val saved = JSONObject(String(atomic.readFully())).getJSONArray("questions")
            for (i in 0 until saved.length()) saved.getJSONObject(i).let { items[it.getString("hash")] = it }
        }
        file = atomic
        _count.value = items.size
        _version.value++
    }

    fun add(found: List<Question>): Boolean {
        var changed = false
        for (q in found) {
            val hash = Extractor.fingerprint(q)
            val old = items[hash]
            if (old == null) {
                val options = JSONObject()
                q.options.forEachIndexed { i, value -> options.put("ABCDE"[i].toString(), value) }
                items[hash] = JSONObject().put("hash", hash).put("number", numberOf(q)).put("question", q.text)
                    .put("options", options).put("correct_answer", q.answer ?: "")
                    .put("explanation", q.explanation).put("subject", q.subject)
                    .put("exams", JSONArray().apply { if (q.exam.isNotEmpty()) put(q.exam) })
                changed = true
                continue
            }
            // Answer letters belong to the saved option order, so copy only when the order matches.
            val saved = old.getJSONObject("options")
            val sameOrder = q.options.indices.all { saved.optString("ABCDE"[it].toString()) == q.options[it] }
            if (sameOrder && q.answer != null && q.explanation.length > old.getString("explanation").length) {
                old.put("explanation", q.explanation); changed = true
            }
            if (sameOrder && q.answer != null && old.getString("correct_answer").isEmpty()) {
                old.put("correct_answer", q.answer); changed = true
            }
            if (old.getString("subject").isEmpty() && q.subject.isNotEmpty()) {
                old.put("subject", q.subject); changed = true
            }
            if (old.optInt("number") == 0 && numberOf(q) != 0) { old.put("number", numberOf(q)); changed = true }
            val exams = old.getJSONArray("exams")
            if (q.exam.isNotEmpty() && (0 until exams.length()).none { exams.getString(it) == q.exam }) {
                exams.put(q.exam); changed = true
            }
        }
        // Any change makes the item pending again.
        if (changed) {
            found.forEach { items[Extractor.fingerprint(it)]?.put("synced", false) }
            save()
        }
        _count.value = items.size
        if (changed) _version.value++
        return changed
    }

    private fun numberOf(q: Question) =
        q.number.map { Character.digit(it, 10) }.joinToString("").toInt()

    fun resendAll() = items.values.forEach { it.put("synced", false) }

    fun pending(limit: Int): Map<String, String> = items.entries
        .filter { !it.value.optBoolean("synced") }.take(limit)
        .associate { it.key to it.value.toString() }

    fun markSynced(sent: Map<String, String>) {
        sent.forEach { (hash, text) ->
            items[hash]?.takeIf { it.toString() == text }?.put("synced", true)
        }
        save()
    }

    fun subjectZip(out: java.io.OutputStream) = java.util.zip.ZipOutputStream(out).use { zip ->
        items.values.groupBy { it.getString("subject").ifEmpty { "অজানা বিষয়" } }.forEach { (subject, list) ->
            zip.putNextEntry(java.util.zip.ZipEntry(subject.replace('/', '-') + ".json"))
            val body = JSONObject().put("subject", subject).put("questions", JSONArray(list))
            zip.write(body.toString(2).toByteArray())
            zip.closeEntry()
        }
    }

    private fun save() {
        val target = file ?: return
        val out = target.startWrite()
        try {
            out.write(json().toByteArray())
            target.finishWrite(out)
        } catch (e: java.io.IOException) {
            target.failWrite(out)
        }
    }

    fun json(): String = JSONObject().put("questions", JSONArray(items.values)).toString(2)

    fun csv(): String {
        fun row(cells: List<String>) =
            cells.joinToString(",") { "\"" + it.replace("\"", "\"\"") + "\"" }
        val header = listOf("Question", "Option A", "Option B", "Option C", "Option D", "Option E",
            "Correct Answer", "Explanation", "Subject", "Exams", "Hash")
        val rows = items.values.map { q ->
            val options = q.getJSONObject("options")
            val exams = q.getJSONArray("exams")
            listOf(q.getString("question")) + "ABCDE".map { options.optString(it.toString()) } +
                listOf(q.getString("correct_answer"), q.getString("explanation"), q.getString("subject"),
                    (0 until exams.length()).joinToString("; ") { exams.getString(it) }, q.getString("hash"))
        }
        return (listOf(header) + rows).joinToString("\r\n", transform = ::row)
    }
}
