package com.questioncollector.extraction

import java.security.MessageDigest
import java.text.Normalizer

data class Question(
    val number: String, val subject: String, val text: String,
    val options: List<String>, val answer: String?, val explanation: String, val exam: String,
)

object Extractor {
    private const val LABELS = "কখগঘঙ"
    private val number = Regex("[0-9০-৯]{1,3}")
    private val answerLine = Regex("সঠিক উত্তর\\s*[:ঃ]?\\s*([কখগঘঙ])")

    /** The app bar reads: back button, exam title, notifications button. */
    fun examName(lines: List<String>): String? {
        val back = lines.indexOf("ফিরে যান")
        if (back < 0 || lines.drop(back + 2).take(2).none { it.startsWith("নোটিফিকেশন") }) return null
        return lines[back + 1].replace('\n', ' ')
    }

    private fun isLabel(line: String, i: Int) =
        i < LABELS.length && line.firstOrNull() == LABELS[i] &&
            (line.length == 1 || line[1] in " .)\n")

    private val SUBJECTS = setOf("বাংলা ভাষা ও ব্যাকরণ", "বাংলা সাহিত্য", "English Grammar",
        "English Literature", "গাণিতিক যুক্তি", "মানসিক দক্ষতা", "আন্তর্জাতিক বিষয়াবলি",
        "সাধারণ বিজ্ঞান", "বাংলাদেশ বিষয়াবলি", "কম্পিউটার ও তথ্যপ্রযুক্তি",
        "ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা")

    fun parse(raw: List<String>, exam: String, manual: Boolean = false): List<Question> {
        // Split only option and answer nodes, so multi-line questions stay whole.
        val lines = raw.flatMap { node ->
            val t = node.trim()
            if (LABELS.indices.any { isLabel(t, it) }) t.split('\n').map { it.trim() } else listOf(t)
        }.filter { it.isNotEmpty() }
        // Exam mode has no subject on the card, only in the filter at the top.
        val filter = if ("Finish Exam" in lines) lines.firstOrNull { it in SUBJECTS }.orEmpty() else ""
        return lines.indices.filter { isLabel(lines[it], 0) }
            .mapNotNull { parseAt(lines, it, exam, filter, manual) }
    }

    private fun parseAt(lines: List<String>, start: Int, exam: String, filter: String, manual: Boolean): Question? {
        val options = mutableListOf<String>()
        var i = start
        while (i < lines.size && isLabel(lines[i], options.size)) {
            var value = lines[i].drop(1).trimStart(' ', '.', ')')
            if (value.isEmpty()) value = lines.getOrNull(++i) ?: return null
            options += value
            i++
        }
        // Four options count only if something after them proves a fifth is not off screen.
        val next = lines.getOrNull(i).orEmpty()
        val closed = listOf("ব্যাখ্যা", "চিহ্নিত", "সঠিক উত্তর").any { it in next } || number.matches(next)
        if (options.size < 4 || (!manual && options.size < 5 && !closed)) return null

        val numberAt = (start - 2 downTo maxOf(0, start - 7))
            .firstOrNull { number.matches(lines[it]) }
        if (numberAt == null && (!manual || start < 1)) return null
        val text = lines[start - 1]
        if (text == "পড়া হয়েছে" || text == "হয়েছে") return null
        val subject = lines.subList(numberAt?.plus(1) ?: maxOf(0, start - 4), start - 1).firstOrNull { it in SUBJECTS } ?: filter

        val tail = lines.drop(i).takeWhile { !number.matches(it) && !isLabel(it, 0) }.joinToString("\n")
        val match = answerLine.find(tail)
        val explanation = match?.let { tail.substring(it.range.last + 1).trim() }.orEmpty()
        val answer = match?.let { "ABCDE"[LABELS.indexOf(it.groupValues[1])].toString() }
        return Question(numberAt?.let { lines[it] } ?: "0", subject, text, options, answer, explanation, exam)
    }

    private fun normalize(s: String) = Normalizer.normalize(s, Normalizer.Form.NFC)
        .lowercase().replace(Regex("[\\s'\"‘’“”?,:;।\u200C\u200D]"), "")

    /** Option order is ignored, so a shuffled repeat still matches. */
    fun fingerprint(q: Question): String {
        val key = normalize(q.text) + "|" + q.options.map(::normalize).sorted().joinToString("|")
        return MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }
}
