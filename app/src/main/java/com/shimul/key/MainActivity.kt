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

private val Ink = Color(0xFF090D17)
private val Panel = Color(0xFF151C2B)
private val Violet = Color(0xFF9278FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100)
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
    var phonetic by remember { mutableStateOf(prefs.getBoolean("phonetic", true)) }\n    var caseSensitive by remember { mutableStateOf(prefs.getBoolean("phonetic_case_sensitive", true)) }
    var autocorrect by remember { mutableStateOf(prefs.getBoolean("autocorrect", true)) }
    var prediction by remember { mutableStateOf(prefs.getBoolean("prediction", true)) }
    var autoCaps by remember { mutableStateOf(prefs.getBoolean("auto_caps", true)) }
    var dictionary by remember { mutableStateOf(prefs.getString("dictionary", "").orEmpty()) }
    var keyHeight by remember { mutableFloatStateOf(prefs.getInt("key_height", 48).toFloat()) }
    var accent by remember { mutableStateOf(prefs.getString("accent", "violet") ?: "violet") }
    var voiceLanguage by remember { mutableStateOf(prefs.getString("voice_language", "en-US") ?: "en-US") }
    val bg = if (dark) Ink else Color(0xFFF4F5FA)
    val fg = if (dark) Color.White else Color(0xFF151827)
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Violet, background = bg, surface = Panel) else lightColorScheme(primary = Violet)) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(shape = RoundedCornerShape(18.dp), color = Violet, modifier = Modifier.size(54.dp)) {
                        Icon(Icons.Default.Keyboard, null, tint = Color.White, modifier = Modifier.padding(13.dp))
                    }
                    Column {
                        Text("Shimul Keyboard", color = fg, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Independent • English + বাংলা", color = fg.copy(alpha = .65f))
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("GET STARTED", color = Violet, fontWeight = FontWeight.Bold)
                        Button(onClick = { ctx.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Settings, null); Spacer(Modifier.width(8.dp)); Text("Enable keyboard")
                        }
                        OutlinedButton(onClick = { (ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.SwapHoriz, null); Spacer(Modifier.width(8.dp)); Text("Switch to Shimul Keyboard")
                        }
                    }
                }
                Section("LANGUAGES")
                SettingCard("English", "Standard QWERTY typing", english, fg) { english = it; prefs.edit().putBoolean("english", it).apply() }
                SettingCard("বাংলা phonetic", "Type Bangla using English letters", bangla, fg) {
                    bangla = it; prefs.edit().putBoolean("bangla", it).putBoolean("default_bangla", it).apply()
                }
                SettingCard("Phonetic conversion", "Convert Latin typing to বাংলা when pressing space", phonetic, fg) { phonetic = it; prefs.edit().putBoolean("phonetic", it).apply() }\n                SettingCard("Case-sensitive phonetic", "Uppercase I, U, OI, OU, T, Th, D, Dh, S and Sh use separate letters", caseSensitive, fg) { caseSensitive = it; prefs.edit().putBoolean("phonetic_case_sensitive", it).apply() }
                Section("SMART TYPING")
                SettingCard("Predictive suggestions", "Expanded offline word list and context suggestions", prediction, fg) { prediction = it; prefs.edit().putBoolean("prediction", it).apply() }
                SettingCard("Auto-correction", "Correct common typos while protecting saved words", autocorrect, fg) { autocorrect = it; prefs.edit().putBoolean("autocorrect", it).apply() }
                SettingCard("Auto-capitalization", "Capitalize the first letter of a sentence", autoCaps, fg) { autoCaps = it; prefs.edit().putBoolean("auto_caps", it).apply() }
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("PERSONAL DICTIONARY", color = Violet, fontWeight = FontWeight.Bold)
                        Text("Add names or words separated by commas. Saved words appear in suggestions and are protected from autocorrection.", color = fg.copy(alpha = .7f), style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = dictionary, onValueChange = { dictionary = it; prefs.edit().putString("dictionary", it).apply() },
                            modifier = Modifier.fillMaxWidth(), placeholder = { Text("Shimul, Narayanganj, ...") }, minLines = 2)
                    }
                }
                Section("KEYBOARD CUSTOMIZATION")
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Key height  •  ${keyHeight.toInt()} dp", color = fg, fontWeight = FontWeight.SemiBold)
                        Slider(value = keyHeight, onValueChange = { keyHeight = it }, onValueChangeFinished = {
                            prefs.edit().putInt("key_height", keyHeight.toInt()).apply()
                        }, valueRange = 40f..64f, steps = 5)
                        Text("Accent color", color = fg, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("violet" to "Violet", "blue" to "Blue", "teal" to "Teal", "pink" to "Pink").forEach { (value, label) ->
                                FilterChip(selected = accent == value, onClick = { accent = value; prefs.edit().putString("accent", value).apply() }, label = { Text(label) })
                            }
                        }
                    }
                }
                Section("APPEARANCE & FEEDBACK")
                SettingCard("AMOLED dark theme", "Deep black keyboard surface", dark, fg) { dark = it; prefs.edit().putBoolean("dark", it).apply() }
                SettingCard("Key vibration", "Subtle haptic feedback", haptic, fg) { haptic = it; prefs.edit().putBoolean("haptic", it).apply() }
                SettingCard("Key sound", "Soft tap sound", sound, fg) { sound = it; prefs.edit().putBoolean("sound", it).apply() }
                Section("VOICE INPUT")
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Speech recognition language", color = fg, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = voiceLanguage == "en-US", onClick = { voiceLanguage = "en-US"; prefs.edit().putString("voice_language", voiceLanguage).apply() }, label = { Text("English") })
                            FilterChip(selected = voiceLanguage == "bn-BD", onClick = { voiceLanguage = "bn-BD"; prefs.edit().putString("voice_language", voiceLanguage).apply() }, label = { Text("বাংলা") })
                        }
                        Text("Microphone tries Google's Android speech recognition service first, then falls back to the system provider and retries once. Longer silence tolerance helps with pauses. Actual language support depends on Google Speech Services and installed models.", color = fg.copy(alpha = .7f), style = MaterialTheme.typography.bodySmall)
                        Text("Tip: update Google app and Speech Services by Google, then download the required offline/voice language packs in Android settings if available.", color = fg.copy(alpha = .7f), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Section("CLIPBOARD")
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Local clipboard history", color = fg, fontWeight = FontWeight.SemiBold)
                        Text("Keeps up to 20 recent copied text items on this device. Open the clipboard icon on the keyboard to paste an item.", color = fg.copy(alpha = .7f), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Version 1.2 • Independent Android implementation", color = fg.copy(alpha = .45f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable private fun Section(text: String) {
    Text(text, color = Violet, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
}
@Composable private fun SettingCard(title: String, desc: String, checked: Boolean, fg: Color, onChange: (Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = fg, fontWeight = FontWeight.SemiBold)
                Text(desc, color = fg.copy(alpha = .65f), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
