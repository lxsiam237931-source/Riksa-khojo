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
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.delay
import java.util.Locale
val Sobuj = Color(0xFF0B7A3E)
val GaroSobuj = Color(0xFF064E2B)
val HalkaSobuj = Color(0xFF0B9A4A)
val Sonali = Color(0xFFD4A017)
val Cream = Color(0xFFFFF8E7)
val CardBorder = Color(0xFFE8EDE9)
val Lal = Color(0xFFE31E24)
val HalkaLal = Color(0xFFFFE9E9)
val LightGreenBg = Color(0xFFE4F7EA)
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
fun vibrate2Second(context: Context) {
try {
if (android.os.Build.VERSION.SDK_INT >= 31) {
val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
vm.defaultVibrator.vibrate(android.os.VibrationEffect.createOneShot(500, android.os.VibrationEffect.DEFAULT_AMPLITUDE)) }
else {
@Suppress("DEPRECATION") val v = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
if (android.os.Build.VERSION.SDK_INT >= 26) v.vibrate(android.os.VibrationEffect.createOneShot(500, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
else @Suppress("DEPRECATION") v.vibrate(500) }
} catch (e: Exception) { } }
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
Logo(62); Spacer(Modifier.width(12.dp))
Column(Modifier.weight(1f)) {
Text(buildAnnotatedString {
withStyle(SpanStyle(Lal)) { append("Riksa ") }
withStyle(SpanStyle(Sobuj)) { append("Khojo") } }, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
Text("Find Mishuk Nearby", color = Color.Gray, fontSize = 13.sp) }
Box(Modifier.size(50.dp).shadow(6.dp, CircleShape).background(Color.White, CircleShape).clickable { onBell() }, contentAlignment = Alignment.Center) {
Icon(Icons.Filled.Notifications, "bell", tint = GaroSobuj, modifier = Modifier.size(26.dp))
Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(10.dp).background(Lal, CircleShape).border(2.dp, Color.White, CircleShape)) } } }
@Composable fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.background(if (selected) LightGreenBg else Color.Transparent, RoundedCornerShape(50)).clickable { onClick() }.padding(horizontal = 14.dp, vertical = 5.dp)) {
Icon(icon, label, tint = if (selected) Sobuj else Color(0xFF9AA5A0), modifier = Modifier.size(27.dp))
Text(label, color = if (selected) Sobuj else Color(0xFF9AA5A0), fontSize = 12.sp, fontWeight = FontWeight.Bold) } }
@Composable fun BottomBar(chalok: Boolean, page: String, onPage: (String) -> Unit) {
Column(Modifier.fillMaxWidth().shadow(10.dp).background(Color.White)) {
Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
NavItem(Icons.Filled.Home, "Home", page == "home" || page == "booking" || page == "map" || page == "khujchi" || page == "painai" || page == "paisi") { onPage("home") }
if (chalok) {
NavItem(Icons.Filled.EmojiEvents, "Mission", page == "mission") { onPage("mission") }
NavItem(Icons.Filled.CardGiftcard, "Bonus", page == "bonus") { onPage("bonus") }
NavItem(Icons.Filled.History, "Trips", page == "trips") { onPage("trips") } }
else {
NavItem(Icons.Filled.History, "Trip List", page == "trips") { onPage("trips") }
NavItem(Icons.Filled.Payment, "Payment", page == "payment") { onPage("payment") } }
NavItem(Icons.Filled.Person, "Profile", page == "profile") { onPage("profile") } } } }
@Composable fun RoleSelectScreen(onSelect: (String) -> Unit) {
Column(Modifier.fillMaxSize().background(Color.White).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
Text("Riksa Khojo", color = Sobuj, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
Spacer(Modifier.height(10.dp)); Text("আপনি কে?", fontSize = 24.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(40.dp))
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onSelect("jatri") }) {
Image(painterResource(R.drawable.jatri), "jatri", contentScale = ContentScale.Crop, modifier = Modifier.size(140.dp).shadow(8.dp, CircleShape).clip(CircleShape))
Spacer(Modifier.height(12.dp)); Text("আমি যাত্রী", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Sobuj) }
Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onSelect("chalok") }) {
Image(painterResource(R.drawable.chalok), "chalok", contentScale = ContentScale.Crop, modifier = Modifier.size(140.dp).shadow(8.dp, CircleShape).clip(CircleShape))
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
Text("Riksa Khojo", color = Sobuj, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
Spacer(Modifier.height(10.dp)); Text("আপনার এলাকার রিক্সা, এক ক্লিকেই", color = Color.Gray, fontSize = 17.sp); Spacer(Modifier.height(60.dp))
Button(onClick = { loading = true
val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestIdToken(context.getString(R.string.default_web_client_id)).requestEmail().build()
val client = GoogleSignIn.getClient(context, options)
client.signOut().addOnCompleteListener { launcher.launch(client.signInIntent) } },
enabled = !loading, modifier = Modifier.fillMaxWidth().height(58.dp).shadow(6.dp, RoundedCornerShape(16.dp)), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Sobuj)) {
Text(if (loading) "অপেক্ষা করুন..." else "Gmail দিয়ে Login", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(18.dp)); Text("Login করলেই account তৈরি হয়ে যাবে", color = Color.Gray, fontSize = 14.sp) } }
@Composable fun ProfileSetupScreen(role: String, onSave: (String, String, String, String, String, String) -> Unit) {
var nam by remember { mutableStateOf("") }; var number by remember { mutableStateOf("") }
var bivag by remember { mutableStateOf("") }; var jela by remember { mutableStateOf("") }
var thana by remember { mutableStateOf("") }; var vul by remember { mutableStateOf("") }
val bivagList = listOf("Dhaka", "Chattogram", "Rajshahi", "Khulna", "Barishal", "Sylhet", "Rangpur", "Mymensingh")
Column(Modifier.fillMaxSize().background(Color.White).padding(20.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
Logo(90)
Spacer(Modifier.height(12.dp)); Text("Riksa Khojo", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Sobuj)
Spacer(Modifier.height(8.dp)); Text("আপনার তথ্য দিন", fontSize = 18.sp); Spacer(Modifier.height(24.dp))
OutlinedTextField(nam, { nam = it }, label = { Text("আপনার নাম") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp))
Spacer(Modifier.height(12.dp))
OutlinedTextField(number, { number = it }, label = { Text("মোবাইল নম্বর") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
Spacer(Modifier.height(12.dp)); Text("বিভাগ বাছুন", Modifier.fillMaxWidth()); Spacer(Modifier.height(8.dp))
bivagList.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth()) { row.forEach { item ->
Button({ bivag = item }, Modifier.weight(1f).padding(4.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = if (bivag == item) Sobuj else Color(0xFFF0F3F1))) {
Text(item, color = if (bivag == item) Color.White else Color.Black) } } } }
Spacer(Modifier.height(12.dp))
OutlinedTextField(jela, { jela = it }, label = { Text("জেলা লিখুন") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp))
Spacer(Modifier.height(12.dp))
OutlinedTextField(thana, { thana = it }, label = { Text("থানা লিখুন") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp))
Spacer(Modifier.height(20.dp))
if (vul.isNotEmpty()) { Text(vul, color = Color.Red); Spacer(Modifier.height(10.dp)) }
Button(onClick = { when {
nam.isBlank() -> vul = "নাম লিখুন"; number.length < 11 -> vul = "সঠিক মোবাইল নম্বর লিখুন"
bivag.isBlank() -> vul = "বিভাগ বাছুন"; jela.isBlank() -> vul = "জেলা লিখুন"; thana.isBlank() -> vul = "থানা লিখুন"
else -> { vul = ""; onSave(nam, number, bivag, jela, thana, role) } } },
modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Sobuj)) { Text("সামনে যান", fontSize = 18.sp) } } }
@Composable fun BannerAd() {
Box(Modifier.fillMaxWidth().height(64.dp).shadow(5.dp, RoundedCornerShape(16.dp)).background(Color.White, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
Text("Banner Ad", color = Color.Gray, fontSize = 16.sp) } }
@Composable fun MapBox(amiChalok: Boolean, height: Int = 260) {
Box(Modifier.fillMaxWidth().height(height.dp).background(Color(0xFFE8F5E9))) {
Canvas(Modifier.fillMaxSize()) {
drawLine(Color.White, Offset(0f, size.height * 0.35f), Offset(size.width, size.height * 0.55f), 36f)
drawLine(Color.White, Offset(size.width * 0.3f, 0f), Offset(size.width * 0.55f, size.height), 36f)
drawLine(Color.White, Offset(0f, size.height * 0.8f), Offset(size.width, size.height * 0.75f), 28f)
drawLine(HalkaSobuj, Offset(size.width * 0.25f, size.height * 0.72f), Offset(size.width * 0.72f, size.height * 0.3f), 8f) }
Column(Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = 70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
if (amiChalok) Logo(54) else Box(Modifier.size(22.dp).background(Color.Blue, CircleShape).border(3.dp, Color.White, CircleShape))
Text("আপনি", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
Column(Modifier.align(Alignment.TopEnd).padding(end = 44.dp, top = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
if (amiChalok) Box(Modifier.size(22.dp).background(Color.Blue, CircleShape).border(3.dp, Color.White, CircleShape)) else Logo(54)
Text(if (amiChalok) "যাত্রী" else "চালক আসছে", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Sobuj) } } }
@Composable fun GolButton(icon: ImageVector, label: String, rong: Color, iconRong: Color, onClick: () -> Unit) {
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Box(Modifier.size(62.dp).shadow(7.dp, CircleShape).background(Brush.linearGradient(listOf(rong, rong.copy(alpha = 0.75f))), CircleShape).border(2.dp, Sonali, CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
Icon(icon, label, tint = iconRong, modifier = Modifier.size(29.dp)) }
Spacer(Modifier.height(6.dp)); Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold) } }
@Composable fun CallMsgSos(number: String, onMsg: () -> Unit) {
val context = LocalContext.current
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
GolButton(Icons.Filled.Phone, "কল", GaroSobuj, Sonali) {
context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + number))) }
GolButton(Icons.Filled.Chat, "Message", Color(0xFF0D3B8C), Color.White) { onMsg() }
GolButton(Icons.Filled.Shield, "SOS", Color(0xFFB71C1C), Color.White) {
context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:999"))) } } }
@OptIn(ExperimentalFoundationApi::class)
@Composable fun MessageScreen(amiChalok: Boolean, nam: String, onBack: () -> Unit) {
val context = LocalContext.current
var msgs by remember { mutableStateOf(listOf("আমি মোড়ে দাঁড়িয়ে আছি" to false, "চলে আসছি, একটু দাঁড়ান" to true)) }
var lekha by remember { mutableStateOf("") }
var hint by remember { mutableStateOf(false) }
var tts by remember { mutableStateOf<TextToSpeech?>(null) }
DisposableEffect(Unit) {
tts = TextToSpeech(context) { status -> if (status == TextToSpeech.SUCCESS) tts?.language = Locale("bn", "BD") }
onDispose { tts?.stop(); tts?.shutdown() } }
Column(Modifier.fillMaxSize().background(Cream)) {
Row(Modifier.fillMaxWidth().background(Color.White).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.ArrowBack, "back", tint = GaroSobuj, modifier = Modifier.size(28.dp).clickable { onBack() })
Spacer(Modifier.width(10.dp))
Image(painterResource(if (amiChalok) R.drawable.jatri else R.drawable.chalok), "pic", contentScale = ContentScale.Crop, modifier = Modifier.size(50.dp).clip(CircleShape).border(2.dp, Sonali, CircleShape))
Spacer(Modifier.width(10.dp))
Column { Text(nam, fontSize = 18.sp, fontWeight = FontWeight.Bold)
Row(verticalAlignment = Alignment.CenterVertically) {
Box(Modifier.size(9.dp).background(HalkaSobuj, CircleShape)); Spacer(Modifier.width(5.dp))
Text("online", color = Sobuj, fontSize = 13.sp) } } }
Box(Modifier.fillMaxWidth().height(2.dp).background(Sonali))
Column(Modifier.weight(1f).fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState())) {
msgs.forEach { (text, amar) ->
Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = if (amar) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
if (amar) { Icon(Icons.Filled.VolumeUp, "shuno", tint = Color(0xFF1565C0), modifier = Modifier.size(30.dp).clickable { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "msg") }); Spacer(Modifier.width(8.dp)) }
Box(Modifier.shadow(3.dp, RoundedCornerShape(16.dp)).background(if (amar) Color(0xFFDFF3E4) else Color.White, RoundedCornerShape(16.dp)).padding(14.dp)) {
Text(text, fontSize = 17.sp) }
if (!amar) { Spacer(Modifier.width(8.dp)); Icon(Icons.Filled.VolumeUp, "shuno", tint = Color(0xFF1565C0), modifier = Modifier.size(30.dp).clickable { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "msg") }) } } } }
if (amiChalok) Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
listOf("কোথায় আছেন?", "চলে আসছি, একটু দাঁড়ান", "আপনি কই আছেন, জায়গার নাম বলেন").forEach { ready ->
Box(Modifier.fillMaxWidth().padding(vertical = 5.dp).shadow(3.dp, RoundedCornerShape(16.dp)).background(Color.White, RoundedCornerShape(16.dp)).border(2.dp, Sobuj, RoundedCornerShape(16.dp)).clickable { msgs = msgs + (ready to true) }.padding(15.dp), contentAlignment = Alignment.Center) {
Text(ready, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Sobuj) } } }
if (hint) Text("চেপে ধরে কথা বলুন", Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center, color = GaroSobuj, fontWeight = FontWeight.Bold, fontSize = 16.sp)
Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
OutlinedTextField(lekha, { lekha = it }, placeholder = { Text("Message লিখুন...") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(26.dp),
colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White))
Spacer(Modifier.width(10.dp))
Box(Modifier.size(56.dp).shadow(5.dp, CircleShape).background(HalkaSobuj, CircleShape).clickable {
if (lekha.isNotBlank()) { msgs = msgs + (lekha to true); lekha = "" } }, contentAlignment = Alignment.Center) {
Icon(Icons.Filled.Send, "send", tint = Color.White, modifier = Modifier.size(26.dp)) }
Spacer(Modifier.width(10.dp))
Box(Modifier.size(56.dp).shadow(5.dp, CircleShape).background(Color(0xFF1565C0), CircleShape).combinedClickable(
onClick = { hint = true },
onLongClick = { hint = false; Toast.makeText(context, "Voice record Firebase setup er somoy chalu hobe", Toast.LENGTH_LONG).show() }),
contentAlignment = Alignment.Center) {
Icon(Icons.Filled.Mic, "mic", tint = Color.White, modifier = Modifier.size(28.dp)) } } } }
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
val transition = rememberInfiniteTransition(label = "")
val rotation by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "")
val pulse by transition.animateFloat(0.82f, 1.08f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "")
Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFDFF5E5), LightGreenBg, Color(0xFFF2FFF6)))).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(24.dp))
Box(Modifier.size(290.dp), contentAlignment = Alignment.Center) {
listOf(280, 232, 190).forEachIndexed { i, size ->
Box(Modifier.size((size * pulse).dp).border(2.dp, HalkaSobuj.copy(alpha = 0.38f - i * 0.1f), CircleShape)) }
Canvas(Modifier.size(158.dp).rotate(rotation)) {
drawArc(HalkaSobuj, -90f, 115f, false, style = Stroke(17f, cap = StrokeCap.Round)) }
Box(Modifier.size(132.dp).shadow(12.dp, CircleShape).background(Color.White, CircleShape).clickable { onDemoAccept() }, contentAlignment = Alignment.Center) { Logo(116) } }
Spacer(Modifier.height(10.dp))
Text("0:" + second.toString().padStart(2, '0'), fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
Spacer(Modifier.height(6.dp)); Text("কাছের চালক খুঁজছি...", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
Spacer(Modifier.height(10.dp))
Text("📍 " + kmList[dhap] + " কিমির মধ্যে খুঁজছি", fontSize = 16.sp, color = GaroSobuj, fontWeight = FontWeight.Bold,
modifier = Modifier.background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 7.dp))
if (pickup.isNotBlank() || destination.isNotBlank()) {
Spacer(Modifier.height(22.dp))
Column(Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(16.dp)).background(Color.White, RoundedCornerShape(16.dp)).padding(18.dp)) {
if (pickup.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.LocationOn, "pickup", tint = Sobuj); Spacer(Modifier.width(8.dp)); Text("আপনি: " + pickup, fontSize = 17.sp) }
if (pickup.isNotBlank() && destination.isNotBlank()) Spacer(Modifier.height(10.dp))
if (destination.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.Flag, "dest", tint = Lal); Spacer(Modifier.width(8.dp)); Text("যাবেন: " + destination, fontSize = 17.sp) } } }
Spacer(Modifier.height(26.dp))
Box(Modifier.fillMaxWidth(0.78f).height(60.dp).shadow(6.dp, RoundedCornerShape(18.dp)).background(Color.White, RoundedCornerShape(18.dp)).border(2.dp, Lal, RoundedCornerShape(18.dp)).clickable { onCancel() }, contentAlignment = Alignment.Center) {
Text("বাতিল করুন", color = Lal, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold) }
Spacer(Modifier.height(16.dp)) } }
@Composable fun TripSheet(amiChalok: Boolean, onMsg: () -> Unit, buttonText: String, onButton: () -> Unit, secondButton: String, onSecond: () -> Unit) {
val context = LocalContext.current
var code by remember { mutableStateOf("") }
var codeMilse by remember { mutableStateOf(false) }
Column(Modifier.fillMaxSize()) {
Box(Modifier.weight(1f).fillMaxWidth()) {
MapBox(amiChalok, 900)
Column(Modifier.align(Alignment.TopCenter).padding(14.dp)) { BannerAd() } }
Column(Modifier.fillMaxWidth().shadow(12.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Cream, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))) {
Box(Modifier.fillMaxWidth().height(3.dp).background(Sonali))
Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
Row(verticalAlignment = Alignment.CenterVertically) {
Image(painterResource(if (amiChalok) R.drawable.jatri else R.drawable.chalok), "pic", contentScale = ContentScale.Crop,
modifier = Modifier.size(58.dp).clip(CircleShape).border(3.dp, Sonali, CircleShape))
Spacer(Modifier.width(12.dp))
Column(Modifier.weight(1f)) {
Text(if (amiChalok) "মোঃ সাকিব হাসান" else "মোঃ রহিম উদ্দিন", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
Row(verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.Phone, "phone", tint = Color.Gray, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp))
Text(if (amiChalok) "01812-345678" else "01712-345678", fontSize = 14.sp, color = Color.Gray)
if (!amiChalok) { Spacer(Modifier.width(10.dp)); Icon(Icons.Filled.Star, "star", tint = Sonali, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Text("4.8", fontSize = 14.sp, color = Color.Gray) } }
Row(verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.LocationOn, "pickup", tint = Sobuj, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp))
Text("সান্তাহার মোড়", fontSize = 13.sp, color = Color.Gray); Spacer(Modifier.width(10.dp))
Icon(Icons.Filled.Flag, "dest", tint = Color.Red, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp))
Text("নওগাঁ বাস স্ট্যান্ড", fontSize = 13.sp, color = Color.Gray) } }
if (!amiChalok) Column(horizontalAlignment = Alignment.CenterHorizontally) {
Text("কোড", fontSize = 12.sp, color = Color.Gray)
Text("৪ ৭ ২ ৯", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold) } }
Spacer(Modifier.height(14.dp))
if (amiChalok) {
Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
OutlinedTextField(code, { if (it.length <= 4) code = it.filter { c -> c.isDigit() } }, placeholder = { Text("Jatrir code bosan") },
modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(16.dp),
keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, focusedBorderColor = HalkaSobuj, unfocusedBorderColor = Sobuj))
Spacer(Modifier.width(10.dp))
Button({ if (code == "4729") { codeMilse = true; Toast.makeText(context, "Code milse, jatra suru", Toast.LENGTH_SHORT).show() }
else Toast.makeText(context, "Code mile nai", Toast.LENGTH_SHORT).show() },
Modifier.height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Sobuj)) {
Text("Code Milao", color = Color.White, fontWeight = FontWeight.Bold) } }
if (codeMilse) Text("✅ Code milse", color = Sobuj, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
Spacer(Modifier.height(14.dp)) }
CallMsgSos(if (amiChalok) "01812345678" else "01712345678", onMsg)
Spacer(Modifier.height(14.dp))
if (secondButton.isBlank())
Button({ if (amiChalok && !codeMilse) Toast.makeText(context, "Age jatrir code milan", Toast.LENGTH_SHORT).show() else onButton() },
Modifier.fillMaxWidth().height(56.dp).shadow(6.dp, RoundedCornerShape(16.dp)).border(2.dp, Sonali, RoundedCornerShape(16.dp)),
shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = GaroSobuj)) {
Text(buttonText, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false) }
else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
Button(onButton, Modifier.weight(1f).height(56.dp).shadow(6.dp, RoundedCornerShape(16.dp)).border(2.dp, Sonali, RoundedCornerShape(16.dp)),
shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = GaroSobuj)) {
Text(buttonText, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false) }
Button(onSecond, Modifier.weight(1f).height(56.dp).shadow(6.dp, RoundedCornerShape(16.dp)),
shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
Text(secondButton, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false) } } } } } }
@Composable fun PremiumCancelDialog(onStay: () -> Unit, onConfirm: () -> Unit) {
Dialog(onDismissRequest = onStay) {
Column(Modifier.fillMaxWidth().shadow(18.dp, RoundedCornerShape(30.dp)).background(Color.White, RoundedCornerShape(30.dp))
.border(2.dp, Brush.linearGradient(listOf(HalkaSobuj, Lal)), RoundedCornerShape(30.dp)).padding(24.dp),
horizontalAlignment = Alignment.CenterHorizontally) {
Box(Modifier.size(84.dp).shadow(10.dp, CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFF5252), Lal)), CircleShape), contentAlignment = Alignment.Center) {
Icon(Icons.Filled.Close, "cancel", tint = Color.White, modifier = Modifier.size(46.dp)) }
Spacer(Modifier.height(16.dp))
Text("Booking cancel hobe?", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
Spacer(Modifier.height(8.dp))
Text("রিক্সা না পেয়ে থাকলে booking cancel হয়ে home এ যাবেন", color = Color.Gray, fontSize = 16.sp, textAlign = TextAlign.Center)
Spacer(Modifier.height(22.dp))
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
OutlinedButton(onStay, Modifier.weight(1f).height(60.dp), shape = RoundedCornerShape(18.dp), border = BorderStroke(2.dp, HalkaSobuj)) {
Icon(Icons.Filled.Check, "stay", tint = Sobuj, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(4.dp))
Text("না, থাক", color = Sobuj, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false) }
Button(onConfirm, Modifier.weight(1f).height(60.dp).shadow(8.dp, RoundedCornerShape(18.dp)), shape = RoundedCornerShape(18.dp),
colors = ButtonDefaults.buttonColors(containerColor = Lal), contentPadding = PaddingValues(horizontal = 6.dp)) {
Icon(Icons.Filled.Close, "cancel", tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(4.dp))
Text("হ্যাঁ, cancel", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false) } } } } }
@Composable fun ChalokPaisiScreen(onPeyeGesi: () -> Unit, onPainai: () -> Unit, onMsg: () -> Unit) {
var confirm by remember { mutableStateOf(false) }
if (confirm) PremiumCancelDialog({ confirm = false }, { confirm = false; onPainai() })
TripSheet(false, onMsg, "রিক্সা পাইছি", onPeyeGesi, "রিক্সা পাইনাই") { confirm = true } }
@Composable fun ChalokPaiNaiScreen(onAbar: () -> Unit, onHome: () -> Unit) {
Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(30.dp))
Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
Box(Modifier.size(280.dp).background(Color(0xFFF1F9F3), CircleShape))
Box(Modifier.size(230.dp).border(2.dp, Color(0xFFDFF3E4), CircleShape))
Box(Modifier.size(190.dp).border(8.dp, Color(0xFF7ED492), CircleShape), contentAlignment = Alignment.Center) { Logo(174) } }
Spacer(Modifier.height(26.dp))
Text("কাছে কোনো চালক\nপাওয়া যায়নি", fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
Spacer(Modifier.height(14.dp)); Text("১.৫ কিমির মধ্যে এখন কোনো চালক\nonline নেই", color = Color.Gray, fontSize = 17.sp, textAlign = TextAlign.Center)
Spacer(Modifier.height(32.dp))
Button(onAbar, Modifier.fillMaxWidth().height(66.dp).shadow(5.dp, RoundedCornerShape(18.dp)), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = HalkaSobuj)) {
Icon(Icons.Filled.Refresh, "abar", tint = Color.White, modifier = Modifier.size(26.dp)); Spacer(Modifier.width(8.dp))
Text("আবার খুঁজুন", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(16.dp))
Row(Modifier.fillMaxWidth().height(62.dp).shadow(4.dp, RoundedCornerShape(18.dp)).background(Color.White, RoundedCornerShape(18.dp)).clickable { onHome() },
verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
Icon(Icons.Filled.Home, "home", tint = GaroSobuj, modifier = Modifier.size(26.dp)); Spacer(Modifier.width(8.dp))
Text("Home এ ফিরুন", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
Spacer(Modifier.height(16.dp)) } }
@Composable fun SimplePage(title: String, icon: ImageVector, text: String) {
Column(Modifier.fillMaxSize().padding(20.dp)) {
Row(verticalAlignment = Alignment.CenterVertically) {
Icon(icon, title, tint = Sobuj, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(10.dp))
Text(title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Sobuj) }
Spacer(Modifier.height(16.dp)); Text(text, fontSize = 17.sp, color = Color.Gray) } }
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
Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF2FFF6), Color.White, Color(0xFFFFF3F3))))) {
if (page != "paisi") Header { page = "notification" }
Box(Modifier.weight(1f).fillMaxWidth()) { when (page) {
"home" -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
BannerAd(); Spacer(Modifier.height(18.dp))
Box(Modifier.fillMaxWidth().shadow(12.dp, RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF00C853), GaroSobuj)), RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
Box(Modifier.padding(top = 18.dp).size(190.dp).background(Lal.copy(alpha = 0.35f), CircleShape))
Column(Modifier.padding(vertical = 24.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
Box(Modifier.size(104.dp).shadow(10.dp, CircleShape).background(Color.White, CircleShape), contentAlignment = Alignment.Center) { Logo(92) }
Spacer(Modifier.height(12.dp)); Text("আপনার ১.৫ কিমির মধ্যে", fontSize = 18.sp, color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
Spacer(Modifier.height(5.dp)); Text("৫ জন চালক online আছে", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
Spacer(Modifier.height(10.dp)); Box(Modifier.width(76.dp).height(4.dp).background(Lal, RoundedCornerShape(3.dp)))
Spacer(Modifier.height(12.dp))
Row { repeat(5) {
Box(Modifier.padding(horizontal = 5.dp).size(13.dp).background(Color(0xFF69F0AE), CircleShape).border(2.dp, Color.White, CircleShape)) } } } }
Spacer(Modifier.height(20.dp))
OutlinedTextField(pickup, { pickup = it }, placeholder = { Text("আপনি কোথায় আছেন (না লিখলেও হবে)", color = Color.Gray) },
leadingIcon = { Box(Modifier.size(42.dp).background(LightGreenBg, CircleShape), contentAlignment = Alignment.Center) {
Icon(Icons.Filled.LocationOn, "pickup", tint = Sobuj) } },
trailingIcon = { Icon(Icons.Filled.MyLocation, "gps", tint = Sobuj, modifier = Modifier.clickable {
if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) gpsNao()
else permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }.padding(6.dp)) },
modifier = Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(18.dp)), singleLine = true, shape = RoundedCornerShape(18.dp),
colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, focusedBorderColor = HalkaSobuj, unfocusedBorderColor = Color.Transparent))
Spacer(Modifier.height(14.dp))
OutlinedTextField(destination, { destination = it }, placeholder = { Text("কোথায় যাবেন (না লিখলেও হবে)", color = Color.Gray) },
leadingIcon = { Box(Modifier.size(42.dp).background(HalkaLal, CircleShape), contentAlignment = Alignment.Center) {
Icon(Icons.Filled.Flag, "dest", tint = Lal) } },
modifier = Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(18.dp)), singleLine = true, shape = RoundedCornerShape(18.dp),
colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, focusedBorderColor = Lal, unfocusedBorderColor = Color.Transparent))
Spacer(Modifier.height(20.dp))
Button({ page = "khujchi" }, Modifier.fillMaxWidth().height(68.dp).shadow(12.dp, RoundedCornerShape(20.dp)), shape = RoundedCornerShape(20.dp), colors = ButtonDefaults.buttonColors(containerColor = Lal)) {
Icon(Icons.Filled.Search, "search", tint = Color.White, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(10.dp))
Text("রিক্সা খুঁজুন", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold) }
Spacer(Modifier.height(16.dp)) }
"khujchi" -> KhujchiScreen(if (pickup == "Location khujchi...") "" else pickup, destination, { page = "home" }, { page = "painai" }, { page = "paisi" })
"paisi" -> ChalokPaisiScreen({ page = "ad30" }, { page = "home" }, { page = "msg" })
"painai" -> ChalokPaiNaiScreen({ page = "khujchi" }, { page = "home" })
"notification" -> SimplePage("Notification", Icons.Filled.Notifications, "App er offer ar khobor ekhane asbe")
"trips" -> SimplePage("Trip List", Icons.Filled.History, "Ekhono kono trip nai")
"payment" -> SimplePage("Payment", Icons.Filled.Payment, "Payment ekhane asbe")
else -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Row(verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.Person, "profile", tint = Sobuj, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(10.dp))
Text("Profile", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Sobuj) }
Spacer(Modifier.height(30.dp))
Button(onLogout, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) { Text("Logout", color = Color.White) } } } }
if (page != "paisi") BottomBar(false, page) { page = it } } }
@Composable fun BookingPopup(onAccept: () -> Unit, onReject: () -> Unit) {
var second by remember { mutableStateOf(20) }
LaunchedEffect(Unit) { while (second > 0) { delay(1000); second-- }; onReject() }
Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).padding(horizontal = 22.dp), contentAlignment = Alignment.Center) {
Column(Modifier.fillMaxWidth().shadow(18.dp, RoundedCornerShape(28.dp)).background(Color.White, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp))) {
Row(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(GaroSobuj, Sobuj))).padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.NotificationsActive, "booking", tint = Sonali, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(10.dp))
Text("নতুন Booking!", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
Box(Modifier.fillMaxWidth().height(3.dp).background(Sonali))
Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
Image(painterResource(R.drawable.jatri), "jatri", contentScale = ContentScale.Crop, modifier = Modifier.size(96.dp).shadow(8.dp, CircleShape).clip(CircleShape).border(3.dp, Sonali, CircleShape))
Spacer(Modifier.height(12.dp)); Text("মোঃ সাকিব হাসান", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
Spacer(Modifier.height(5.dp)); Text("আপনার থেকে ৩০০ মিটার দূরে", fontSize = 16.sp, color = Color.Gray)
Spacer(Modifier.height(18.dp))
Column(Modifier.fillMaxWidth().background(Cream, RoundedCornerShape(16.dp)).padding(16.dp)) {
Row(verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.LocationOn, "pickup", tint = Sobuj); Spacer(Modifier.width(8.dp)); Text("যাত্রী আছেন: সান্তাহার মোড়", fontSize = 17.sp) }
Spacer(Modifier.height(11.dp))
Row(verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.Flag, "dest", tint = Color.Red); Spacer(Modifier.width(8.dp)); Text("যাবেন: নওগাঁ বাস স্ট্যান্ড", fontSize = 17.sp) } }
Spacer(Modifier.height(18.dp))
Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
Box(Modifier.weight(1f).height(9.dp).background(Color(0xFFE3F4E8), RoundedCornerShape(5.dp))) {
Box(Modifier.fillMaxWidth(second / 20f).height(9.dp).background(Brush.horizontalGradient(listOf(Sonali, HalkaSobuj)), RoundedCornerShape(5.dp))) }
Spacer(Modifier.width(12.dp))
Box(Modifier.size(44.dp).border(3.dp, HalkaSobuj, CircleShape), contentAlignment = Alignment.Center) {
Text(second.toString(), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Sobuj) } }
Spacer(Modifier.height(20.dp))
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
Button(onAccept, Modifier.weight(1f).height(60.dp).shadow(6.dp, RoundedCornerShape(16.dp)).border(2.dp, Sonali, RoundedCornerShape(16.dp)),
shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = GaroSobuj), contentPadding = PaddingValues(horizontal = 6.dp)) {
Icon(Icons.Filled.Check, "accept", tint = Sonali, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(4.dp))
Text("গ্রহণ করুন", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false) }
Button(onReject, Modifier.weight(1f).height(60.dp), shape = RoundedCornerShape(16.dp),
colors = ButtonDefaults.buttonColors(containerColor = Color.White), border = BorderStroke(2.dp, Color.Red), contentPadding = PaddingValues(horizontal = 6.dp)) {
Icon(Icons.Filled.Close, "reject", tint = Color.Red, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(4.dp))
Text("বাতিল", color = Color.Red, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false) } } } } } }
@Composable fun StatCard(icon: ImageVector, label: String, value: String, modifier: Modifier) {
Column(modifier.shadow(6.dp, RoundedCornerShape(20.dp)).background(Color.White, RoundedCornerShape(20.dp)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
Box(Modifier.size(54.dp).background(Color(0xFFE3F4E8), CircleShape), contentAlignment = Alignment.Center) {
Icon(icon, label, tint = Sobuj, modifier = Modifier.size(30.dp)) }
Spacer(Modifier.height(10.dp)); Text(label, color = Color.Gray, fontSize = 15.sp)
Text(value, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Sobuj) } }
@Composable fun PowerButton3D(online: Boolean, onToggle: () -> Unit) {
val context = LocalContext.current
val interaction = remember { MutableInteractionSource() }
val pressed by interaction.collectIsPressedAsState()
val scale by animateFloatAsState(if (pressed) 0.90f else 1f, label = "scale")
val uthano by animateFloatAsState(if (pressed) 2f else 14f, label = "shadow")
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
Box(Modifier.size(104.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape))
Box(Modifier.offset(y = if (pressed) 4.dp else (-4).dp).scale(scale).size(96.dp)
.shadow(uthano.dp, CircleShape)
.background(Brush.radialGradient(
if (online) listOf(Color(0xFF69F0AE), HalkaSobuj, GaroSobuj)
else listOf(Color(0xFFFF8A80), Color(0xFFE53935), Color(0xFF7A0B0B)),
center = Offset(120f, 90f), radius = 260f), CircleShape)
.border(4.dp, Brush.linearGradient(listOf(Color(0xFFFFE082), Sonali, Color(0xFF8D6E00))), CircleShape)
.clickable(interactionSource = interaction, indication = null) {
if (!online) vibrate2Second(context)
onToggle() }, contentAlignment = Alignment.Center) {
Box(Modifier.align(Alignment.TopCenter).padding(top = 10.dp).width(52.dp).height(24.dp)
.background(Color.White.copy(alpha = if (pressed) 0.10f else 0.28f), RoundedCornerShape(20.dp)))
Icon(Icons.Filled.PowerSettingsNew, "power", tint = Color.White, modifier = Modifier.size(50.dp)) } }
Spacer(Modifier.height(8.dp)); Text(if (online) "Online" else "Offline", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) } }
@Composable fun ChalokHomeContent(online: Boolean, onToggle: () -> Unit, tripCount: Int, onlineSecond: Int) {
Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(20.dp))
Row(Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(26.dp)).background(
if (online) Brush.linearGradient(listOf(GaroSobuj, Sobuj, HalkaSobuj)) else Brush.linearGradient(listOf(Color(0xFF7A0B0B), Color(0xFFB71C1C), Color(0xFFE53935))),
RoundedCornerShape(26.dp)).padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
Column(Modifier.weight(1f)) {
Text(if (online) "আপনি এখন\nOnline আছেন" else "আপনি এখন\nOffline আছেন", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 34.sp)
Spacer(Modifier.height(8.dp)); Text(if (online) "Booking আসলে এখানে দেখাবে" else "Online হইলে booking পাবেন", color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp)
Spacer(Modifier.height(14.dp)); Box(Modifier.width(80.dp).height(3.dp).background(Sonali, RoundedCornerShape(2.dp))) }
PowerButton3D(online, onToggle) }
Spacer(Modifier.height(20.dp))
Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
StatCard(Icons.Filled.ElectricRickshaw, "আজকের Trip", tripCount.toString(), Modifier.weight(1f))
StatCard(Icons.Filled.AccessTime, "Online সময়", (onlineSecond / 3600).toString() + ":" + ((onlineSecond % 3600) / 60).toString().padStart(2, '0') + ":" + (onlineSecond % 60).toString().padStart(2, '0'), Modifier.weight(1f)) }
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
Box(Modifier.fillMaxSize()) {
Column(Modifier.fillMaxSize().background(Color.White)) {
if (page != "map") Header { page = "notification" }
Box(Modifier.weight(1f).fillMaxWidth()) { when (page) {
"map" -> TripSheet(true, { page = "msg" }, "যাত্রা শেষ করুন", { page = "ad5" }, "") { }
"notification" -> SimplePage("Notification", Icons.Filled.Notifications, "App er offer ar khobor ekhane asbe")
"mission" -> SimplePage("Mission", Icons.Filled.EmojiEvents, "Mission pore asbe")
"bonus" -> SimplePage("Bonus", Icons.Filled.CardGiftcard, "Bonus pore asbe")
"trips" -> SimplePage("Trips", Icons.Filled.History, "Ekhono kono trip nai")
"profile" -> Column(Modifier.fillMaxSize().padding(20.dp)) {
Row(verticalAlignment = Alignment.CenterVertically) {
Icon(Icons.Filled.Person, "profile", tint = Sobuj, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(10.dp))
Text("Profile", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Sobuj) }
Spacer(Modifier.height(30.dp))
Button(onLogout, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) { Text("Logout", color = Color.White) } }
else -> ChalokHomeContent(online, { online = !online }, tripCount, onlineSecond) } }
if (page != "map") BottomBar(true, page) { page = it } }
if (page == "booking") BookingPopup({ page = "map" }, { page = "home" }) } }
