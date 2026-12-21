package com.shimul.key

import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.LinearLayout
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import java.util.Locale

class ShimulImeService : InputMethodService() {
    private var bangla = false
    private var shift = false
    private var symbols = false
    private var composing = ""
    private var defaultVoiceRetries = 0
    private var recognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val bg = 0xFF090D17.toInt()
    private val key = 0xFF202A3D.toInt()
    private val accent = 0xFF8068F7.toInt()
    private val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")

    override fun onCreateInputView(): View = buildKeyboard()
    override fun onStartInput(attribute: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute,restarting)
        composing=""
        bangla=getSharedPreferences("shimul_key",Context.MODE_PRIVATE).getBoolean("default_bangla",false)
    }
    override fun onFinishInput() { super.onFinishInput(); stopVoice() }

    private fun buildKeyboard(): View {
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(5,8,5,8); setBackgroundColor(bg) }
        val toolbar=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
        listOf("☺","🌐","🎙","📋","⚙").forEachIndexed { i,s ->
            toolbar.addView(labelButton(s, if(i==1 && bangla) accent else key) {
                when(i){ 0 -> showEmoji(); 1 -> { bangla=!bangla; refresh() }; 2 -> startVoice(); 3 -> pasteClipboard(); 4 -> launchSettings() }
            }, LinearLayout.LayoutParams(0,42,1f))
        }
        root.addView(toolbar)
        val top=if(symbols) listOf("1234567890","@#$%&-+()","*/:;!?'") else rows
        top.forEachIndexed { index,line ->
            val row=LinearLayout(this).apply { gravity=Gravity.CENTER; orientation=LinearLayout.HORIZONTAL }
            if(index==2 && !symbols) row.addView(labelButton("⇧",key){shift=!shift;refresh()},LinearLayout.LayoutParams(0,48,1.15f))
            line.forEach { ch ->
                val shown=if(shift) ch.uppercaseChar() else ch
                row.addView(labelButton(shown.toString(),key){ typeKey(shown.toString()) },LinearLayout.LayoutParams(0,48,1f).apply { setMargins(2,3,2,3) })
            }
            if(index==2 && !symbols) row.addView(labelButton("⌫",key){ backspace() },LinearLayout.LayoutParams(0,48,1.2f))
            root.addView(row)
        }
        val bottom=LinearLayout(this).apply { gravity=Gravity.CENTER; orientation=LinearLayout.HORIZONTAL }
        bottom.addView(labelButton(if(symbols) "ABC" else "?123",accent){symbols=!symbols;refresh()},LinearLayout.LayoutParams(0,48,1.3f))
        bottom.addView(labelButton(",",key){typeKey(",")},LinearLayout.LayoutParams(0,48,0.8f))
        bottom.addView(labelButton(if(bangla) "বাংলা" else "EN",key){bangla=!bangla;refresh()},LinearLayout.LayoutParams(0,48,0.9f))
        bottom.addView(labelButton("space",key){typeKey(" ")},LinearLayout.LayoutParams(0,48,3.5f))
        bottom.addView(labelButton(".",key){typeKey(".")},LinearLayout.LayoutParams(0,48,0.8f))
        bottom.addView(labelButton("↵",accent){currentInputConnection?.commitText("\n",1)},LinearLayout.LayoutParams(0,48,1.1f))
        root.addView(bottom)
        return root
    }

    private fun labelButton(text:String,color:Int,action:()->Unit,lp:LinearLayout.LayoutParams): Button =
        Button(this).apply {
            this.text=text; setTextColor(Color.WHITE); textSize=if(text.length>2) 12f else 17f
            isAllCaps=false; typeface=Typeface.DEFAULT_BOLD; background=GradientDrawable().apply { setColor(color); cornerRadius=12f }
            setPadding(0,0,0,0); setOnClickListener { feedback(); action() }; layoutParams=lp
        }
    private fun labelButton(text:String,color:Int,action:()->Unit)=labelButton(text,color,action,LinearLayout.LayoutParams(0,42,1f))
    private fun refresh(){ setInputView(buildKeyboard()) }
    private fun feedback(){
        val p=getSharedPreferences("shimul_key",Context.MODE_PRIVATE)
        if(p.getBoolean("haptic",true)) try { (getSystemService(VIBRATOR_SERVICE) as Vibrator).vibrate(VibrationEffect.createOneShot(12,35)) } catch (_:Exception){}
    }
    private fun typeKey(value:String) {
        val ic=currentInputConnection ?: return
        if(value==" " && bangla && getSharedPreferences("shimul_key",0).getBoolean("phonetic",true) && composing.isNotEmpty()){
            ic.deleteSurroundingText(composing.length,0)
            ic.commitText(Phonetic.convert(composing),1); composing=""
            ic.commitText(" ",1); return
        }
        if(value.length==1 && value[0].isLetter() && bangla) { composing+=value.lowercase(Locale.ROOT); ic.commitText(value.lowercase(Locale.ROOT),1); return }
        ic.commitText(value,1); if(value==" ") composing=""
        if(shift && value.length==1) {shift=false;refresh()}
    }
    private fun backspace(){
        val ic=currentInputConnection ?: return
        if(composing.isNotEmpty()) composing=composing.dropLast(1)
        ic.deleteSurroundingText(1,0)
    }
    private fun pasteClipboard(){
        val clip=(getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip
        if(clip!=null && clip.itemCount>0) currentInputConnection?.commitText(clip.getItemAt(0).coerceToText(this),1)
    }
    private fun showEmoji(){ currentInputConnection?.commitText("😀 😍 🥰 😂 😊 ❤️ 👍 🙏",1) }
    private fun launchSettings(){ startActivity(Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    private fun startVoice(useGoogle: Boolean = true){
        if(!SpeechRecognizer.isRecognitionAvailable(this)) return
        if (useGoogle) defaultVoiceRetries = 0
        stopVoice()
        val googleService = ComponentName(
            "com.google.android.googlequicksearchbox",
            "com.google.android.voicesearch.serviceapi.GoogleRecognitionService"
        )
        recognizer = if (useGoogle) {
            try { SpeechRecognizer.createSpeechRecognizer(this, googleService) }
            catch (_: Exception) { SpeechRecognizer.createSpeechRecognizer(this) }
        } else SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object:RecognitionListener{
            override fun onReadyForSpeech(p:Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(r:Float) {}
            override fun onBufferReceived(b:ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(e:Int){
                if (useGoogle) handler.postDelayed({ startVoice(false) }, 500)
                else if (e==SpeechRecognizer.ERROR_SERVER_DISCONNECTED && defaultVoiceRetries < 2) { defaultVoiceRetries++; handler.postDelayed({ startVoice(false) }, 900L * defaultVoiceRetries) }
                else stopVoice()
            }
            override fun onResults(b:Bundle?){ val list=b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION); val best=list?.firstOrNull(); if(!best.isNullOrBlank()) currentInputConnection?.commitText(best,1); stopVoice() }
            override fun onPartialResults(b:Bundle?) {}
            override fun onEvent(t:Int,b:Bundle?) {}
        })
        val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE,if(bangla) "bn-BD" else "en-US")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,if(bangla) "bn-BD" else "en-US")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,4)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,7000L)
        }
        try { recognizer?.startListening(intent) } catch (_:Exception){ stopVoice() }
    }
    private fun stopVoice(){ try{ recognizer?.cancel(); recognizer?.destroy() }catch(_:Exception){}; recognizer=null }
}
