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
        val rowHeight = keyHeight + 6
        val dark = prefs().getBoolean("dark", true)
        bg = if (dark) 0xFF090D17.toInt() else 0xFFF0F1F6.toInt()
        key = if (dark) 0xFF202A3D.toInt() else 0xFFDDE1EB.toInt()
        accent = when (prefs().getString("accent", "violet")) {
            "blue" -> 0xFF3478F6.toInt()
            "teal" -> 0xFF00A896.toInt()
            "pink" -> 0xFFE05A91.toInt()
            else -> 0xFF8068F7.toInt()
        }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(3), dp(3), dp(3), dp(4)); setBackgroundColor(bg); layoutParams = ViewGroup.LayoutParams(-1, dp(60 + rowHeight * 4)); isFocusable = false }
        val toolbar = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        listOf("☻", "🌐", "🎙", "▤", "⚙").forEachIndexed { i, icon ->
            toolbar.addView(keyButton(icon, if (i == 1 && bangla) accent else key, {
                when (i) {
                    0 -> showEmoji()
                    1 -> { bangla = !bangla; composing = ""; refresh() }
                    2 -> startVoice()
                    3 -> { clipboardOpen = !clipboardOpen; refresh() }
                    4 -> launchSettings()
                }
            }, 32), LinearLayout.LayoutParams(0, dp(32), 1f).apply { setMargins(dp(2), 0, dp(2), dp(3)) })
        }
        root.addView(toolbar, LinearLayout.LayoutParams(-1, dp(35)))
        if (clipboardOpen) { root.addView(buildClipboardPanel(), LinearLayout.LayoutParams(-1, 0, 1f)); return root }
        suggestionRow = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        root.addView(suggestionRow, LinearLayout.LayoutParams(-1, dp(25)))
        updateSuggestions()
        val rows = if (symbols) listOf("1234567890", "@#$%&-+()", "*/:;!?'") else listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        rows.forEachIndexed { index, line ->
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
            if (index == 1 && !symbols) row.setPadding(dp(12), 0, dp(12), 0)
            if (index == 2 && !symbols) row.addView(keyButton("⇧", key, { shift = !shift; refresh() }, 39), LinearLayout.LayoutParams(0, dp(rowHeight), 1.25f).apply { setMargins(dp(1), dp(2), dp(1), dp(2)) })
            line.forEach { ch ->
                val shown = if (shift) ch.uppercaseChar() else ch
                row.addView(keyButton(shown.toString(), key, { typeKey(shown.toString()) }, keyHeight),
                    LinearLayout.LayoutParams(0, dp(rowHeight), 1f).apply { setMargins(dp(1), dp(2), dp(1), dp(2)) })
            }
            if (index == 2 && !symbols) row.addView(keyButton("⌫", key, { backspace() }, 39), LinearLayout.LayoutParams(0, dp(39), 1.25f).apply { setMargins(dp(1), dp(2), dp(1), dp(2)) })
            root.addView(row, LinearLayout.LayoutParams(-1, dp(rowHeight)))
        }
        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        bottom.addView(keyButton(if (symbols) "ABC" else "?123", accent, { symbols = !symbols; refresh() }, keyHeight), LinearLayout.LayoutParams(0, dp(rowHeight), 1.35f))
        bottom.addView(keyButton(",", key, { typeKey(",") }, keyHeight), LinearLayout.LayoutParams(0, dp(rowHeight), .8f))
        bottom.addView(keyButton(if (bangla) "বাংলা" else "EN", key, { bangla = !bangla; composing = ""; refresh() }, keyHeight), LinearLayout.LayoutParams(0, dp(rowHeight), 1f))
        bottom.addView(keyButton("space", key, { typeKey(" ") }, keyHeight), LinearLayout.LayoutParams(0, dp(rowHeight), 3.6f))
        bottom.addView(keyButton(".", key, { typeKey(".") }, keyHeight), LinearLayout.LayoutParams(0, keyHeight, .8f))
        bottom.addView(keyButton("↵", accent, {
            val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) currentInputConnection?.performEditorAction(action)
            else currentInputConnection?.commitText("\n", 1)
        }, keyHeight), LinearLayout.LayoutParams(0, dp(rowHeight), 1.1f))
        root.addView(bottom, LinearLayout.LayoutParams(-1, dp(rowHeight)))
        return root
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun keyButton(label: String, color: Int, action: () -> Unit, h: Int): TextView = TextView(this).apply {
        text = label; setTextColor(Color.WHITE); textSize = when { label == "space" -> 14f; label.length > 2 -> 11f; else -> 18f }
        gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
        background = GradientDrawable().apply { setColor(color); cornerRadius = dp(7).toFloat() }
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
            composing += if (shift && !bangla) v else v.lowercase(Locale.ROOT)
            ic.setComposingText(composing, 1)
            if (shift) { shift = false }
            updateSuggestions(); return
        }
        if (composing.isNotEmpty()) { ic.finishComposingText(); composing = "" }
        ic.commitText(v, 1)
        if (prefs().getBoolean("auto_caps", true) && v in listOf(".", "!", "?", "\n")) shift = true
        updateSuggestions()
    }
    private fun backspace() {
        val ic = currentInputConnection ?: return
        if (composing.isNotEmpty()) {
            composing = composing.dropLast(1)
            if (composing.isEmpty()) ic.setComposingText("", 0) else ic.setComposingText(composing, 1)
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
            row.addView(keyButton(word, muted, {
                currentInputConnection?.setComposingText(word, 1)
                currentInputConnection?.finishComposingText(); composing = ""; updateSuggestions()
            }, 34), LinearLayout.LayoutParams(0, 34, 1f).apply { setMargins(3, 0, 3, 2) })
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
