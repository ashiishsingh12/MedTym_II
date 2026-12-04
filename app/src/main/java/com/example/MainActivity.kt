package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.ui.screens.EmailAuthScreen
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Firebase और App Check को इनिशियलाइज करना ताकि टोकन इनवैलिड एरर न आए
        FirebaseApp.initializeApp(this)
        val firebaseAppCheck = FirebaseAppCheck.getInstance()
        firebaseAppCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )

        val currentUser = FirebaseAuth.getInstance().currentUser

        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                if (currentUser != null) {
                    // यूजर लॉग-इन है
                    EmailAuthScreen(
                        onAuthSuccess = {
                            // लॉगिन सफल होने पर
                        }
                    )
                } else {
                    // यूजर लॉग-इन नहीं है
                    EmailAuthScreen(
                        onAuthSuccess = {
                            // लॉगिन सफल होने पर
                        }
                    )
                }
            }
        }
    }
}
