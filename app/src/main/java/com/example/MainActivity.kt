package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.data.AppRepository
import com.example.data.GuestAppRepository
import com.example.ui.StoreScreen
import com.example.ui.StoreViewModel
import com.example.ui.theme.AppHubTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppHubTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            key(uid) {
                val storeViewModel: StoreViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            StoreViewModel(
                                repository = AppRepository(db),
                                currentUserId = uid,
                                isGuestMode = false,
                            )
                        }
                    },
                )
                StoreScreen(
                    viewModel = storeViewModel,
                    onSignedOut = {
                        currentUser = null
                        isGuestMode = false
                    },
                )
            }
        }

        isGuestMode -> {
            key(GuestAppRepository.GUEST_USER_ID) {
                val guestViewModel: StoreViewModel = viewModel(
                    key = GuestAppRepository.GUEST_USER_ID,
                    factory = viewModelFactory {
                        initializer {
                            StoreViewModel(
                                repository = GuestAppRepository(),
                                currentUserId = GuestAppRepository.GUEST_USER_ID,
                                isGuestMode = true,
                            )
                        }
                    },
                )
                StoreScreen(
                    viewModel = guestViewModel,
                    onSignedOut = { isGuestMode = false },
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isGuestMode = false
                },
                onContinueAsGuest = {
                    isGuestMode = true
                },
            )
        }
    }
}
