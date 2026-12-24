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
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var user by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser) }
                if (user == null) {
                    LoginScreen { user = FirebaseAuth.getInstance().currentUser }
                } else {
                    HomeScreen(
                        name = user?.displayName ?: "",
                        email = user?.email ?: "",
                        onLogout = {
                            FirebaseAuth.getInstance().signOut()
                            user = null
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
            .background(Color(0xFF0B7A3E))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Riksa Khojo", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("আপনার এলাকার রিক্সা, এক ক্লিকেই", color = Color.White, fontSize = 17.sp)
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
            colors = ButtonDefaults.buttonColors(containerColor = Color.White)
        ) {
            Text(
                if (loading) "অপেক্ষা করুন..." else "Gmail দিয়ে Login",
                color = Color(0xFF0B7A3E),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(18.dp))
        Text("Login করলেই account তৈরি হয়ে যাবে", color = Color.White, fontSize = 14.sp)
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
