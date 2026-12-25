package com.riksakhojo.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(background = Color.White, surface = Color.White, onBackground = Color.Black, onSurface = Color.Black)) {
                var user by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser) }
var profileDone by remember { mutableStateOf(false) }
if (user == null) {
    LoginScreen { user = FirebaseAuth.getInstance().currentUser }
} else if (!profileDone) {
    ProfileSetupScreen { nam, number, bivag, jela, thana, role ->
        profileDone = true
    }
} else {
    HomeScreen(
        name = user?.displayName ?: "",
        email = user?.email ?: "",
        onLogout = {
            FirebaseAuth.getInstance().signOut()
            user = null
            profileDone = false
        }
    )
}
                }
            }
        }
    }


@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                .getResult(ApiException::class.java)
            val credential = GoogleAuthProvider.getCredential(account.idToken, null)
            FirebaseAuth.getInstance().signInWithCredential(credential)
                .addOnCompleteListener { task ->
                    loading = false
                    if (task.isSuccessful) {
                        onLoginSuccess()
                    } else {
                        Toast.makeText(context, "Login hoilo na: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        } catch (e: Exception) {
            loading = false
            Toast.makeText(context, "Login hoilo na: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Riksa Khojo", color =Color(0xFF0B7A3E), fontSize = 38.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("আপনার এলাকার রিক্সা, এক ক্লিকেই", color = Color.Gray, fontSize = 17.sp)
        Spacer(Modifier.height(60.dp))
        Button(
            onClick = {
                loading = true
                val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(context.getString(R.string.default_web_client_id))
                    .requestEmail()
                    .build()
                val client = GoogleSignIn.getClient(context, options)
                client.signOut().addOnCompleteListener {
                    launcher.launch(client.signInIntent)
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B7A3E))
        ) {
            Text(
                if (loading) "অপেক্ষা করুন..." else "Gmail দিয়ে Login",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(18.dp))
        Text("Login করলেই account তৈরি হয়ে যাবে", color = Color.Gray, fontSize = 14.sp)
    }
}

@Composable
fun HomeScreen(name: String, email: String, onLogout: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("স্বাগতম!", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B7A3E))
        Spacer(Modifier.height(10.dp))
        Text(name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(email, fontSize = 16.sp)
        Spacer(Modifier.height(40.dp))
        Button(onClick = onLogout) {
            Text("Logout")
        }
    }
}
@Composable
fun ProfileSetupScreen(
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var nam by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var bivag by remember { mutableStateOf("") }
    var jela by remember { mutableStateOf("") }
    var thana by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var vul by remember { mutableStateOf("") }

    val bivagList = listOf(
        "Dhaka", "Chattogram", "Rajshahi", "Khulna",
        "Barishal", "Sylhet", "Rangpur", "Mymensingh"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(painter = painterResource(id = R.drawable.ic_launcher_foreground), contentDescription = "logo", modifier = Modifier.size(90.dp))
Spacer(modifier = Modifier.height(12.dp))
           Text( text = "Riksa Khojo",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0A7A42)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "আপনার তথ্য দিন", fontSize = 18.sp)
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = nam,
            onValueChange = { nam = it },
            label = { Text("আপনার নাম") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = number,
            onValueChange = { number = it },
            label = { Text("মোবাইল নম্বর") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )
        Spacer(modifier = Modifier.height(12.dp))

        Text(text = "বিভাগ বাছুন", modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        bivagList.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { item ->
                    Button(
                        onClick = { bivag = item },
                        modifier = Modifier.weight(1f).padding(4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (bivag == item) Color(0xFF0A7A42) else Color.LightGray
                        )
                    ) {
                        Text(text = item, color = if (bivag == item) Color.White else Color.Black)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = jela,
            onValueChange = { jela = it },
            label = { Text("জেলা লিখুন") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = thana,
            onValueChange = { thana = it },
            label = { Text("থানা লিখুন") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(20.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { role = "jatri" },
                modifier = Modifier.weight(1f).height(70.dp).padding(end = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (role == "jatri") Color(0xFF0A7A42) else Color.LightGray
                )
            ) {
                Text(text = "আমি যাত্রী", fontSize = 18.sp, color = if (role == "jatri") Color.White else Color.Black)
            }
            Button(
                onClick = { role = "calok" },
                modifier = Modifier.weight(1f).height(70.dp).padding(start = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (role == "calok") Color(0xFF0A7A42) else Color.LightGray
                )
            ) {
                Text(text = "আমি চালক", fontSize = 18.sp, color = if (role == "driver") Color.White else Color.Black)
            }
        }
        Spacer(modifier = Modifier.height(20.dp))

        if (vul.isNotEmpty()) {
            Text(text = vul, color = Color.Red)
            Spacer(modifier = Modifier.height(10.dp))
        }

        Button(
            onClick = {
                when {
                    nam.isBlank() -> vul = "নাম লিখুন"
                    number.length < 11 -> vul = "সঠিক মোবাইল নম্বর লিখুন"
                    bivag.isBlank() -> vul = "বিভাগ বাছুন"
                    jela.isBlank() -> vul = "জেলা লিখুন"
                    thana.isBlank() -> vul = "থানা লিখুন"
                    role.isBlank() -> vul = "যাত্রী নাকি চালক বাছুন"
                    else -> {
                        vul = ""
                        onSave(nam, number, bivag, jela, thana, role)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A7A42))
        ) {
            Text(text = "সামনে যান", fontSize = 18.sp)
        }
    }
}
