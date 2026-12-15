package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import androidx.credentials.CredentialManager
import com.example.core.firebase.attemptAutoSignIn
import com.example.core.firebase.onGoogleSignInClicked
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.Localization
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.MediterraneanAzure
import com.example.ui.theme.StatusEmergencyBg
import com.example.ui.theme.StatusEmergencyRed

@Composable
fun AuthScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val labels = Localization.labels(language)

    var publicMode by remember { mutableStateOf(false) }
    if (publicMode) {
        PublicSourcesScreen(language = language, onBack = { publicMode = false })
        return
    }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        CivicNavy,
                        Color(0xFF143860),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Language selector pill
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = language == lang,
                        onClick = { onLanguageChange(lang) },
                        label = { Text(lang.label, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("auth_lang_${lang.code}")
                    )
                }
            }

            // Civic Crest Emblem
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = "Stemma digitale Comune di Canicattì",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = labels.appTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = labels.appSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFCDECFB)
                )
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = labels.signInTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = labels.signInSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Trust pillars
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TrustRow(
                            icon = Icons.Filled.GppGood,
                            text = "Esclusivamente osservazioni reali 2026 con provenienza SHA-256 — zero simulazioni."
                        )
                        TrustRow(
                            icon = Icons.Filled.LocationCity,
                            text = "40 moduli da collaudare, GIS territoriale OSM/INGV/Copernicus, Registro Criticità e Segnalazioni."
                        )
                        TrustRow(
                            icon = Icons.Filled.VerifiedUser,
                            text = "Accesso comunale protetto; assistente AI esterno soggetto a disponibilità e verifica delle risposte."
                        )
                    }

                    if (errorMessage != null) {
                        Surface(
                            color = StatusEmergencyBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = StatusEmergencyRed,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    androidx.compose.material3.OutlinedButton(
                        onClick = { publicMode = true },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(when (language.code.lowercase()) {
                            "ro" -> "Consultă sursele publice fără cont"
                            "en" -> "Browse public sources without an account"
                            else -> "Consulta le fonti pubbliche senza account"
                        })
                    }
                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg + "\n" + when (language.code) {
                                        "ro" -> "Dacă autentificarea persistă, contactează administratorul pentru verificarea certificatului APK și a configurației Google."
                                        "en" -> "If sign-in keeps failing, ask the administrator to verify the APK certificate and Google configuration."
                                        else -> "Se il problema persiste, chiedere al tecnico di verificare il certificato APK e la configurazione Google."
                                    }
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MediterraneanAzure),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = labels.signInGoogle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Text(
                text = "XilonDev • La città reale, i dati reali, le decisioni consapevoli.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TrustRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PublicSourcesScreen(language: AppLanguage, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(emptyList<com.example.data.remote.ConnectorResult>()) }
    var failure by remember { mutableStateOf(false) }
    val sources = com.example.domain.model.ModuleCatalog.allSources.filter {
        it.sourceId in setOf("SRC_INGV_FDSNWS", "SRC_OPENMETEO_WEATHER", "SRC_OPENMETEO_AQ", "SRC_COPERNICUS_CDSE", "SRC_OSM_OVERPASS")
    }
    val urls = mapOf(
        "SRC_INGV_FDSNWS" to "https://terremoti.ingv.it/",
        "SRC_OPENMETEO_WEATHER" to "https://open-meteo.com/",
        "SRC_OPENMETEO_AQ" to "https://open-meteo.com/",
        "SRC_COPERNICUS_CDSE" to "https://dataspace.copernicus.eu/",
        "SRC_OSM_OVERPASS" to "https://www.openstreetmap.org/"
    )
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = onBack) { Text("← Login") }
        Text("Canicattì — Fonti pubbliche", style = MaterialTheme.typography.headlineSmall)
        Text(when (language.code.lowercase()) {
            "ro" -> "Legături către surse externe. Nu reprezintă date 2026 deja verificate. Funcțiile administrative necesită autentificare."
            "en" -> "External source links, not verified 2026 records. Administrative functions require sign-in."
            else -> "Collegamenti a fonti esterne, non dati 2026 già verificati. Le funzioni amministrative richiedono autenticazione."
        })
        Button(enabled = !loading, onClick = {
            loading = true
            failure = false
            results = emptyList()
            scope.launch {
                try {
                    val connector = com.example.data.remote.RealCivicConnectors()
                    val config = com.example.core.integrity.MunicipalityRegistry.CANICATTI_084011
                    results = kotlinx.coroutines.coroutineScope {
                        listOf(async { connector.fetchIngvSeismic2026(config) }, async { connector.fetchOpenMeteoWeather2026(config) }, async { connector.fetchAirQuality2026(config) }).awaitAll()
                    }
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { failure = true }
                finally { loading = false }
            }
        }) { Text("Aggiorna dati pubblici 2026") }
        if (loading) CircularProgressIndicator()
        if (failure) Text("Aggiornamento non riuscito. Nessun dato sostitutivo.")
        results.forEach { result ->
            Text(result.sourceId + " — " + result.status.name, style = MaterialTheme.typography.titleMedium)
            result.errorMessage?.let { Text(it) }
            Text("Record: " + result.observations.size)
            result.observations.sortedByDescending { it.observationDate }.take(10).forEach { obs ->
                Text(obs.observationDate + " — " + obs.evidenceExcerpt)
                Text(listOfNotNull(obs.originalValue, obs.measurementUnit).joinToString(" ") + " | " + obs.verificationStatus)
                Text("SHA-256: " + obs.documentHash, style = MaterialTheme.typography.labelSmall)
            }
        }
        sources.forEach { source ->
            androidx.compose.material3.OutlinedButton(onClick = {
                urls[source.sourceId]?.let { url ->
                    try {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                    } catch (_: android.content.ActivityNotFoundException) {
                        android.widget.Toast.makeText(context, "Browser non disponibile", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(source.name) }
        }
    }
}
