package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.firebase.authStateFlow
import com.example.core.firebase.configureAppCheck
import com.example.core.i18n.AppLanguage
import com.example.data.local.CivicDatabase
import com.example.data.repository.CivicAiRepository
import com.example.data.repository.CivicCloudRepository
import com.example.data.repository.CivicIngestionRepository
import com.example.ui.CivicAppShell
import com.example.ui.CivicViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.XilonCivitasTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent before UI/ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            XilonCivitasTheme {
                XilonCivitasRoot()
            }
        }
    }
}

@Composable
private fun XilonCivitasRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var preAuthLanguage by remember { mutableStateOf(AppLanguage.IT) }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = preAuthLanguage,
            onLanguageChange = { preAuthLanguage = it },
            onAuthSuccess = {}
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: user.email ?: "Operatore Comune"
        key(uid) {
            val vm: CivicViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(databaseId)
                        val db = CivicDatabase.getInstance(app)
                        CivicViewModel(
                            cloudRepo = CivicCloudRepository(firestore, context = app.applicationContext),
                            ingestionRepo = CivicIngestionRepository(db.civicDao()),
                            aiRepo = CivicAiRepository(),
                            currentUserId = uid,
                            userDisplayName = displayName
                        )
                    }
                }
            )
            CivicAppShell(viewModel = vm)
        }
    }
}
