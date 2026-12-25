package com.riksakhojo.app
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.delay
import java.util.Locale
val Sobuj = Color(0xFF0B7A3E)
class MainActivity : ComponentActivity() {
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
val prefs = getSharedPreferences("riksa_khojo", Context.MODE_PRIVATE)
setContent {
MaterialTheme(colorScheme = lightColorScheme(background = Color.White, surface = Color.White, onBackground = Color.Black, onSurface = Color.Black)) {
var user by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser) }
var role by remember { mutableStateOf(prefs.getString("role", "") ?: "") }
var done by remember { mutableStateOf(prefs.getBoolean("profileDone", false)) }
fun logout() { FirebaseAuth.getInstance().signOut(); prefs.edit().clear().apply(); user = null; role = ""; done = false }
if (user == null) LoginScreen { user = FirebaseAuth.getInstance().currentUser }
else if (role.isBlank()) RoleSelectScreen { role = it; prefs.edit().putString("role", it).apply() }
else if (!done) ProfileSetupScreen(role) { n, num, b, j, t, r ->
prefs.edit().putString("nam", n).putString("number", num).putString("bivag", b).putString("jela", j).putString("thana", t).putString("role", r).putBoolean("profileDone", true).apply(); done = true }
else if (role == "chalok") ChalokHomeScreen { logout() }
else JatriHomeScreen { logout() }
}}}}
fun locationNao(context: Context, onLocation: (Double, Double) -> Unit) {
val lm = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
var best = Float.MAX_VALUE; var paisi = false
val listener = object : android.location.LocationListener {
override fun onLocationChanged(loc: android.location.Location) {
if (loc.accuracy > 50f) return
if (loc.accuracy < best) { best = loc.accuracy; paisi = true; onLocation(loc.latitude, loc.longitude) }
if (loc.accuracy <= 15f) lm.removeUpdates(this) } }
try {
if (!lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)) { Toast.makeText(context, "Phone er Location ON koro", Toast.LENGTH_LONG).show(); return }
lm.requestLocationUpdates(android.location.LocationManager.GPS_PROVIDER, 1000L, 0f, listener)
android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ lm.removeUpdates(listener)
if (!paisi) Toast.makeText(context, "GPS pawa gelo na, baire giye abar click koro", Toast.LENGTH_LONG).show() }, 60000)
} catch (e: Exception) { Toast.makeText(context, "Location error: ${e.message}", Toast.LENGTH_LONG).show() } }
fun elakarNamNao(lat: Double, lon: Double, onResult: (String) -> Unit) {
Thread { var nam = ""
try { val conn = java.net.URL("https://photon.komoot.io/reverse?lat=$lat&lon=$lon").openConnection() as java.net.HttpURLConnection
conn.setRequestProperty("User-Agent", "RiksaKhojoApp"); conn.connectTimeout = 8000; conn.readTimeout = 8000
val f = org.json.JSONObject(conn.inputStream.bufferedReader().readText()).optJSONArray("features")
if (f != null && f.length() > 0) { val p = f.getJSONObject(0).optJSONObject("properties")
if (p != null) { val parts = listOf(p.optString("name"), p.optString("street"), p.optString("district")).filter { it.isNotBlank() }.distinct()
if (parts.isNotEmpty()) nam = parts.take(2).joinToString(", ") } }
} catch (e: Exception) { }
if (nam.isBlank()) nam = "আমার Location"
android.os.Handler(android.os.Looper.getMainLooper()).post { onResult(nam) } }.start() }
@Composable fun Logo(size: Int) {
Image(painterResource(R.drawable.mishuk), "logo", contentScale = ContentScale.Crop, modifier = Modifier.size(size.dp).clip(CircleShape)) }
@Composable fun Header(onBell: () -> Unit) {
Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
Logo(64); Spacer(Modifier.width(10.dp))
Column(Modifier.weight(1f)) {
Row { Text("Riksa", fontSize = 26.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.width(6.dp)); Text("Khojo", color = Sobuj, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
Text("Find Mishuk Nearby", color = Color.Gray, fontSize = 13.sp) }
Box(Modifier.size(48.dp).background(Color(0xFFF2F2F2), CircleShape).clickable { onBell() }, contentAlignment = Alignment.Center) { Text("🔔", fontSize = 24.sp) } } }
@Composable fun RoleSelectScreen(onSelect: (String) -> Unit) {
Column(Modifier.fillMaxSize().background(Color.White).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
Text("Riksa Khojo", color = Sobuj, fontSize = 38.sp, fontWeight = FontWeight.Bold)
Spacer(Modifier.height(10.dp)); Text("আপনি কে?", fontSize = 24.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(40.dp))
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onSelect("jatri") }) {
Image(painterResource(R.drawable.jatri), "jatri", contentScale = ContentScale.Crop, modifier = Modifier.size(140.dp).clip(CircleShape))
Spacer(Modifier.height(12.dp)); Text("আমি যাত্রী", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Sobuj) }
Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onSelect("chalok") }) {
Image(painterResource(R.drawable.chalok), "chalok", contentScale = ContentScale.Crop, modifier = Modifier.size(140.dp).clip(CircleShape))
Spacer(Modifier.height(12.dp)); Text("আমি চালক", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Sobuj) } } } }
@Composable fun LoginScreen(onLoginSuccess: () -> Unit) {
val context = LocalContext.current; var loading by remember { mutableStateOf(false) }
val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
try { val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(account.idToken, null)).addOnCompleteListener { task ->
loading = false
if (task.isSuccessful) onLoginSuccess() else Toast.makeText(context, "Login hoilo na: ${task.exception?.message}", Toast.LENGTH_LONG).show() }
} catch (e: Exception) { loading = false; Toast.makeText(context, "Login hoilo na: ${e.message}", Toast.LENGTH_LONG).show() } }
Column(Modifier.fillMaxSize().background(Color.White).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
Logo(110); Spacer(Modifier.height(16.dp))
Text("Riksa Khojo", color = Sobuj, fontSize = 38.sp, fontWeight = FontWeight.Bold)
Spacer(Modifier.height(10.dp)); Text("আপনার এলাকার রিক্সা, এক ক্লিকেই", color = Color.Gray, fontSize = 17.sp); Spacer(Modifier.height(60.dp))
Button(onClick = { loading = true
val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestIdToken(context.getString(R.string.default_web_client_id)).requestEmail().build()
val client = GoogleSignIn.getClient(context, options)
client.signOut().addOnCompleteListener { launcher.launch(client.signInIntent) } },
enabled = !loading, modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Sobuj)) {
Text(if (loading) "অপেক্ষা করুন..." else "Gmail দিয়ে Login", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(18.dp)); Text("Login করলেই account তৈরি হয়ে যাবে", color = Color.Gray, fontSize = 14.sp) } }
@Composable fun ProfileSetupScreen(role: String, onSave: (String, String, String, String, String, String) -> Unit) {
var nam by remember { mutableStateOf("") }; var number by remember { mutableStateOf("") }
var bivag by remember { mutableStateOf("") }; var jela by remember { mutableStateOf("") }
var thana by remember { mutableStateOf("") }; var vul by remember { mutableStateOf("") }
val bivagList = listOf("Dhaka", "Chattogram", "Rajshahi", "Khulna", "Barishal", "Sylhet", "Rangpur", "Mymensingh")
Column(Modifier.fillMaxSize().background(Color.White).padding(20.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
Logo(90)
Spacer(Modifier.height(12.dp)); Text("Riksa Khojo", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Sobuj)
Spacer(Modifier.height(8.dp)); Text("আপনার তথ্য দিন", fontSize = 18.sp); Spacer(Modifier.height(24.dp))
OutlinedTextField(nam, { nam = it }, label = { Text("আপনার নাম") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
Spacer(Modifier.height(12.dp))
OutlinedTextField(number, { number = it }, label = { Text("মোবাইল নম্বর") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
Spacer(Modifier.height(12.dp)); Text("বিভাগ বাছুন", Modifier.fillMaxWidth()); Spacer(Modifier.height(8.dp))
bivagList.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth()) { row.forEach { item ->
Button({ bivag = item }, Modifier.weight(1f).padding(4.dp), colors = ButtonDefaults.buttonColors(containerColor = if (bivag == item) Sobuj else Color.LightGray)) {
Text(item, color = if (bivag == item) Color.White else Color.Black) } } } }
Spacer(Modifier.height(12.dp))
OutlinedTextField(jela, { jela = it }, label = { Text("জেলা লিখুন") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
Spacer(Modifier.height(12.dp))
OutlinedTextField(thana, { thana = it }, label = { Text("থানা লিখুন") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
Spacer(Modifier.height(20.dp))
if (vul.isNotEmpty()) { Text(vul, color = Color.Red); Spacer(Modifier.height(10.dp)) }
Button(onClick = { when {
nam.isBlank() -> vul = "নাম লিখুন"; number.length < 11 -> vul = "সঠিক মোবাইল নম্বর লিখুন"
bivag.isBlank() -> vul = "বিভাগ বাছুন"; jela.isBlank() -> vul = "জেলা লিখুন"; thana.isBlank() -> vul = "থানা লিখুন"
else -> { vul = ""; onSave(nam, number, bivag, jela, thana, role) } } },
modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = Sobuj)) { Text("সামনে যান", fontSize = 18.sp) } } }
@Composable fun BannerAd() {
Box(Modifier.fillMaxWidth().height(64.dp).background(Color(0xFFF5F7F8), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
Text("Banner Ad", color = Color.Gray, fontSize = 18.sp) } }
@Composable fun MapBox(amiChalok: Boolean) {
Box(Modifier.fillMaxWidth().height(260.dp).background(Color(0xFFE8F5E9), RoundedCornerShape(18.dp))) {
Canvas(Modifier.fillMaxSize()) {
drawLine(Color.White, Offset(0f, size.height * 0.35f), Offset(size.width, size.height * 0.55f), 36f)
drawLine(Color.White, Offset(size.width * 0.3f, 0f), Offset(size.width * 0.55f, size.height), 36f)
drawLine(Color(0xFF0B9A4A), Offset(size.width * 0.25f, size.height * 0.72f), Offset(size.width * 0.72f, size.height * 0.3f), 8f) }
Column(Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
if (amiChalok) Logo(54) else Box(Modifier.size(22.dp).background(Color.Blue, CircleShape).border(3.dp, Color.White, CircleShape))
Text("আপনি", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
Column(Modifier.align(Alignment.TopEnd).padding(end = 44.dp, top = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
if (amiChalok) Box(Modifier.size(22.dp).background(Color.Blue, CircleShape).border(3.dp, Color.White, CircleShape)) else Logo(54)
Text(if (amiChalok) "যাত্রী" else "চালক আসছে", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Sobuj) } } }
@Composable fun CallMsgSos(number: String, onMsg: () -> Unit) {
val context = LocalContext.current
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
Row(Modifier.weight(1f).height(62.dp).background(Color.White, RoundedCornerShape(16.dp)).border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(16.dp)).clickable {
context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + number))) },
verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
Text("📞 কল", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Sobuj) }
Row(Modifier.weight(1f).height(62.dp).background(Color(0xFF1565C0), RoundedCornerShape(16.dp)).clickable { onMsg() },
verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
Text("💬 Message", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White) }
Row(Modifier.weight(1f).height(62.dp).background(Color.White, RoundedCornerShape(16.dp)).border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(16.dp)).clickable {
context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:999"))) },
verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
Text("🛡️ SOS", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.Red) } } }
@Composable fun MessageScreen(amiChalok: Boolean, nam: String, onBack: () -> Unit) {
val context = LocalContext.current
var msgs by remember { mutableStateOf(listOf("আমি মোড়ে দাঁড়িয়ে আছি" to false)) }
var lekha by remember { mutableStateOf("") }
var tts by remember { mutableStateOf<TextToSpeech?>(null) }
DisposableEffect(Unit) {
tts = TextToSpeech(context) { status -> if (status == TextToSpeech.SUCCESS) tts?.language = Locale("bn", "BD") }
onDispose { tts?.stop(); tts?.shutdown() } }
Column(Modifier.fillMaxSize().background(Color(0xFFF7FAF7))) {
Row(Modifier.fillMaxWidth().background(Color.White).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
Text("←", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onBack() }.padding(end = 12.dp))
Image(painterResource(if (amiChalok) R.drawable.jatri else R.drawable.chalok), "pic", contentScale = ContentScale.Crop, modifier = Modifier.size(48.dp).clip(CircleShape))
Spacer(Modifier.width(10.dp))
Column { Text(nam, fontSize = 18.sp, fontWeight = FontWeight.Bold)
Text("● online", color = Sobuj, fontSize = 13.sp) } }
Column(Modifier.weight(1f).fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState())) {
msgs.forEach { (text, amar) ->
Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = if (amar) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
if (!amar) Text("🔊", fontSize = 24.sp, modifier = Modifier.clickable { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "msg") }.padding(end = 8.dp))
Box(Modifier.background(if (amar) Color(0xFFDFF3E4) else Color.White, RoundedCornerShape(16.dp)).border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(16.dp)).padding(14.dp)) {
Text(text, fontSize = 17.sp) } } } }
if (amiChalok) Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
listOf("কোথায় আছেন?", "চলে আসছি, একটু দাঁড়ান", "আপনি কই আছেন, জায়গার নাম বলেন").forEach { ready ->
Box(Modifier.fillMaxWidth().padding(vertical = 5.dp).background(Color.White, RoundedCornerShape(16.dp)).border(2.dp, Sobuj, RoundedCornerShape(16.dp)).clickable { msgs = msgs + (ready to true) }.padding(16.dp), contentAlignment = Alignment.Center) {
Text(ready, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Sobuj) } } }
else Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
OutlinedTextField(lekha, { lekha = it }, placeholder = { Text("Message লিখুন...") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(24.dp))
Spacer(Modifier.width(10.dp))
Box(Modifier.size(54.dp).background(Color(0xFF0B9A4A), CircleShape).clickable {
if (lekha.isNotBlank()) { msgs = msgs + (lekha to true); lekha = "" } }, contentAlignment = Alignment.Center) {
Text("➤", color = Color.White, fontSize = 24.sp) } }
Spacer(Modifier.height(12.dp))
Button({ Toast.makeText(context, "Voice record Firebase setup er somoy chalu hobe", Toast.LENGTH_LONG).show() },
Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(60.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))) {
Text("🎤  চেপে ধরে কথা বলুন", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(16.dp)) } }
@Composable fun AdScreen(secondTotal: Int, onSesh: () -> Unit) {
var second by remember { mutableStateOf(secondTotal) }
LaunchedEffect(Unit) { while (second > 0) { delay(1000); second-- }; onSesh() }
Column(Modifier.fillMaxSize().background(Color.Black).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
Text("Ad", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
Spacer(Modifier.height(16.dp)); Text(second.toString() + " second por home e jaben", color = Color.White, fontSize = 18.sp) } }
@Composable fun KhujchiScreen(pickup: String, destination: String, onCancel: () -> Unit, onNotFound: () -> Unit, onDemoAccept: () -> Unit) {
var second by remember { mutableStateOf(20) }; var dhap by remember { mutableStateOf(0) }
val kmList = listOf("০.৫", "১", "১.৫")
LaunchedEffect(Unit) { while (true) { delay(1000)
if (second > 0) second-- else if (dhap < 2) { dhap++; second = 20 } else { onNotFound(); break } } }
Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(34.dp))
Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
Canvas(Modifier.fillMaxSize()) {
drawCircle(Color(0xFFDFF3E4), size.minDimension / 2)
drawCircle(Color(0xFFBFE8CC), size.minDimension / 2.6f)
drawArc(Color(0xFF0B9A4A), -90f, 360f * second / 20f, false, Offset(14f, 14f), Size(size.width - 28f, size.height - 28f), style = Stroke(22f, cap = StrokeCap.Round)) }
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Box(Modifier.clickable { onDemoAccept() }) { Logo(150) }
Text("0:" + second.toString().padStart(2, '0'), fontSize = 44.sp, fontWeight = FontWeight.Bold) } }
Spacer(Modifier.height(26.dp)); Text("কাছের চালক খুঁজছি...", fontSize = 26.sp, fontWeight = FontWeight.Bold)
Spacer(Modifier.height(8.dp)); Text(kmList[dhap] + " কিমির মধ্যে খুঁজছি", fontSize = 17.sp, color = Color.Gray)
if (pickup.isNotBlank() || destination.isNotBlank()) {
Spacer(Modifier.height(24.dp))
Column(Modifier.fillMaxWidth().background(Color(0xFFF5F7F8), RoundedCornerShape(16.dp)).padding(18.dp)) {
if (pickup.isNotBlank()) Text("📍  আপনি: " + pickup, fontSize = 17.sp)
if (pickup.isNotBlank() && destination.isNotBlank()) Spacer(Modifier.height(10.dp))
if (destination.isNotBlank()) Text("🚩  যাবেন: " + destination, fontSize = 17.sp) } }
Spacer(Modifier.height(26.dp))
Box(Modifier.fillMaxWidth().height(62.dp).border(2.dp, Color.Red, RoundedCornerShape(18.dp)).clickable { onCancel() }, contentAlignment = Alignment.Center) {
Text("বাতিল করুন", color = Color.Red, fontSize = 21.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(16.dp)) } }
@Composable fun ChalokPaisiScreen(onPeyeGesi: () -> Unit, onPainai: () -> Unit, onMsg: () -> Unit) {
var confirm by remember { mutableStateOf(false) }
if (confirm) AlertDialog(onDismissRequest = { confirm = false },
title = { Text("Booking cancel hobe?") },
text = { Text("রিক্সা না পেয়ে থাকলে booking cancel হয়ে home এ যাবেন") },
confirmButton = { TextButton(onClick = { confirm = false; onPainai() }) { Text("হ্যাঁ, cancel", color = Color.Red) } },
dismissButton = { TextButton(onClick = { confirm = false }) { Text("না") } })
Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(16.dp)); MapBox(false); Spacer(Modifier.height(16.dp))
Row(verticalAlignment = Alignment.CenterVertically) {
Box(Modifier.size(42.dp).background(Color(0xFF0B9A4A), CircleShape), contentAlignment = Alignment.Center) {
Text("✓", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.width(10.dp)); Text("চালক পাওয়া গেছে!", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Sobuj) }
Spacer(Modifier.height(14.dp))
Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(18.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
Image(painterResource(R.drawable.chalok), "chalok", contentScale = ContentScale.Crop, modifier = Modifier.size(66.dp).clip(CircleShape).border(3.dp, Sobuj, CircleShape))
Spacer(Modifier.width(12.dp))
Column(Modifier.weight(1f)) { Text("মোঃ রহিম উদ্দিন", fontSize = 19.sp, fontWeight = FontWeight.Bold)
Text("📱 01712-345678  ⭐ 4.8", fontSize = 15.sp, color = Color.Gray) }
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Text("কোড", fontSize = 13.sp, color = Color.Gray)
Text("৪ ৭ ২ ৯", fontSize = 26.sp, fontWeight = FontWeight.Bold) } }
Spacer(Modifier.height(14.dp)); CallMsgSos("01712345678", onMsg); Spacer(Modifier.height(16.dp))
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
Button(onPeyeGesi, Modifier.weight(1f).height(66.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B9A4A))) {
Text("রিক্সা পাইছি", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
Button({ confirm = true }, Modifier.weight(1f).height(66.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
Text("রিক্সা পাইনাই", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) } }
Spacer(Modifier.height(16.dp)) } }
@Composable fun ChalokPaiNaiScreen(onAbar: () -> Unit, onHome: () -> Unit) {
Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(30.dp))
Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
Box(Modifier.size(280.dp).background(Color(0xFFF1F9F3), CircleShape))
Box(Modifier.size(230.dp).border(2.dp, Color(0xFFDFF3E4), CircleShape))
Box(Modifier.size(190.dp).border(8.dp, Color(0xFF7ED492), CircleShape), contentAlignment = Alignment.Center) { Logo(174) } }
Spacer(Modifier.height(26.dp))
Text("কাছে কোনো চালক\nপাওয়া যায়নি", fontSize = 29.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
Spacer(Modifier.height(14.dp)); Text("১.৫ কিমির মধ্যে এখন কোনো চালক\nonline নেই", color = Color.Gray, fontSize = 17.sp, textAlign = TextAlign.Center)
Spacer(Modifier.height(32.dp))
Button(onAbar, Modifier.fillMaxWidth().height(66.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B9A4A))) {
Text("↻  আবার খুঁজুন", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(16.dp))
Box(Modifier.fillMaxWidth().height(62.dp).background(Color.White, RoundedCornerShape(18.dp)).border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(18.dp)).clickable { onHome() }, contentAlignment = Alignment.Center) {
Text("🏠  Home এ ফিরুন", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(16.dp)) } }
@Composable fun JatriHomeScreen(onLogout: () -> Unit) {
val context = LocalContext.current
var page by remember { mutableStateOf("home") }; var pickup by remember { mutableStateOf("") }
var destination by remember { mutableStateOf("") }
var myLat by remember { mutableStateOf(0.0) }; var myLon by remember { mutableStateOf(0.0) }
fun gpsNao() { pickup = "Location khujchi..."; locationNao(context) { lat, lon -> myLat = lat; myLon = lon; elakarNamNao(lat, lon) { pickup = it } } }
val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
if (granted) gpsNao() else Toast.makeText(context, "Location permission na dile GPS cholbe na", Toast.LENGTH_LONG).show() }
if (page == "ad30") { AdScreen(30) { page = "home" }; return }
if (page == "msg") { MessageScreen(false, "মোঃ রহিম উদ্দিন") { page = "paisi" }; return }
Column(Modifier.fillMaxSize().background(Color.White)) {
Header { page = "notification" }
Box(Modifier.weight(1f).fillMaxWidth()) { when (page) {
"home" -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
BannerAd(); Spacer(Modifier.height(18.dp))
Column(Modifier.fillMaxWidth().background(Color(0xFFE3F4E8), RoundedCornerShape(22.dp)).padding(vertical = 26.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
Box(Modifier.size(54.dp).background(Color(0xFFBFE8CC), CircleShape), contentAlignment = Alignment.Center) {
Box(Modifier.size(22.dp).background(Color(0xFF00C853), CircleShape)) }
Spacer(Modifier.height(16.dp)); Text("আপনার ১.৫ কিমির মধ্যে", fontSize = 20.sp, textAlign = TextAlign.Center)
Spacer(Modifier.height(6.dp)); Text("৫ জন চালক online আছে", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Sobuj, textAlign = TextAlign.Center) }
Spacer(Modifier.height(18.dp))
OutlinedTextField(pickup, { pickup = it }, placeholder = { Text("আপনি কোথায় আছেন (না লিখলেও হবে)", color = Color.Gray) },
leadingIcon = { Text("📍", fontSize = 20.sp) },
trailingIcon = { Text("◎", fontSize = 26.sp, color = Color.Gray, modifier = Modifier.clickable {
if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) gpsNao()
else permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }.padding(6.dp)) },
modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
Spacer(Modifier.height(14.dp))
OutlinedTextField(destination, { destination = it }, placeholder = { Text("কোথায় যাবেন (না লিখলেও হবে)", color = Color.Gray) },
leadingIcon = { Text("🚩", fontSize = 20.sp) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
Spacer(Modifier.height(18.dp))
Button({ page = "khujchi" }, Modifier.fillMaxWidth().height(66.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B9A4A))) {
Text("রিক্সা খুঁজুন  🔍", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(16.dp)) }
"khujchi" -> KhujchiScreen(if (pickup == "Location khujchi...") "" else pickup, destination, { page = "home" }, { page = "painai" }, { page = "paisi" })
"paisi" -> ChalokPaisiScreen({ page = "ad30" }, { page = "home" }, { page = "msg" })
"painai" -> ChalokPaiNaiScreen({ page = "khujchi" }, { page = "home" })
"notification" -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Text("🔔 Notification", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sobuj)
Spacer(Modifier.height(16.dp)); Text("App er offer ar khobor ekhane asbe", fontSize = 17.sp, color = Color.Gray) }
"trips" -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Text("Trip List", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sobuj)
Spacer(Modifier.height(16.dp)); Text("Ekhono kono trip nai", color = Color.Gray) }
"payment" -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Text("Payment", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sobuj)
Spacer(Modifier.height(16.dp)); Text("Payment ekhane asbe", color = Color.Gray) }
else -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Text("Profile", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sobuj); Spacer(Modifier.height(30.dp))
Button(onLogout, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) { Text("Logout", color = Color.White) } } } }
Row(Modifier.fillMaxWidth().background(Color.White).padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
Text("🏠\nHome", color = if (page == "home" || page == "khujchi" || page == "painai" || page == "paisi") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "home" }.padding(6.dp))
Text("🕐\nTrip List", color = if (page == "trips") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "trips" }.padding(6.dp))
Text("💳\nPayment", color = if (page == "payment") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "payment" }.padding(6.dp))
Text("👤\nProfile", color = if (page == "profile") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "profile" }.padding(6.dp)) } } }
@Composable fun BookingRequestScreen(onAccept: () -> Unit, onReject: () -> Unit) {
var second by remember { mutableStateOf(20) }
LaunchedEffect(Unit) { while (second > 0) { delay(1000); second-- }; onReject() }
Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(24.dp))
Text("🔔 নতুন Booking!", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Sobuj)
Spacer(Modifier.height(20.dp))
Image(painterResource(R.drawable.jatri), "jatri", contentScale = ContentScale.Crop, modifier = Modifier.size(110.dp).clip(CircleShape).border(4.dp, Sobuj, CircleShape))
Spacer(Modifier.height(14.dp)); Text("মোঃ সাকিব হাসান", fontSize = 23.sp, fontWeight = FontWeight.Bold)
Spacer(Modifier.height(6.dp)); Text("আপনার থেকে ৩০০ মিটার দূরে", fontSize = 17.sp, color = Color.Gray)
Spacer(Modifier.height(20.dp))
Column(Modifier.fillMaxWidth().background(Color(0xFFF5F7F8), RoundedCornerShape(18.dp)).padding(18.dp)) {
Text("📍  যাত্রী আছেন: সান্তাহার মোড়", fontSize = 18.sp)
Spacer(Modifier.height(12.dp)); Text("🚩  যাবেন: নওগাঁ বাস স্ট্যান্ড", fontSize = 18.sp) }
Spacer(Modifier.height(22.dp))
Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
Canvas(Modifier.fillMaxSize()) {
drawCircle(Color(0xFFDFF3E4), size.minDimension / 2)
drawArc(Color(0xFF0B9A4A), -90f, 360f * second / 20f, false, Offset(8f, 8f), Size(size.width - 16f, size.height - 16f), style = Stroke(14f, cap = StrokeCap.Round)) }
Text(second.toString(), fontSize = 34.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(24.dp))
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
Button(onAccept, Modifier.weight(1f).height(70.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B9A4A))) {
Text("✓ গ্রহণ করুন", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold) }
Button(onReject, Modifier.weight(1f).height(70.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
Text("✕ বাতিল", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold) } }
Spacer(Modifier.height(16.dp)) } }
@Composable fun ChalokMapScreen(onSesh: () -> Unit, onMsg: () -> Unit) {
Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(16.dp)); MapBox(true); Spacer(Modifier.height(16.dp))
Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(18.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
Image(painterResource(R.drawable.jatri), "jatri", contentScale = ContentScale.Crop, modifier = Modifier.size(66.dp).clip(CircleShape).border(3.dp, Sobuj, CircleShape))
Spacer(Modifier.width(12.dp))
Column(Modifier.weight(1f)) { Text("মোঃ সাকিব হাসান", fontSize = 19.sp, fontWeight = FontWeight.Bold)
Text("📱 01812-345678", fontSize = 15.sp, color = Color.Gray)
Text("📍 সান্তাহার মোড়  🚩 নওগাঁ বাস স্ট্যান্ড", fontSize = 14.sp, color = Color.Gray) } }
Spacer(Modifier.height(14.dp)); CallMsgSos("01812345678", onMsg); Spacer(Modifier.height(18.dp))
Button(onSesh, Modifier.fillMaxWidth().height(68.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B9A4A))) {
Text("যাত্রা শেষ করুন", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(16.dp)) } }
@Composable fun ChalokHomeScreen(onLogout: () -> Unit) {
var page by remember { mutableStateOf("home") }
var online by remember { mutableStateOf(false) }
var onlineSecond by remember { mutableStateOf(0) }
var tripCount by remember { mutableStateOf(0) }
LaunchedEffect(online) { while (online) { delay(1000); onlineSecond++ } }
LaunchedEffect(online, page) {
if (online && page == "home") { delay(3000); if (online && page == "home") page = "booking" } }
if (page == "ad5") { AdScreen(5) { tripCount++; page = "home" }; return }
if (page == "msg") { MessageScreen(true, "মোঃ সাকিব হাসান") { page = "map" }; return }
Column(Modifier.fillMaxSize().background(Color.White)) {
Header { page = "notification" }
Box(Modifier.weight(1f).fillMaxWidth()) { when (page) {
"booking" -> BookingRequestScreen({ page = "map" }, { page = "home" })
"map" -> ChalokMapScreen({ page = "ad5" }, { page = "msg" })
"notification" -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Text("🔔 Notification", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sobuj)
Spacer(Modifier.height(16.dp)); Text("App er offer ar khobor ekhane asbe", fontSize = 17.sp, color = Color.Gray) }
"mission" -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Text("Mission", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sobuj)
Spacer(Modifier.height(16.dp)); Text("Mission pore asbe", color = Color.Gray) }
"bonus" -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Text("Bonus", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sobuj)
Spacer(Modifier.height(16.dp)); Text("Bonus pore asbe", color = Color.Gray) }
"trips" -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Text("Trips", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sobuj)
Spacer(Modifier.height(16.dp)); Text("Ekhono kono trip nai", color = Color.Gray) }
"profile" -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Text("Profile", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Sobuj); Spacer(Modifier.height(30.dp))
Button(onLogout, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) { Text("Logout", color = Color.White) } }
else -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(24.dp))
Column(Modifier.fillMaxWidth().background(if (online) Color(0xFFE3F4E8) else Color(0xFFFFE3E3), RoundedCornerShape(22.dp)).padding(vertical = 30.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
Text(if (online) "আপনি এখন Online আছেন" else "আপনি এখন Offline আছেন", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = if (online) Sobuj else Color.Red, textAlign = TextAlign.Center)
Spacer(Modifier.height(8.dp)); Text(if (online) "Booking asle ekhane dekhabe" else "Online hoile booking paben", color = Color.Gray, fontSize = 16.sp)
Spacer(Modifier.height(22.dp))
Switch(online, { online = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF0B9A4A), uncheckedThumbColor = Color.White, uncheckedTrackColor = Color.Red)) }
Spacer(Modifier.height(20.dp))
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
Column(Modifier.weight(1f).background(Color.White, RoundedCornerShape(18.dp)).border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(18.dp)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
Text("🛺", fontSize = 30.sp); Spacer(Modifier.height(8.dp))
Text("আজকের Trip", color = Color.Gray, fontSize = 15.sp)
Text(tripCount.toString(), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Sobuj) }
Column(Modifier.weight(1f).background(Color.White, RoundedCornerShape(18.dp)).border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(18.dp)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
Text("🕐", fontSize = 30.sp); Spacer(Modifier.height(8.dp))
Text("Online সময়", color = Color.Gray, fontSize = 15.sp)
Text((onlineSecond / 3600).toString() + ":" + ((onlineSecond % 3600) / 60).toString().padStart(2, '0') + ":" + (onlineSecond % 60).toString().padStart(2, '0'), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Sobuj) } }
Spacer(Modifier.height(16.dp)) } } }
Row(Modifier.fillMaxWidth().background(Color.White).padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
Text("🏠\nHome", color = if (page == "home" || page == "booking" || page == "map") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "home" }.padding(6.dp))
Text("🎯\nMission", color = if (page == "mission") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "mission" }.padding(6.dp))
Text("🎁\nBonus", color = if (page == "bonus") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "bonus" }.padding(6.dp))
Text("🕐\nTrips", color = if (page == "trips") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "trips" }.padding(6.dp))
Text("👤\nProfile", color = if (page == "profile") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "profile" }.padding(6.dp)) } } }
