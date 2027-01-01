package com.questioncollector.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.Toast
import com.questioncollector.database.QuestionStore
import com.questioncollector.extraction.Extractor
import com.questioncollector.workers.SyncWorker
import kotlinx.coroutines.*

class ScreenTextAccessibilityService : AccessibilityService() {
    private val examPrefs by lazy { getSharedPreferences("exam", MODE_PRIVATE) }
    private var exam: String
        get() = examPrefs.getString("name", "").orEmpty()
        set(value) = examPrefs.edit().putString("name", value).apply()
    private val shown = mutableSetOf<String>()
    private var button: Button? = null
    private var scope: CoroutineScope? = null

    override fun onServiceConnected() {
        QuestionStore.load(this)
        Session.setConnected(this, true)
        scope = MainScope().also { s ->
            s.launch {
                Session.state.collect {
                    if (it.status == Status.IDLE) shown.clear()
                    if (it.status == Status.RUNNING) showButton() else hideButton()
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (Session.state.value.status == Status.RUNNING) collect(manual = false)
    }

    /** The button may briefly be the active window, so look through all windows. */
    private fun sourceRoot(): AccessibilityNodeInfo? {
        val allowed = Allowlist.get(this)
        return (listOfNotNull(rootInActiveWindow) + windows.mapNotNull { it.root })
            .firstOrNull { it.packageName?.toString() in allowed }
    }

    private fun collect(manual: Boolean) {
        val lines = sourceRoot()?.let(::readScreen)
        if (lines.isNullOrEmpty()) {
            if (manual) toast("প্রশ্নের অ্যাপের লেখা পড়া গেল না")
            return
        }
        Session.capture(this, lines)
        Extractor.examName(lines)?.let { exam = it }
        val found = Extractor.parse(lines, exam, manual)
        if (QuestionStore.add(found)) SyncWorker.enqueue(this)
        if (manual) {
            toast(if (found.isEmpty()) "সেভ হয়নি: প্রশ্ন ও সব অপশন একসাথে স্ক্রিনে আনুন"
            else found.joinToString("\n") {
                "✓ প্রশ্ন ${it.number}: ${it.options.size}টি অপশন" +
                    if (it.explanation.isEmpty()) ", ব্যাখ্যা ছাড়া" else ", ব্যাখ্যাসহ"
            } + "\nপরীক্ষা: ${exam.ifEmpty { "পাওয়া যায়নি" }}")
        } else {
            for (q in found) if (shown.add(Extractor.fingerprint(q))) toast("প্রশ্ন ${q.number} সেভ হয়েছে")
        }
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun showButton() {
        if (button != null) return
        val manager = getSystemService(WindowManager::class.java)
        val size = (56 * resources.displayMetrics.density).toInt()
        val place = WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        place.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        val view = Button(this).apply {
            text = "+"
            textSize = 24f
            contentDescription = "প্রশ্ন সেভ করুন"
            setOnClickListener { collect(manual = true) }
        }
        var downY = 0f
        var startY = 0
        var dragged = false
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        view.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downY = e.rawY; startY = place.y; dragged = false }
                MotionEvent.ACTION_MOVE -> {
                    val moved = e.rawY - downY
                    if (dragged || kotlin.math.abs(moved) > slop) {
                        dragged = true
                        place.y = startY + moved.toInt()
                        manager.updateViewLayout(v, place)
                    }
                }
                MotionEvent.ACTION_UP -> if (!dragged) v.performClick()
            }
            true
        }
        manager.addView(view, place)
        button = view
    }

    private fun hideButton() {
        button?.let { getSystemService(WindowManager::class.java).removeView(it) }
        button = null
    }

    /** Returns null (discard the screen) on a password field or a tree too large to check fully. */
    private fun readScreen(root: AccessibilityNodeInfo): List<String>? {
        val lines = mutableListOf<String>()
        val pending = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
        var visited = 0
        while (pending.isNotEmpty()) {
            val node = pending.removeLast()
            if (++visited > 2000 || node.isPassword) return null
            if (node.isVisibleToUser && !node.isEditable) {
                val text = (node.text ?: node.contentDescription)?.toString()?.trim()
                if (!text.isNullOrEmpty()) lines += text
            }
            for (i in node.childCount - 1 downTo 0) node.getChild(i)?.let(pending::add)
        }
        return lines
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        scope?.cancel()
        hideButton()
        Session.setConnected(this, false)
        return super.onUnbind(intent)
    }
}
