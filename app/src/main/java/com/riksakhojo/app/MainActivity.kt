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
    val listener = object : android.location.LocationListener {
        override fun onLocationChanged(loc: android.location.Location) {
            if (loc.accuracy < bestAccuracy) {
                bestAccuracy = loc.accuracy
                onLocation(loc.latitude, loc.longitude)
            }
            if (loc.accuracy <= 20f) {
                lm.removeUpdates(this)
            }
        }
    }
    try {
        if (lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)) {
            lm.requestLocationUpdates(android.location.LocationManager.GPS_PROVIDER, 1000L, 0f, listener)
        }
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            lm.removeUpdates(listener)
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
                Image(painter = painterResource(id = R.drawable.chalok),
