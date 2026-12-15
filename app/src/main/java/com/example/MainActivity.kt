package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Column
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CancellationException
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
import com.example.ui.CitizenPortalViewModel
import com.example.ui.CivicAppShell
import com.example.ui.CivicViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CitizenPortalShell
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
    var showMayorLogin by remember { mutableStateOf(false) }

    val user = currentUser
    var authorizedUid by remember(user?.uid) { mutableStateOf<String?>(null) }
    var authorizedRole by remember(user?.uid) { mutableStateOf<com.example.domain.model.WorkspaceRole?>(null) }
    var retry by remember(user?.uid) { mutableStateOf(0) }
    var authError by remember(user?.uid) { mutableStateOf<String?>(null) }
    var checking by remember(user?.uid) { mutableStateOf(user != null && !user.isAnonymous) }
    LaunchedEffect(user?.uid, user?.isAnonymous, retry) {
        if (user != null && !user.isAnonymous) {
            checking = true
            authorizedUid = null
            authorizedRole = null
            authError = null
            try {
                val claims = user.getIdToken(true).await().claims
                if (claims["municipalityCode"] == "084011" &&
                    claims["municipalRole"] in setOf("SINDACO", "ASSESSORE", "DIRIGENTE", "TECNICO_COMUNALE", "PROTEZIONE_CIVILE", "OPERATORE", "AUDITOR", "AMMINISTRATORE")) {
                    authorizedRole = com.example.domain.model.WorkspaceRole.valueOf(claims["municipalRole"] as String)
                    authorizedUid = user.uid
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { authorizedUid = null; authError = "Verifica non riuscita: ${e.javaClass.simpleName}" }
            finally { checking = false }
        }
    }
    if (user != null && !user.isAnonymous && authorizedUid != user.uid) {
        Column {
            Text(if (checking) "Verifica autorizzazione comunale..." else authError ?: "Accesso riservato. Account non autorizzato dal Comune di Canicattì.")
            Button(enabled = !checking, onClick = { retry++ }) { Text("Riprova verifica") }
            Button(onClick = { showMayorLogin = false; auth.signOut() }) { Text("Torna al portale cittadini") }
        }
        return
    }
    if (user == null || user.isAnonymous) {
        if (showMayorLogin) {
            AuthScreen(
                language = preAuthLanguage,
                onLanguageChange = { preAuthLanguage = it },
                onAuthSuccess = { showMayorLogin = false },
                onBackToCitizenPortal = { showMayorLogin = false }
            )
        } else {
            // Open Citizen Portal — ZERO Google account or registration required, ZERO Firestore calls
            val citizenVm: CitizenPortalViewModel = viewModel(
                key = "citizen_open_portal",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val db = CivicDatabase.getInstance(app)
                        CitizenPortalViewModel(
                            dao = db.civicDao(),
                            ingestionRepo = CivicIngestionRepository(db.civicDao()),
                            aiRepo = CivicAiRepository(),
                            initialLanguage = preAuthLanguage,
                            cloudRepo = CivicCloudRepository(FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id)), context = app.applicationContext),
                            scheduleDelivery = { com.example.ui.CitizenReception.schedule(app.applicationContext) }
                        )
                    }
                }
            )
            CitizenPortalShell(
                viewModel = citizenVm,
                onOpenMayorLogin = { showMayorLogin = true }
            )
        }
    } else {
        // Authenticated Mayor / Authorized Municipal Access — full authorization & Firestore Cloud sync
        val uid = user.uid
        val displayName = user.displayName ?: user.email ?: "Sindaco Comune di Canicattì"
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
                            userDisplayName = displayName,
                            localDao = db.civicDao(),
                            authorizedRole = checkNotNull(authorizedRole),
                            noticePrefs = app.getSharedPreferences("municipal_notices_$uid", android.content.Context.MODE_PRIVATE)
                        )
                    }
                }
            )
            CivicAppShell(viewModel = vm)
        }
    }
}
