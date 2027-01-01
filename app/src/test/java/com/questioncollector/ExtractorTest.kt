package com.questioncollector

import com.questioncollector.extraction.Extractor
import org.junit.Assert.assertEquals
import org.junit.Test

class ExtractorTest {
    private val head = listOf("১", "বাংলা ভাষা ও ব্যাকরণ", "পড়া হয়েছে", "এটি কোন ধরনের বাক্য?")
    private val four = listOf("ক", "দ্বিরুক্ত", "খ", "সরল", "গ", "মিশ্র", "ঘ", "যৌগিক")
    private val tail = listOf("ব্যাখ্যা লুকান", "সঠিক উত্তর: খ", "একটি কর্তা ও একটি ক্রিয়া।")

    @Test fun fourAndFiveOptions() {
        assertEquals(4, Extractor.parse(head + four + tail, "").single().options.size)
        val five = Extractor.parse(head + four + listOf("ঙ", "মৌলিক") + tail, "").single()
        assertEquals(5, five.options.size)
        assertEquals("B", five.answer)
    }

    @Test fun examModeWithAnswerOnTwoLines() {
        val screen = listOf("২", "কোনটি নজরুলের রচনা?") + four + listOf("ঙ", "সুচয়নী", "সঠিক উত্তর:", "গ", "ব্যাখ্যার লেখা")
        val q = Extractor.parse(screen, "").single()
        assertEquals("C", q.answer)
        assertEquals("ব্যাখ্যার লেখা", q.explanation)
    }

    @Test fun cutOffCardIsSkipped() = assertEquals(0, Extractor.parse(head + four, "").size)
}
