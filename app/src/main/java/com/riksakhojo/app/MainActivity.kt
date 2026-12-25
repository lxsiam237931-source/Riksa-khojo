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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("riksa_khojo", Context.MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(background = Color.White, surface = Color.White, onBackground = Color.Black, onSurface = Color.Black)) {
                var user by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser) }
                var role by remember { mutableStateOf(prefs.getString("role", "") ?: "") }
                var profileDone by remember { mutableStateOf(prefs.getBoolean("profileDone", false)) }
                if (user == null) {
                    LoginScreen { user = FirebaseAuth.getInstance().currentUser }
                } else if (role.isBlank()) {
                    RoleSelectScreen {
                        role = it
                        prefs.edit().putString("role", it).apply()
                    }
                } else if (!profileDone) {
                    ProfileSetupScreen(role = role) { nam, number, bivag, jela, thana, selectedRole ->
                        prefs.edit()
                            .putString("nam", nam)
                            .putString("number", number)
                            .putString("bivag", bivag)
                            .putString("jela", jela)
                            .putString("thana", thana)
                            .putString("role", selectedRole)
                            .putBoolean("profileDone", true)
                            .apply()
                        profileDone = true
                    }
                } else {
                    JatriHomeScreen(
                        onLogout = {
                            FirebaseAuth.getInstance().signOut()
                            prefs.edit().clear().apply()
                            user = null
                            role = ""
                            profileDone = false
                        }
                    )
                }
            }
        }
    }
}

fun locationNao(context: Context, onLocation: (Double, Double) -> Unit) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
    var bestAccuracy = Float.MAX_VALUE
    var paisi = false
    val listener = object : android.location.LocationListener {
        override fun onLocationChanged(loc: android.location.Location) {
            if (loc.accuracy < bestAccuracy) {
                bestAccuracy = loc.accuracy
                paisi = true
                onLocation(loc.latitude, loc.longitude)
            }
            if (loc.accuracy <= 20f) {
                lm.removeUpdates(this)
            }
        }
    }
    try {
        val providers = mutableListOf<String>()
        if (android.os.Build.VERSION.SDK_INT >= 31 && lm.allProviders.contains(android.location.LocationManager.FUSED_PROVIDER)) {
            providers.add(android.location.LocationManager.FUSED_PROVIDER)
        }
        if (lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)) {
            providers.add(android.location.LocationManager.GPS_PROVIDER)
        }
        if (lm.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)) {
            providers.add(android.location.LocationManager.NETWORK_PROVIDER)
        }
        providers.forEach { provider ->
            try {
                val last = lm.getLastKnownLocation(provider)
                if (last != null && last.accuracy < bestAccuracy && System.currentTimeMillis() - last.time < 120000) {
                    bestAccuracy = last.accuracy
                    paisi = true
                    onLocation(last.latitude, last.longitude)
                }
                lm.requestLocationUpdates(provider, 1000L, 0f, listener)
            } catch (e: Exception) {
            }
        }
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            lm.removeUpdates(listener)
            if (!paisi) {
                Toast.makeText(context, "Location pawa gelo na, baire giye abar click koro", Toast.LENGTH_LONG).show()
            }
        }, 30000)
    } catch (e: SecurityException) {
    } catch (e: Exception) {
    }
}

fun elakarNamNao(lat: Double, lon: Double, onResult: (String) -> Unit) {
    Thread {
        var nam = "আমার Location"
        try {
            val url = java.net.URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&zoom=18&addressdetails=1")
            val conn = url.openConnection() as java.net.HttpURLConnection
            conn.setRequestProperty("User-Agent", "RiksaKhojoApp")
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val text = conn.inputStream.bufferedReader().readText()
            val address = org.json.JSONObject(text).optJSONObject("address")
            if (address != null) {
                val keys = listOf("neighbourhood", "suburb", "quarter", "road", "hamlet", "village")
                val parts = keys.map { address.optString(it) }.filter { it.isNotBlank() }.distinct()
                if (parts.isNotEmpty()) nam = parts.take(2).joinToString(", ")
            }
        } catch (e: Exception) {
        }
        android.os.Handler(android.os.Looper.getMainLooper()).post { onResult(nam) }
    }.start()
}

@Composable
fun RoleSelectScreen(onSelect: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.White).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Riksa Khojo", color = Color(0xFF0B7A3E), fontSize = 38.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("আপনি কে?", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(40.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onSelect("jatri") }) {
                Image(painter = painterResource(id = R.drawable.jatri), contentDescription = "jatri", contentScale = ContentScale.Crop, modifier = Modifier.size(140.dp).clip(CircleShape))
                Spacer(Modifier.height(12.dp))
                Text("আমি যাত্রী", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B7A3E))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onSelect("chalok") }) {
                Image(painter = painterResource(id = R.drawable.chalok), contentDescription = "chalok", contentScale = ContentScale.Crop, modifier = Modifier.size(140.dp).clip(CircleShape))
                Spacer(Modifier.height(12.dp))
                Text("আমি চালক", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B7A3E))
            }
        }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
            val credential = GoogleAuthProvider.getCredential(account.idToken, null)
            FirebaseAuth.getInstance().signInWithCredential(credential).addOnCompleteListener { task ->
                loading = false
                if (task.isSuccessful) onLoginSuccess()
                else Toast.makeText(context, "Login hoilo na: ${task.exception?.message}", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            loading = false
            Toast.makeText(context, "Login hoilo na: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    Column(modifier = Modifier.fillMaxSize().background(Color.White).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Riksa Khojo", color = Color(0xFF0B7A3E), fontSize = 38.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("আপনার এলাকার রিক্সা, এক ক্লিকেই", color = Color.Gray, fontSize = 17.sp)
        Spacer(Modifier.height(60.dp))
        Button(onClick = {
            loading = true
            val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestIdToken(context.getString(R.string.default_web_client_id)).requestEmail().build()
            val client = GoogleSignIn.getClient(context, options)
            client.signOut().addOnCompleteListener { launcher.launch(client.signInIntent) }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B7A3E))) {
            Text(if (loading) "অপেক্ষা করুন..." else "Gmail দিয়ে Login", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(18.dp))
        Text("Login করলেই account তৈরি হয়ে যাবে", color = Color.Gray, fontSize = 14.sp)
    }
}

@Composable
fun ProfileSetupScreen(role: String, onSave: (String, String, String, String, String, String) -> Unit) {
    var nam by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var bivag by remember { mutableStateOf("") }
    var jela by remember { mutableStateOf("") }
    var thana by remember { mutableStateOf("") }
    var vul by remember { mutableStateOf("") }
    val bivagList = listOf("Dhaka", "Chattogram", "Rajshahi", "Khulna", "Barishal", "Sylhet", "Rangpur", "Mymensingh")
    Column(modifier = Modifier.fillMaxSize().background(Color.White).padding(20.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painter = painterResource(id = R.drawable.mishuk), contentDescription = "logo", modifier = Modifier.size(90.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Riksa Khojo", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A7A42))
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "আপনার তথ্য দিন", fontSize = 18.sp)
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(value = nam, onValueChange = { nam = it }, label = { Text("আপনার নাম") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("মোবাইল নম্বর") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "বিভাগ বাছুন", modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        bivagList.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { item ->
                    Button(onClick = { bivag = item }, modifier = Modifier.weight(1f).padding(4.dp), colors = ButtonDefaults.buttonColors(containerColor = if (bivag == item) Color(0xFF0A7A42) else Color.LightGray)) {
                        Text(text = item, color = if (bivag == item) Color.White else Color.Black)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(value = jela, onValueChange = { jela = it }, label = { Text("জেলা লিখুন") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(value = thana, onValueChange = { thana = it }, label = { Text("থানা লিখুন") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(modifier = Modifier.height(20.dp))
        if (vul.isNotEmpty()) {
            Text(text = vul, color = Color.Red)
            Spacer(modifier = Modifier.height(10.dp))
        }
        Button(onClick = {
            when {
                nam.isBlank() -> vul = "নাম লিখুন"
                number.length < 11 -> vul = "সঠিক মোবাইল নম্বর লিখুন"
                bivag.isBlank() -> vul = "বিভাগ বাছুন"
                jela.isBlank() -> vul = "জেলা লিখুন"
                thana.isBlank() -> vul = "থানা লিখুন"
                else -> { vul = ""; onSave(nam, number, bivag, jela, thana, role) }
            }
        }, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A7A42))) {
            Text(text = "সামনে যান", fontSize = 18.sp)
        }
    }
}

@Composable
fun JatriHomeScreen(onLogout: () -> Unit) {
    val context = LocalContext.current
    var page by remember { mutableStateOf("home") }
    var pickup by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var myLat by remember { mutableStateOf(24.7936) }
    var myLon by remember { mutableStateOf(88.9318) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            pickup = "Location khujchi..."
            locationNao(context) { lat, lon -> myLat = lat; myLon = lon; elakarNamNao(lat, lon) { pickup = it } }
        } else {
            Toast.makeText(context, "Location permission na dile GPS cholbe na", Toast.LENGTH_LONG).show()
        }
    }
    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painter = painterResource(id = R.drawable.mishuk), contentDescription = "logo", modifier = Modifier.size(52.dp))
            Spacer(Modifier.width(10.dp))
            Row(modifier = Modifier.weight(1f)) {
                Text("Riksa ", color = Color.Black, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Khojo", color = Color(0xFF0B7A3E), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Text("🔔", fontSize = 28.sp, modifier = Modifier.clickable { page = "notification" }.padding(8.dp))
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (page) {
                "home" -> Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
                    Box(modifier = Modifier.fillMaxWidth().height(70.dp).background(Color(0xFFE8F5EC), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                        Text("Banner Ad", color = Color.Gray, fontSize = 18.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(240.dp).background(Color(0xFFDFF2E4), RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp))) {
                        AsolMap(myLat, myLon)
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = {
                        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                            pickup = "Location khujchi..."
                            locationNao(context) { lat, lon -> myLat = lat; myLon = lon; elakarNamNao(lat, lon) { pickup = it } }
                        } else {
                            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE8F5EC))) {
                        Text("◎  আমার Location", color = Color(0xFF0B7A3E), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = pickup, onValueChange = { pickup = it }, label = { Text("আপনি কোথায় আছেন") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = destination, onValueChange = { destination = it }, label = { Text("কোথায় যাবেন") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { }, modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B7A3E))) {
                        Text("Book করো  →", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(16.dp))
                }
                "notification" -> Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    Text("🔔 Notification", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B7A3E))
                    Spacer(Modifier.height(16.dp))
                    Text("App er offer ar khobor ekhane asbe", fontSize = 17.sp, color = Color.Gray)
                }
                "trips" -> Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    Text("Trip List", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B7A3E))
                    Spacer(Modifier.height(16.dp))
                    Text("Ekhono kono trip nai", color = Color.Gray)
                }
                "payment" -> Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    Text("Payment", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B7A3E))
                    Spacer(Modifier.height(16.dp))
                    Text("Payment ekhane asbe", color = Color.Gray)
                }
                else -> Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    Text("Profile", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B7A3E))
                    Spacer(Modifier.height(30.dp))
                    Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
                        Text("Logout", color = Color.White)
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().background(Color.White).padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Text("🏠\nHome", color = if (page == "home") Color(0xFF0B7A3E) else Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { page = "home" }.padding(6.dp))
            Text("🕐\nTrip List", color = if (page == "trips") Color(0xFF0B7A3E) else Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { page = "trips" }.padding(6.dp))
            Text("💳\nPayment", color = if (page == "payment") Color(0xFF0B7A3E) else Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { page = "payment" }.padding(6.dp))
            Text("👤\nProfile", color = if (page == "profile") Color(0xFF0B7A3E) else Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { page = "profile" }.padding(6.dp))
        }
    }
}

@Composable
fun AsolMap(lat: Double, lon: Double) {
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            org.osmdroid.config.Configuration.getInstance().load(ctx, ctx.getSharedPreferences("osmdroid", 0))
            org.osmdroid.config.Configuration.getInstance().userAgentValue = ctx.packageName
            org.osmdroid.views.MapView(ctx).apply {
                val tileSource = org.osmdroid.tileprovider.tilesource.XYTileSource(
                    "CartoVoyager", 0, 20, 256, ".png",
                    arrayOf(
                        "https://a.basemaps.cartocdn.com/rastertiles/voyager/",
                        "https://b.basemaps.cartocdn.com/rastertiles/voyager/",
                        "https://c.basemaps.cartocdn.com/rastertiles/voyager/",
                        "https://d.basemaps.cartocdn.com/rastertiles/voyager/"
                    )
                )
                setTileSource(tileSource)
                setMultiTouchControls(true)
                zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                controller.setZoom(16.0)
                controller.setCenter(org.osmdroid.util.GeoPoint(lat, lon))
                val marker = org.osmdroid.views.overlay.Marker(this)
                marker.position = org.osmdroid.util.GeoPoint(lat, lon)
                marker.title = "আপনি এখানে"
                marker.setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_BOTTOM)
                overlays.add(marker)
                marker.showInfoWindow()
            }
        },
        update = { mapView ->
            val point = org.osmdroid.util.GeoPoint(lat, lon)
            mapView.controller.animateTo(point)
            val marker = mapView.overlays.firstOrNull() as? org.osmdroid.views.overlay.Marker
            marker?.position = point
            marker?.title = "আপনি এখানে"
            marker?.showInfoWindow()
            mapView.invalidate()
        },
        modifier = Modifier.fillMaxSize()
    )
}
