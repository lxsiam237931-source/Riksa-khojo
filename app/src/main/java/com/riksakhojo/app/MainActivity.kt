package com.riksakhojo.app
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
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
if (user == null) LoginScreen { user = FirebaseAuth.getInstance().currentUser }
else if (role.isBlank()) RoleSelectScreen { role = it; prefs.edit().putString("role", it).apply() }
else if (!done) ProfileSetupScreen(role) { n, num, b, j, t, r ->
prefs.edit().putString("nam", n).putString("number", num).putString("bivag", b).putString("jela", j).putString("thana", t).putString("role", r).putBoolean("profileDone", true).apply(); done = true }
else JatriHomeScreen { FirebaseAuth.getInstance().signOut(); prefs.edit().clear().apply(); user = null; role = ""; done = false }
}}}}}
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
Image(painterResource(R.drawable.mishuk), "logo", Modifier.size(90.dp))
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
@Composable fun KhujchiScreen(pickup: String, destination: String, onCancel: () -> Unit) {
var second by remember { mutableStateOf(20) }; var dhap by remember { mutableStateOf(0) }
val kmList = listOf("০.৫", "১", "১.৫")
LaunchedEffect(Unit) { while (true) { delay(1000); if (second > 0) second-- else { second = 20; if (dhap < 2) dhap++ } } }
Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
BannerAd(); Spacer(Modifier.height(34.dp))
Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
Canvas(Modifier.fillMaxSize()) {
drawCircle(Color(0xFFDFF3E4), size.minDimension / 2)
drawCircle(Color(0xFFBFE8CC), size.minDimension / 2.6f)
drawArc(Color(0xFF0B9A4A), -90f, 360f * second / 20f, false, Offset(14f, 14f), Size(size.width - 28f, size.height - 28f), style = Stroke(22f, cap = StrokeCap.Round)) }
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Image(painterResource(R.drawable.mishuk), "riksa", Modifier.size(150.dp))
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
@Composable fun JatriHomeScreen(onLogout: () -> Unit) {
val context = LocalContext.current
var page by remember { mutableStateOf("home") }; var pickup by remember { mutableStateOf("") }
var destination by remember { mutableStateOf("") }
var myLat by remember { mutableStateOf(0.0) }; var myLon by remember { mutableStateOf(0.0) }
fun gpsNao() { pickup = "Location khujchi..."; locationNao(context) { lat, lon -> myLat = lat; myLon = lon; elakarNamNao(lat, lon) { pickup = it } } }
val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
if (granted) gpsNao() else Toast.makeText(context, "Location permission na dile GPS cholbe na", Toast.LENGTH_LONG).show() }
Column(Modifier.fillMaxSize().background(Color.White)) {
Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
Image(painterResource(R.drawable.mishuk), "logo", Modifier.size(64.dp)); Spacer(Modifier.width(10.dp))
Row(Modifier.weight(1f)) { Text("Riksa ", fontSize = 30.sp, fontWeight = FontWeight.Bold); Text("Khojo", color = Sobuj, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
Box(Modifier.size(48.dp).background(Color(0xFFF2F2F2), CircleShape).clickable { page = "notification" }, contentAlignment = Alignment.Center) { Text("🔔", fontSize = 24.sp) } }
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
"khujchi" -> KhujchiScreen(if (pickup == "Location khujchi...") "" else pickup, destination) { page = "home" }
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
Text("🏠\nHome", color = if (page == "home" || page == "khujchi") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "home" }.padding(6.dp))
Text("🕐\nTrip List", color = if (page == "trips") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "trips" }.padding(6.dp))
Text("💳\nPayment", color = if (page == "payment") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "payment" }.padding(6.dp))
Text("👤\nProfile", color = if (page == "profile") Sobuj else Color.Gray, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.clickable { page = "profile" }.padding(6.dp)) } } }
