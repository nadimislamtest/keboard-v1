package com.shimul.key

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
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
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import java.util.Locale
import org.json.JSONArray

class ShimulImeService : InputMethodService() {
    private var bangla=false
    private var shift=false
    private var symbols=false
    private var composing=""
    private var clipboardOpen=false
    private var recognizer:SpeechRecognizer?=null
    private val handler=Handler(Looper.getMainLooper())
    private lateinit var clipboard:ClipboardManager
    private val clipListener=ClipboardManager.OnPrimaryClipChangedListener { captureClipboard() }
    private val bg=0xFF090D17.toInt()
    private val key=0xFF202A3D.toInt()
    private val accent=0xFF8068F7.toInt()
    private val muted=0xFF35415A.toInt()
    private var suggestionRow:LinearLayout?=null

    override fun onCreate() { super.onCreate(); clipboard=getSystemService(CLIPBOARD_SERVICE) as ClipboardManager }
    override fun onCreateInputView():View { captureClipboard(); return buildKeyboard() }
    override fun onStartInput(attribute:EditorInfo?,restarting:Boolean) {
        super.onStartInput(attribute,restarting)
        composing=""
        bangla=getSharedPreferences(P,0).getBoolean("default_bangla",false)
        clipboard.addPrimaryClipChangedListener(clipListener)
    }
    override fun onFinishInput() { super.onFinishInput(); stopVoice(); try{clipboard.removePrimaryClipChangedListener(clipListener)}catch(_:Exception){}; composing="" }
    override fun onDestroy(){stopVoice();super.onDestroy()}

    private fun prefs()=getSharedPreferences(P,0)
    private fun buildKeyboard():View {
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(5,7,5,7);setBackgroundColor(bg)}
        val toolbar=LinearLayout(this).apply{gravity=Gravity.CENTER;orientation=LinearLayout.HORIZONTAL}
        listOf("☺","🌐","🎙","▤","⚙").forEachIndexed{i,s->toolbar.addView(keyButton(s,if(i==1&&bangla)accent else key,{when(i){0->showEmoji();1->{bangla=!bangla;composing="";refresh()};2->startVoice();3->{clipboardOpen=!clipboardOpen;refresh()};4->launchSettings()}},42),LinearLayout.LayoutParams(0,42,1f).apply{setMargins(2,0,2,4)})}
        root.addView(toolbar)
        if(clipboardOpen){root.addView(buildClipboardPanel());return root}
        suggestionRow=LinearLayout(this).apply{gravity=Gravity.CENTER;orientation=LinearLayout.HORIZONTAL}
        root.addView(suggestionRow,LinearLayout.LayoutParams(-1,38))
        updateSuggestions()
        val rows=if(symbols) listOf("1234567890","@#$%&-+()","*/:;!?'") else listOf("qwertyuiop","asdfghjkl","zxcvbnm")
        rows.forEachIndexed{index,line->
            val row=LinearLayout(this).apply{gravity=Gravity.CENTER;orientation=LinearLayout.HORIZONTAL}
            if(index==2&&!symbols) row.addView(keyButton("⇧",key,{shift=!shift;refresh()},48),LinearLayout.LayoutParams(0,48,1.25f))
            line.forEach{ch->val shown=if(shift)ch.uppercaseChar() else ch;row.addView(keyButton(shown.toString(),key,{typeKey(shown.toString())},48),LinearLayout.LayoutParams(0,48,1f).apply{setMargins(2,3,2,3)})}
            if(index==2&&!symbols)row.addView(keyButton("⌫",key,{backspace()},48),LinearLayout.LayoutParams(0,48,1.25f))
            root.addView(row)
        }
        val bottom=LinearLayout(this).apply{gravity=Gravity.CENTER;orientation=LinearLayout.HORIZONTAL}
        bottom.addView(keyButton(if(symbols)"ABC" else "?123",accent,{symbols=!symbols;refresh()},48),LinearLayout.LayoutParams(0,48,1.35f))
        bottom.addView(keyButton(",",key,{typeKey(",")},48),LinearLayout.LayoutParams(0,48,.8f))
        bottom.addView(keyButton(if(bangla)"বাংলা" else "EN",key,{bangla=!bangla;composing="";refresh()},48),LinearLayout.LayoutParams(0,48,1f))
        bottom.addView(keyButton("space",key,{typeKey(" ")},48),LinearLayout.LayoutParams(0,48,3.6f))
        bottom.addView(keyButton(".",key,{typeKey(".")},48),LinearLayout.LayoutParams(0,48,.8f))
        bottom.addView(keyButton("↵",accent,{currentInputConnection?.performEditorAction(currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)?:0) ?: currentInputConnection?.commitText("\n",1)},48),LinearLayout.LayoutParams(0,48,1.1f))
        root.addView(bottom)
        return root
    }
    private fun keyButton(label:String,color:Int,action:()->Unit,h:Int):Button=Button(this).apply{
        text=label;setTextColor(Color.WHITE);textSize=if(label.length>2)11f else 17f;isAllCaps=false;typeface=Typeface.DEFAULT_BOLD
        background=GradientDrawable().apply{setColor(color);cornerRadius=12f};setPadding(0,0,0,0);minWidth=0;minimumWidth=0;minHeight=0;minimumHeight=0
        setOnClickListener{feedback();action()}
    }
    private fun refresh(){setInputView(buildKeyboard())}
    private fun feedback(){if(prefs().getBoolean("haptic",true))try{(getSystemService(VIBRATOR_SERVICE) as Vibrator).vibrate(VibrationEffect.createOneShot(10,35))}catch(_:Exception){}}
    private fun typeKey(v:String){
        val ic=currentInputConnection?:return
        if(v==" "){
            if(composing.isNotEmpty()){
                if(bangla&&prefs().getBoolean("phonetic",true))ic.setComposingText(Phonetic.convert(composing),1)
                else if(!bangla&&prefs().getBoolean("autocorrect",true))ic.setComposingText(Lexicon.correct(composing,prefs()),1)
                ic.finishComposingText();composing=""
            }
            ic.commitText(" ",1);updateSuggestions();return
        }
        if(v.length==1&&v[0].isLetter()){
            composing+=v.lowercase(Locale.ROOT)
            ic.setComposingText(composing,1)
            if(shift){shift=false}
            updateSuggestions();return
        }
        if(composing.isNotEmpty()){ic.finishComposingText();composing=""}
        ic.commitText(v,1);updateSuggestions()
    }
    private fun backspace(){
        val ic=currentInputConnection?:return
        if(composing.isNotEmpty()){composing=composing.dropLast(1);if(composing.isEmpty())ic.setComposingText("",0)else ic.setComposingText(composing,1)}
        else ic.deleteSurroundingText(1,0)
        updateSuggestions()
    }
    private fun updateSuggestions(){
        val row=suggestionRow?:return;row.removeAllViews()
        if(!prefs().getBoolean("prediction",true)||composing.isBlank()){row.visibility=View.GONE;return}
        row.visibility=View.VISIBLE
        val words=if(bangla) listOf(composing,Phonetic.convert(composing)) else Lexicon.suggest(composing,prefs())
        words.distinct().take(3).forEach{word->row.addView(keyButton(word,muted,{currentInputConnection?.setComposingText(word,1);currentInputConnection?.finishComposingText();composing="";updateSuggestions()},34),LinearLayout.LayoutParams(0,34,1f).apply{setMargins(3,0,3,2)})}
    }
    private fun buildClipboardPanel():View{
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(4,5,4,5)}
        val title=keyButton("Clipboard history  •  tap an item to paste  •  ✕ close",accent,{clipboardOpen=false;refresh()},38);box.addView(title)
        val stored=try{JSONArray(prefs().getString("clip_history","[]"))}catch(_:Exception){JSONArray()};val items=(0 until stored.length()).map{stored.optString(it)}.take(12)
        if(items.isEmpty())box.addView(keyButton("No copied text yet",key,{},40))
        items.forEach{item->box.addView(keyButton(item.take(70),key,{currentInputConnection?.commitText(item,1);clipboardOpen=false;refresh()},42),LinearLayout.LayoutParams(-1,42).apply{setMargins(1,2,1,2)})}
        return box
    }
    private fun captureClipboard(){
        try{val clip=clipboard.primaryClip?:return;if(clip.itemCount==0)return;val value=clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty();if(value.isBlank()||value.length>4000)return
            val old=try{JSONArray(prefs().getString("clip_history","[]"))}catch(_:Exception){JSONArray()}
            val next=JSONArray();next.put(value)
            for(i in 0 until old.length()){val item=old.optString(i);if(item!=value&&item.isNotBlank()&&next.length()<20)next.put(item)}
            prefs().edit().putString("clip_history",next.toString()).apply()
        }catch(_:Exception){}
    }
    private fun showEmoji(){currentInputConnection?.commitText("😀 😍 🥰 😂 😊 ❤️ 👍 🙏 😎 🔥",1)}
    private fun launchSettings(){startActivity(Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
    private fun startVoice(){
        if(!SpeechRecognizer.isRecognitionAvailable(this))return
        stopVoice()
        val google=ComponentName("com.google.android.googlequicksearchbox","com.google.android.voicesearch.serviceapi.GoogleRecognitionService")
        recognizer=try{SpeechRecognizer.createSpeechRecognizer(this,google)}catch(_:Exception){SpeechRecognizer.createSpeechRecognizer(this)}
        recognizer?.setRecognitionListener(object:RecognitionListener{
            override fun onReadyForSpeech(p:Bundle?){};override fun onBeginningOfSpeech(){};override fun onRmsChanged(r:Float){};override fun onBufferReceived(b:ByteArray?){};override fun onEndOfSpeech(){}
            override fun onError(e:Int){if(e!=SpeechRecognizer.ERROR_CLIENT)handler.postDelayed({if(recognizer!=null)startVoiceFallback()},450)else stopVoice()}
            override fun onResults(b:Bundle?){val result=b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull();if(!result.isNullOrBlank())currentInputConnection?.commitText(result,1);stopVoice()}
            override fun onPartialResults(b:Bundle?){};override fun onEvent(t:Int,b:Bundle?){}
        })
        val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,if(bangla)"bn-BD" else "en-US");putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,5);putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,7000L)}
        try{recognizer?.startListening(intent)}catch(_:Exception){startVoiceFallback()}
    }
    private fun startVoiceFallback(){stopVoice();try{recognizer=SpeechRecognizer.createSpeechRecognizer(this);recognizer?.setRecognitionListener(object:RecognitionListener{
        override fun onReadyForSpeech(p:Bundle?){};override fun onBeginningOfSpeech(){};override fun onRmsChanged(r:Float){};override fun onBufferReceived(b:ByteArray?){};override fun onEndOfSpeech(){};override fun onError(e:Int){stopVoice()}
        override fun onResults(b:Bundle?){b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let{currentInputConnection?.commitText(it,1)};stopVoice()}
        override fun onPartialResults(b:Bundle?){};override fun onEvent(t:Int,b:Bundle?){}
    });val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,if(bangla)"bn-BD" else "en-US");putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,5)};recognizer?.startListening(i)}catch(_:Exception){stopVoice()}}
    private fun stopVoice(){try{recognizer?.cancel();recognizer?.destroy()}catch(_:Exception){};recognizer=null}
    companion object{private const val P="shimul_key"}
}
