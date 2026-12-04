package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.auth.REQUIRE_EMAIL_VERIFICATION
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.VerifyEmailScreen
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Firebase और Debug App Check इनिशियलाइजेशन
        FirebaseApp.initializeApp(this)
        val firebaseAppCheck = FirebaseAppCheck.getInstance()
        firebaseAppCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )

        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()

        setContent {
            var currentUser by remember { mutableStateOf(auth.currentUser) }
            var isVerified by remember { mutableStateOf(auth.currentUser?.isEmailVerified == true) }

            DisposableEffect(auth) {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUser = firebaseAuth.currentUser
                    isVerified = firebaseAuth.currentUser?.isEmailVerified == true
                }
                auth.addAuthStateListener(listener)
                onDispose {
                    auth.removeAuthStateListener(listener)
                }
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                val user = currentUser
                when {
                    // 1. यूजर लॉग-इन नहीं है -> Login/SignUp स्क्रीन दिखाएं
                    user == null -> {
                        AuthScreen(
                            db = db,
                            auth = auth,
                            onEmailVerifiedLogin = {
                                currentUser = auth.currentUser
                                isVerified = true
                            }
                        )
                    }

                    // 2. ईमेल वेरिफिकेशन बाकी है -> VerifyEmailScreen दिखाएं
                    REQUIRE_EMAIL_VERIFICATION && !isVerified -> {
                        VerifyEmailScreen(
                            email = user.email.orEmpty(),
                            auth = auth,
                            onEmailVerified = {
                                isVerified = true
                            },
                            onSignOut = {
                                auth.signOut()
                                currentUser = null
                                isVerified = false
                            }
                        )
                    }

                    // 3. यूजर लॉग-इन और वेरिफाइड है -> मुख्य ऐप स्क्रीन
                    else -> {
                        // ध्यान दें: यहाँ अपनी मुख्य Home/Navigation स्क्रीन (जैसे MedTymApp() या TodayScreen()) कॉल करें
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Button(onClick = { auth.signOut() }) {
                                Text("Logged in as ${user.email ?: "User"} (Sign Out)")
                            }
                        }
                    }
                }
            }
        }
    }
}
