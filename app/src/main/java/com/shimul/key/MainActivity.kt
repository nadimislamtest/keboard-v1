package com.shimul.key

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.content.Context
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

private val Ink = Color(0xFF090D17)
private val Panel = Color(0xFF151C2B)
private val Violet = Color(0xFF9278FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100)
        }
        setContent { ShimulHome() }
    }
}

@Composable private fun ShimulHome() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("shimul_key", Context.MODE_PRIVATE) }
    var bangla by remember { mutableStateOf(prefs.getBoolean("bangla", true)) }
    var english by remember { mutableStateOf(prefs.getBoolean("english", true)) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", true)) }
    var haptic by remember { mutableStateOf(prefs.getBoolean("haptic", true)) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound", false)) }
    var phonetic by remember { mutableStateOf(prefs.getBoolean("phonetic", true)) }
    val bg = if (dark) Ink else Color(0xFFF4F5FA)
    val fg = if (dark) Color.White else Color(0xFF151827)
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary=Violet, background=bg, surface=Panel) else lightColorScheme(primary=Violet)) {
        Surface(Modifier.fillMaxSize(), color=bg) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    Surface(shape=RoundedCornerShape(18.dp), color=Violet, modifier=Modifier.size(54.dp)) { Icon(Icons.Default.Keyboard, null, tint=Color.White, modifier=Modifier.padding(13.dp)) }
                    Column { Text("Shimul Keyboard", color=fg, style=MaterialTheme.typography.headlineSmall, fontWeight=FontWeight.Bold); Text("A thoughtful way to type", color=fg.copy(alpha=.65f)) }
                }
                Card(colors=CardDefaults.cardColors(containerColor=Panel), shape=RoundedCornerShape(24.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        Text("GET STARTED", color=Violet, style=MaterialTheme.typography.labelMedium, fontWeight=FontWeight.Bold)
                        Button(onClick={ctx.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}, modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Settings,null); Spacer(Modifier.width(8.dp)); Text("Enable keyboard") }
                        OutlinedButton(onClick={ (ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }, modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.SwapHoriz,null); Spacer(Modifier.width(8.dp)); Text("Switch to Shimul Keyboard") }
                    }
                }
                Text("LANGUAGES", color=Violet, style=MaterialTheme.typography.labelMedium, fontWeight=FontWeight.Bold)
                SettingCard("English", "Standard QWERTY typing", english) { english=it; prefs.edit().putBoolean("english",it).apply() }
                SettingCard("বাংলা phonetic", "Type Bangla using English letters", bangla) { bangla=it; prefs.edit().putBoolean("bangla",it).apply() }
                SettingCard("Phonetic conversion", "Convert typed Latin words to বাংলা when pressing space", phonetic) { phonetic=it; prefs.edit().putBoolean("phonetic",it).apply() }
                HorizontalDivider(color=fg.copy(alpha=.12f))
                Text("PERSONALIZATION", color=Violet, style=MaterialTheme.typography.labelMedium, fontWeight=FontWeight.Bold)
                SettingCard("AMOLED dark theme", "Deep black keyboard surface", dark) { dark=it; prefs.edit().putBoolean("dark",it).apply() }
                SettingCard("Key vibration", "Haptic feedback while typing", haptic) { haptic=it; prefs.edit().putBoolean("haptic",it).apply() }
                SettingCard("Key sound", "Play a subtle key sound", sound) { sound=it; prefs.edit().putBoolean("sound",it).apply() }
                Card(colors=CardDefaults.cardColors(containerColor=Panel), shape=RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("VOICE INPUT", color=Violet, fontWeight=FontWeight.Bold)
                        Text("Uses the phone's installed speech recognition provider. Google Speech Services can be selected as the system provider.", color=fg.copy(alpha=.75f))
                        Text("Bengali recognition depends on Google/provider language support and downloaded speech models.", color=fg.copy(alpha=.65f), style=MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Version 1.0.0 • Independent Android implementation", color=fg.copy(alpha=.45f), style=MaterialTheme.typography.labelSmall, modifier=Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable private fun SettingCard(title:String, desc:String, checked:Boolean, onChange:(Boolean)->Unit) {
    Card(colors=CardDefaults.cardColors(containerColor=Panel), shape=RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp, vertical=12.dp), verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, color=Color.White, fontWeight=FontWeight.SemiBold); Text(desc, color=Color.LightGray, style=MaterialTheme.typography.bodySmall) }
            Switch(checked=checked, onCheckedChange=onChange)
        }
    }
}
