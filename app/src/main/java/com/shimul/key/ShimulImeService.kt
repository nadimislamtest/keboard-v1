package com.shimul.key

import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import android.widget.LinearLayout
import java.util.Locale
import org.json.JSONArray

class ShimulImeService : InputMethodService() {
    private var bangla = false
    private var shift = false
    private var symbols = false
    private var composing = ""
    private var clipboardOpen = false
    private var toolsOpen = false
    private var resizeOpen = false
    private var floatingPreview = false
    private var recognizer: SpeechRecognizer? = null
    private var voiceAttempt = 0
    private var voiceRetry = 0
    private var voiceActive = false
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var clipboard: ClipboardManager
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { captureClipboard() }
    private var bg = 0xFF090D17.toInt()
    private var key = 0xFF202A3D.toInt()
    private val muted = 0xFF35415A.toInt()
    private var accent = 0xFF8068F7.toInt()
    private var keyHeight = 42
    private var suggestionRow: LinearLayout? = null
    private var tone: ToneGenerator? = null

    override fun onCreate() { super.onCreate(); clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager }
    override fun onCreateInputView(): View { captureClipboard(); return buildKeyboard() }
    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        composing = ""
        bangla = prefs().getBoolean("default_bangla", false)
        val capsEnabled = prefs().getBoolean("auto_caps", true)
        val caps = ((attribute?.inputType ?: 0) and EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0
        shift = capsEnabled && caps
        try { clipboard.addPrimaryClipChangedListener(clipListener) } catch (_: Exception) {}
    }
    override fun onFinishInput() {
        super.onFinishInput(); stopVoice()
        try { clipboard.removePrimaryClipChangedListener(clipListener) } catch (_: Exception) {}
        composing = ""
    }
    override fun onDestroy() { stopVoice(); try { tone?.release() } catch (_: Exception) {}; super.onDestroy() }

    private fun prefs() = getSharedPreferences(P, 0)
    private fun buildKeyboard(): View {
        keyHeight = prefs().getInt("key_height", 48).coerceIn(40, 64)
        val rowHeight = keyHeight + 5
        val dark = prefs().getBoolean("dark", true)
        bg = if (dark) 0xFF000000.toInt() else 0xFFF0F1F6.toInt()
        key = if (dark) 0xFF303134.toInt() else 0xFFDDE1EB.toInt()
        accent = when (prefs().getString("accent", "violet")) {
            "blue" -> 0xFF3478F6.toInt()
            "teal" -> 0xFF00A896.toInt()
            "pink" -> 0xFFE05A91.toInt()
            else -> 0xFF8068F7.toInt()
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(4), dp(3), dp(27))
            setBackgroundColor(bg)
            layoutParams = ViewGroup.LayoutParams(-1, dp(80 + rowHeight * 5))
            isFocusable = false
        }

        // Gboard-style suggestion / tools strip
        val strip = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        strip.addView(keyButton("▦", key, { toolsOpen = !toolsOpen; clipboardOpen = false; resizeOpen = false; refresh() }, 36),
            LinearLayout.LayoutParams(dp(42), dp(38)).apply { setMargins(dp(2), 0, dp(3), dp(3)) })
        suggestionRow = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        strip.addView(suggestionRow, LinearLayout.LayoutParams(0, dp(38), 1f))
        strip.addView(keyButton("🎙", key, { startVoice() }, 36),
            LinearLayout.LayoutParams(dp(42), dp(38)).apply { setMargins(dp(3), 0, dp(2), dp(3)) })
        root.addView(strip, LinearLayout.LayoutParams(-1, dp(41)))
        updateSuggestions()

        if (clipboardOpen) {
            root.addView(buildClipboardPanel(), LinearLayout.LayoutParams(-1, 0, 1f))
            return root
        }
        if (toolsOpen) {
            root.addView(buildToolsPanel(), LinearLayout.LayoutParams(-1, 0, 1f))
            return root
        }
        if (resizeOpen) {
            root.addView(buildResizePanel(), LinearLayout.LayoutParams(-1, 0, 1f))
            return root
        }

        // Number row, matching the Gboard layout
        val numbers = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        "1234567890".forEach { ch ->
            numbers.addView(keyButton(ch.toString(), key, { typeKey(ch.toString()) }, rowHeight),
                LinearLayout.LayoutParams(0, dp(rowHeight - 2), 1f).apply { setMargins(dp(2), dp(1), dp(2), dp(2)) })
        }
        root.addView(numbers, LinearLayout.LayoutParams(-1, dp(rowHeight)))

        val rows = if (symbols) listOf("1234567890", "@#$%&-+()", "*/:;!?'") else listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        rows.forEachIndexed { index, line ->
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
            if (index == 1 && !symbols) row.setPadding(dp(17), 0, dp(17), 0)
            if (index == 2 && !symbols) row.addView(keyButton("⇧", key, { shift = !shift; refresh() }, rowHeight),
                LinearLayout.LayoutParams(0, dp(rowHeight), 1.35f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
            line.forEach { ch ->
                val shown = if (shift) ch.uppercaseChar() else ch
                row.addView(keyButton(shown.toString(), key, { typeKey(shown.toString()) }, rowHeight),
                    LinearLayout.LayoutParams(0, dp(rowHeight), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
            }
            if (index == 2 && !symbols) row.addView(keyButton("⌫", key, { backspace() }, rowHeight).apply {
                setOnLongClickListener {
                    // Long press starts rapid, one-character deletion instead of clearing a whole word.
                    handler.removeCallbacks(backspaceRepeater)
                    handler.postDelayed(backspaceRepeater, 280)
                    true
                }
                setOnTouchListener { _, event ->
                    if (event.action == android.view.MotionEvent.ACTION_UP ||
                        event.action == android.view.MotionEvent.ACTION_CANCEL) {
                        handler.removeCallbacks(backspaceRepeater)
                    }
                    false
                }
            }, LinearLayout.LayoutParams(0, dp(rowHeight), 1.35f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
            root.addView(row, LinearLayout.LayoutParams(-1, dp(rowHeight)))
        }

        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        bottom.addView(keyButton(if (symbols) "ABC" else "?123", accent, { symbols = !symbols; refresh() }, rowHeight),
            LinearLayout.LayoutParams(0, dp(rowHeight), 1.25f).apply { setMargins(dp(2), 0, dp(2), 0) })
        bottom.addView(keyButton(",", key, { typeKey(",") }, rowHeight),
            LinearLayout.LayoutParams(0, dp(rowHeight), .65f).apply { setMargins(dp(2), 0, dp(2), 0) })
        bottom.addView(keyButton("🌐", key, {
            if (composing.isNotEmpty()) {
                currentInputConnection?.finishComposingText()
                composing = ""
            }
            bangla = !bangla
            refresh()
        }, rowHeight),
            LinearLayout.LayoutParams(0, dp(rowHeight), .65f).apply { setMargins(dp(1), 0, dp(1), 0) })
        bottom.addView(keyButton(if (bangla) "বাংলা · space" else "English · space", key, { typeKey(" ") }, rowHeight),
            LinearLayout.LayoutParams(0, dp(rowHeight), 3.25f).apply { setMargins(dp(2), 0, dp(2), 0) })
        bottom.addView(keyButton(".", key, { typeKey(".") }, rowHeight),
            LinearLayout.LayoutParams(0, dp(rowHeight), .65f).apply { setMargins(dp(1), 0, dp(1), 0) })
        bottom.addView(keyButton("↵", accent, {
            val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) currentInputConnection?.performEditorAction(action)
            else currentInputConnection?.commitText("\n", 1)
        }, rowHeight), LinearLayout.LayoutParams(0, dp(rowHeight), 1.05f).apply { setMargins(dp(2), 0, dp(2), 0) })
        root.addView(bottom, LinearLayout.LayoutParams(-1, dp(rowHeight)))
        // Reserve a separate lane for Android IME navigation controls.
        root.addView(View(this), LinearLayout.LayoutParams(-1, dp(22)))
        return root
    }

    private fun buildToolsPanel(): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(5), dp(5), dp(5), dp(3)) }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        top.addView(keyButton("✕", key, { toolsOpen = false; refresh() }, 34), LinearLayout.LayoutParams(0, dp(36), 1f))
        top.addView(keyButton("GIF", key, { showEmoji() }, 34), LinearLayout.LayoutParams(0, dp(36), 1f))
        top.addView(keyButton("🎨", key, { launchSettings() }, 34), LinearLayout.LayoutParams(0, dp(36), 1f))
        top.addView(keyButton("▤", key, { toolsOpen = false; clipboardOpen = true; refresh() }, 34), LinearLayout.LayoutParams(0, dp(36), 1f))
        top.addView(keyButton("🎙", key, { startVoice() }, 34), LinearLayout.LayoutParams(0, dp(36), 1f))
        box.addView(top)
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        fun toolRow(a: String, aa: () -> Unit, b: String, bb: () -> Unit) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            row.addView(keyButton(a, key, aa, 48), LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            row.addView(keyButton(b, key, bb, 48), LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            grid.addView(row)
        }
        toolRow("☻  Emoji", { showEmoji() }, "▤  Clipboard", { toolsOpen = false; clipboardOpen = true; refresh() })
        toolRow("↕  Resize", { toolsOpen = false; resizeOpen = true; refresh() }, "⚙  Settings", { launchSettings() })
        toolRow(if (prefs().getBoolean("dark", true)) "☼  Light theme" else "☾  Dark theme",
            { prefs().edit().putBoolean("dark", !prefs().getBoolean("dark", true)).apply(); refresh() },
            "🌐  Language", { bangla = !bangla; refresh() })
        box.addView(grid)
        return box
    }

    private fun buildResizePanel(): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(12), dp(8), dp(12), dp(8)) }
        box.addView(keyButton("✕  Close resize", key, { resizeOpen = false; refresh() }, 36),
            LinearLayout.LayoutParams(-1, dp(38)).apply { setMargins(0, 0, 0, dp(8)) })
        box.addView(keyButton("Keyboard height: " + keyHeight + " dp", muted, {}, 38),
            LinearLayout.LayoutParams(-1, dp(40)))
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        row.addView(keyButton("−", key, { keyHeight = (keyHeight - 2).coerceAtLeast(40); prefs().edit().putInt("key_height", keyHeight).apply(); refresh() }, 48),
            LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
        row.addView(keyButton("+", accent, { keyHeight = (keyHeight + 2).coerceAtMost(64); prefs().edit().putInt("key_height", keyHeight).apply(); refresh() }, 48),
            LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
        box.addView(row, LinearLayout.LayoutParams(-1, dp(60)))
        box.addView(keyButton("Done", accent, { resizeOpen = false; refresh() }, 42),
            LinearLayout.LayoutParams(-1, dp(46)).apply { setMargins(0, dp(6), 0, 0) })
        return box
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun keyButton(label: String, color: Int, action: () -> Unit, h: Int): TextView = TextView(this).apply {
        text = label; setTextColor(Color.WHITE); textSize = when { label == "space" -> 14f; label.length > 2 -> 11f; else -> 18f }
        gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
        background = GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(7).toFloat()
            val darkTheme = prefs().getBoolean("dark", true)
            setStroke(dp(1), if (darkTheme) 0xFF50596B.toInt() else 0xFFB7C0D0.toInt())
        }
        setPadding(dp(1), 0, dp(1), 0); minWidth = 0; minimumWidth = 0; isClickable = true; isFocusable = false
        setOnClickListener { feedback(); action() }
    }
    private fun refresh() { setInputView(buildKeyboard()) }
    private fun feedback() {
        if (prefs().getBoolean("haptic", true)) try {
            (getSystemService(VIBRATOR_SERVICE) as Vibrator).vibrate(VibrationEffect.createOneShot(10, 35))
        } catch (_: Exception) {}
        if (prefs().getBoolean("sound", false)) try {
            if (tone == null) tone = ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 18)
        } catch (_: Exception) {}
    }
    private fun typeKey(v: String) {
        val ic = currentInputConnection ?: return
        if (v == " ") {
            if (composing.isNotEmpty()) {
                if (bangla && prefs().getBoolean("phonetic", true)) ic.setComposingText(Phonetic.convert(composing, prefs().getBoolean("phonetic_case_sensitive", true)), 1)
                else if (!bangla && prefs().getBoolean("autocorrect", true)) ic.setComposingText(Lexicon.correct(composing, prefs()), 1)
                else ic.setComposingText(composing, 1)
                ic.finishComposingText(); composing = ""
            }
            ic.commitText(" ", 1); updateSuggestions(); return
        }
        if (v.length == 1 && v[0].isLetter()) {
            composing += if (bangla || shift) v else v.lowercase(Locale.ROOT)
            val liveText = if (bangla && prefs().getBoolean("phonetic", true)) Phonetic.convert(composing, prefs().getBoolean("phonetic_case_sensitive", true)) else composing
            ic.setComposingText(liveText, 1)
            if (shift) { shift = false }
            updateSuggestions(); return
        }
        if (composing.isNotEmpty()) { ic.finishComposingText(); composing = "" }
        ic.commitText(v, 1)
        if (prefs().getBoolean("auto_caps", true) && v in listOf(".", "!", "?", "\n")) shift = true
        updateSuggestions()
    }
    private val backspaceRepeater = object : Runnable {
        override fun run() {
            backspace()
            handler.postDelayed(this, 48)
        }
    }

    private fun backspace() {
        val ic = currentInputConnection ?: return
        if (composing.isNotEmpty()) {
            composing = composing.dropLast(1)
            if (composing.isEmpty()) ic.setComposingText("", 0) else {
                val liveText = if (bangla && prefs().getBoolean("phonetic", true)) Phonetic.convert(composing, prefs().getBoolean("phonetic_case_sensitive", true)) else composing
                ic.setComposingText(liveText, 1)
            }
        } else ic.deleteSurroundingText(1, 0)
        updateSuggestions()
    }
    private fun updateSuggestions() {
        val row = suggestionRow ?: return; row.removeAllViews()
        if (!prefs().getBoolean("prediction", true)) { row.visibility = View.GONE; return }
        val before = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        val previous = before.trimEnd().split(Regex("\\s+")).lastOrNull().orEmpty()
        val words = if (bangla && composing.isNotBlank()) listOf(Phonetic.convert(composing, prefs().getBoolean("phonetic_case_sensitive", true)), composing)
            else Lexicon.suggest(composing, prefs(), previous)
        if (words.isEmpty()) { row.visibility = View.GONE; return }
        row.visibility = View.VISIBLE
        words.distinct().take(3).forEach { word ->
            val suggestion = keyButton(word, muted, {
                currentInputConnection?.commitText(word, 1)
                currentInputConnection?.finishComposingText(); composing = ""; updateSuggestions()
            }, 34).apply {
                textSize = 14f
                typeface = Typeface.DEFAULT
                maxLines = 1
                isSingleLine = true
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(5), 0, dp(5), 0)
            }
            row.addView(suggestion, LinearLayout.LayoutParams(0, dp(34), 1f).apply { setMargins(dp(2), 0, dp(2), dp(2)) })
        }
    }
    private fun buildClipboardPanel(): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(4, 5, 4, 5) }
        box.addView(keyButton("Clipboard history  •  tap an item to paste  •  ✕ close", accent, { clipboardOpen = false; refresh() }, 38))
        val stored = try { JSONArray(prefs().getString("clip_history", "[]")) } catch (_: Exception) { JSONArray() }
        val items = (0 until stored.length()).map { stored.optString(it) }.take(12)
        if (items.isEmpty()) box.addView(keyButton("No copied text yet", key, {}, 40))
        items.forEach { item ->
            box.addView(keyButton(item.take(70), key, { currentInputConnection?.commitText(item, 1); clipboardOpen = false; refresh() }, 42),
                LinearLayout.LayoutParams(-1, 42).apply { setMargins(1, 2, 1, 2) })
        }
        return box
    }
    private fun captureClipboard() {
        try {
            val clip = clipboard.primaryClip ?: return
            if (clip.itemCount == 0) return
            val value = clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty()
            if (value.isBlank() || value.length > 4000) return
            val old = try { JSONArray(prefs().getString("clip_history", "[]")) } catch (_: Exception) { JSONArray() }
            val next = JSONArray(); next.put(value)
            for (i in 0 until old.length()) {
                val item = old.optString(i)
                if (item != value && item.isNotBlank() && next.length() < 20) next.put(item)
            }
            prefs().edit().putString("clip_history", next.toString()).apply()
        } catch (_: Exception) {}
    }
    private fun showEmoji() { currentInputConnection?.commitText("😀 😍 🥰 😂 😊 ❤️ 👍 🙏 😎 🔥", 1) }
    private fun launchSettings() { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

    private fun startVoice() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        stopVoice(); voiceRetry = 0; voiceActive = true
        val language = prefs().getString("voice_language", if (bangla) "bn-BD" else "en-US") ?: "en-US"
        startVoiceAttempt(language, useGoogle = true)
    }
    private fun startVoiceAttempt(language: String, useGoogle: Boolean) {
        if (!voiceActive) return
        try {
            try { recognizer?.destroy() } catch (_: Exception) {}
            recognizer = if (useGoogle) {
                val google = ComponentName("com.google.android.googlequicksearchbox", "com.google.android.voicesearch.serviceapi.GoogleRecognitionService")
                try { SpeechRecognizer.createSpeechRecognizer(this, google) }
                catch (_: Exception) { SpeechRecognizer.createSpeechRecognizer(this) }
            } else SpeechRecognizer.createSpeechRecognizer(this)
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(r: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(b: Bundle?) {}
                override fun onEvent(t: Int, b: Bundle?) {}
                override fun onError(error: Int) {
                    if (!voiceActive) return
                    if (voiceAttempt == 0) {
                        voiceAttempt = 1
                        handler.postDelayed({ startVoiceAttempt(language, false) }, 350)
                    } else if (voiceRetry < 1 && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        voiceRetry++
                        handler.postDelayed({ startVoiceAttempt(language, false) }, 600)
                    } else stopVoice()
                }
                override fun onResults(b: Bundle?) {
                    if (!voiceActive) return
                    val results = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val result = results.firstOrNull { it.isNotBlank() }
                    if (!result.isNullOrBlank()) currentInputConnection?.commitText(result.trim(), 1)
                    stopVoice()
                }
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 12000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 9000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1200L)
            }
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            if (voiceAttempt == 0) { voiceAttempt = 1; handler.postDelayed({ startVoiceAttempt(language, false) }, 350) }
            else stopVoice()
        }
    }
    private fun stopVoice() {
        voiceActive = false
        try { recognizer?.cancel(); recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
        handler.removeCallbacksAndMessages(null)
    }
    companion object { private const val P = "shimul_key" }
}
