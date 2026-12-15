package com.example.data.repository

import android.util.Log
import android.graphics.Bitmap
import com.example.domain.model.WaterEvidenceClass
import com.example.domain.model.WaterRotationNoticeDoc
import com.example.core.integrity.IntegrityGuard
import com.example.core.integrity.MunicipalityConfig
import com.example.data.local.ObservationEntity
import com.example.data.local.SatelliteProductEntity
import com.example.data.local.SourceStatusEntity
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.InstitutionalImportDoc
import com.example.domain.model.InterventionDoc
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.UrbanProblemDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONObject
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.android.gms.tasks.Tasks
import java.util.concurrent.TimeUnit

data class GroundedContextSnapshot(
    val config: MunicipalityConfig,
    val observations: List<ObservationEntity>,
    val satellites: List<SatelliteProductEntity>,
    val sourceStatuses: List<SourceStatusEntity>,
    val problems: List<UrbanProblemDoc>,
    val citizenReports: List<CitizenReportDoc>,
    val waterRotations: List<WaterRotationNoticeDoc> = emptyList(),
    val interventions: List<InterventionDoc>,
    val institutionalImports: List<InstitutionalImportDoc>
)

data class PhotoVisualAnalysisResult(val suggestedCategory: String, val visualObservationIt: String, val waterEvidenceClass: WaterEvidenceClass, val limitationsIt: String, val inspectionRequired: Boolean = true)

/** External AI gateway; private municipal records are never included. */
class CivicAiRepository {
    suspend fun analyzePhotoEvidence(bitmap: Bitmap, selectedCategoryLabel: String): PhotoVisualAnalysisResult =
        throw IllegalStateException("Analisi visiva non configurata; nessuna foto inviata a servizi esterni.")
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).readTimeout(60, TimeUnit.SECONDS).callTimeout(65, TimeUnit.SECONDS).build()
    suspend fun streamGroundedAnswer(question: String, snapshot: GroundedContextSnapshot, onChunk: (String) -> Unit): String {
        val endpoint = BuildConfig.CIVITAS_AI_URL
        if (!endpoint.startsWith("https://")) return "Servizio AI non configurato."
        // Only source status metadata, not reports, addresses, photographs or internal documents.
        val context = snapshot.sourceStatuses.take(25).joinToString("\n") { st ->
            "${st.sourceId}: ${st.status}, record 2026: ${st.eligibleRecordCount}"
        }
        val prompt = "Stato delle fonti pubbliche 2026:\n$context\nDomanda (non includere dati personali): ${IntegrityGuard.sanitizeExternalText(question, 600)}"
        val answer = try { withContext(Dispatchers.IO) {
            val user = FirebaseAuth.getInstance().currentUser ?: return@withContext "Accesso richiesto."
            val token = Tasks.await(user.getIdToken(false)).token ?: return@withContext "Accesso richiesto."
            val request = Request.Builder().url(endpoint).header("Authorization", "Bearer $token")
                .post(JSONObject().put("prompt", prompt).toString().toRequestBody("application/json".toMediaType())).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) "AI gratuita non disponibile." else JSONObject(response.body?.string().orEmpty()).getString("answer")
            }
        }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { "AI gratuita non disponibile. Riprova più tardi." }
        onChunk(answer)
        return answer
    }
}
