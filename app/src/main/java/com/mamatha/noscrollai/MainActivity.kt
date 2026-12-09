package com.mamatha.noscrollai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.google.firebase.auth.FirebaseAuth
import com.mamatha.noscrollai.ui.theme.NoScrollAITheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoScrollAITheme {
                AuthenticationFlow()
            }
        }
    }
}

@Composable
fun AuthenticationFlow() {
    var showLogin by remember { mutableStateOf(true) }
    var isLoggedIn by remember { mutableStateOf(false) }

    // Check if user is already logged in
    LaunchedEffect(Unit) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        isLoggedIn = currentUser != null
    }

    when {
        isLoggedIn -> {
            // Show premium task management screen after login
            PremiumTaskScreen(
                onLogout = {
                    FirebaseAuth.getInstance().signOut()
                    isLoggedIn = false
                }
            )
        }
        showLogin -> {
            LoginScreen(
                onSignUpClick = { showLogin = false },
                onLoginSuccess = { isLoggedIn = true }
            )
        }
        else -> {
            RegistrationScreen(
                onLoginClick = { showLogin = true },
                onRegistrationSuccess = { isLoggedIn = true }
            )
        }
    }
}