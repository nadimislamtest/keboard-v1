package com.shimul.key

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Ink=Color(0xFF090D17)
private val Panel=Color(0xFF151C2B)
private val Violet=Color(0xFF9278FF)

class MainActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),100)
        setContent{ShimulHome()}
    }
}
@Composable private fun ShimulHome(){
    val ctx=LocalContext.current
    val prefs=remember{ctx.getSharedPreferences("shimul_key",Context.MODE_PRIVATE)}
    var bangla by remember{mutableStateOf(prefs.getBoolean("bangla",true))}
    var english by remember{mutableStateOf(prefs.getBoolean("english",true))}
    var dark by remember{mutableStateOf(prefs.getBoolean("dark",true))}
    var haptic by remember{mutableStateOf(prefs.getBoolean("haptic",true))}
    var phonetic by remember{mutableStateOf(prefs.getBoolean("phonetic",true))}
    var autocorrect by remember{mutableStateOf(prefs.getBoolean("autocorrect",true))}
    var prediction by remember{mutableStateOf(prefs.getBoolean("prediction",true))}
    var dictionary by remember{mutableStateOf(prefs.getString("dictionary","").orEmpty())}
    val bg=if(dark)Ink else Color(0xFFF4F5FA)
    val fg=if(dark)Color.White else Color(0xFF151827)
    MaterialTheme(colorScheme=if(dark)darkColorScheme(primary=Violet,background=bg,surface=Panel)else lightColorScheme(primary=Violet)){
        Surface(Modifier.fillMaxSize(),color=bg){
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    Surface(shape=RoundedCornerShape(18.dp),color=Violet,modifier=Modifier.size(54.dp)){Icon(Icons.Default.Keyboard,null,tint=Color.White,modifier=Modifier.padding(13.dp))}
                    Column{Text("Shimul Keyboard",color=fg,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Text("Independent • English + বাংলা",color=fg.copy(alpha=.65f))}
                }
                Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(22.dp)){
                    Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                        Text("GET STARTED",color=Violet,fontWeight=FontWeight.Bold)
                        Button(onClick={ctx.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Settings,null);Spacer(Modifier.width(8.dp));Text("Enable keyboard")}
                        OutlinedButton(onClick={(ctx.getSystemService(Context.INPUT_METHOD_SERVICE)as InputMethodManager).showInputMethodPicker()},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.SwapHoriz,null);Spacer(Modifier.width(8.dp));Text("Switch to Shimul Keyboard")}
                    }
                }
                Section("LANGUAGES")
                SettingCard("English","Standard QWERTY typing",english,fg){english=it;prefs.edit().putBoolean("english",it).apply()}
                SettingCard("বাংলা phonetic","Type Bangla using English letters",bangla,fg){bangla=it;prefs.edit().putBoolean("bangla",it).apply()}
                SettingCard("Phonetic conversion","Convert Latin typing to বাংলা when pressing space",phonetic,fg){phonetic=it;prefs.edit().putBoolean("phonetic",it).apply()}
                Section("SMART TYPING")
                SettingCard("Predictive suggestions","Show matching words while typing",prediction,fg){prediction=it;prefs.edit().putBoolean("prediction",it).apply()}
                SettingCard("Auto-correction","Correct common one-letter spelling mistakes on space",autocorrect,fg){autocorrect=it;prefs.edit().putBoolean("autocorrect",it).apply()}
                Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp)){
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Text("PERSONAL DICTIONARY",color=Violet,fontWeight=FontWeight.Bold)
                        Text("Add names or words separated by commas. These words are used for suggestions and protected from auto-correction.",color=fg.copy(alpha=.7f),style=MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value=dictionary,onValueChange={dictionary=it;prefs.edit().putString("dictionary",it).apply()},modifier=Modifier.fillMaxWidth(),placeholder={Text("Shimul, Narayanganj, ...")},minLines=2)
                    }
                }
                Section("APPEARANCE & FEEDBACK")
                SettingCard("AMOLED dark theme","Deep black keyboard surface",dark,fg){dark=it;prefs.edit().putBoolean("dark",it).apply()}
                SettingCard("Key vibration","Subtle haptic feedback",haptic,fg){haptic=it;prefs.edit().putBoolean("haptic",it).apply()}
                Section("VOICE & CLIPBOARD")
                Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp)){
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Text("Google speech recognition",color=fg,fontWeight=FontWeight.SemiBold)
                        Text("The microphone button tries Google's Android recognition service first, then falls back to the phone's default provider. Recognition languages and availability depend on installed Google Speech Services and downloaded models.",color=fg.copy(alpha=.7f),style=MaterialTheme.typography.bodySmall)
                        Text("Clipboard history stores up to 20 recent copied text items locally on this device.",color=fg.copy(alpha=.7f),style=MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Version 1.1 • Independent Android implementation",color=fg.copy(alpha=.45f),style=MaterialTheme.typography.labelSmall,modifier=Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}
@Composable private fun Section(text:String){Text(text,color=Violet,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold)}
@Composable private fun SettingCard(title:String,desc:String,checked:Boolean,fg:Color,onChange:(Boolean)->Unit){
    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp)){
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Text(title,color=fg,fontWeight=FontWeight.SemiBold);Text(desc,color=fg.copy(alpha=.65f),style=MaterialTheme.typography.bodySmall)}
            Switch(checked=checked,onCheckedChange=onChange)
        }
    }
}
