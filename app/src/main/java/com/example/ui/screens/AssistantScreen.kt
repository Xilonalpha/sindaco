package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalizedLabels
import com.example.ui.AiChatMessage
import com.example.ui.theme.StatusEmergencyBg
import com.example.ui.theme.StatusEmergencyRed

@Composable
fun AssistantScreen(
    labels: LocalizedLabels,
    messages: List<AiChatMessage>,
    isBusy: Boolean,
    observationsCount: Int,
    problemsCount: Int,
    onAskQuestion: (String) -> Unit,
    operationalQueue: String = "Coda operativa: N/D"
) {
    val context = LocalContext.current
    var speech by remember { mutableStateOf<TextToSpeech?>(null) }
    var speechReady by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        var active = true
        val engine = TextToSpeech(context) { status ->
            if (active && status == TextToSpeech.SUCCESS) {
                speechReady = speech?.setLanguage(Locale.ITALY)?.let { it >= 0 } ?: false
            }
        }
        speech = engine
        onDispose { active = false; engine.stop(); engine.shutdown(); speech = null; speechReady = false }
    }
    var inputText by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<String?>(null) }
    var voiceError by remember { mutableStateOf(false) }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            inputText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.take(600) ?: inputText
        }
    }
    pending?.let { question ->
        AlertDialog(onDismissRequest = { pending = null }, title = { Text("Invio a servizio AI esterno") },
            text = { Text("Invia solo informazioni pubbliche. Non includere dati personali o riservati. La risposta non è verificata.") },
            confirmButton = { TextButton(onClick = { pending = null; inputText = ""; onAskQuestion(question) }) { Text("Invia") } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Annulla") } })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Grounding & EU AI Act / AgID Non-Autonomy Banner
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Assistente AI Grounded 2026 • Contesto attivo: $observationsCount oss. reali, $problemsCount criticità",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = labels.aiDisclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        Text(operationalQueue, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodyMedium)

        // 6 Canonical Mayor Quick-Question Chips (Section 12)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { onAskQuestion("Briefing del Sindaco") },
                label = { Text("Briefing del Sindaco") },
                enabled = !isBusy
            )
            AssistChip(
                onClick = { onAskQuestion("Priorità operative") },
                label = { Text("Priorità operative") },
                enabled = !isBusy
            )
            AssistChip(
                onClick = { onAskQuestion("Controllo operativo") },
                label = { Text("Controllo operativo") },
                enabled = !isBusy
            )
            AssistChip(
                onClick = { onAskQuestion("Proposte operative") },
                label = { Text("Proposte operative") },
                enabled = !isBusy
            )
            labels.canonicalQuestions.forEachIndexed { idx, q ->
                AssistChip(
                    onClick = { if (!isBusy) pending = q },
                    label = { Text(q, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("ai_quick_q_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("ai_chat_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Pronto per interrogazioni verificabili 2026",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Il servizio esterno riceve solo la domanda pubblica e lo stato delle fonti. Non accede ai registri riservati. Verificare ogni risposta.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                val container = when {
                    msg.isError -> StatusEmergencyBg
                    msg.fromUser -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val textColor = when {
                    msg.isError -> StatusEmergencyRed
                    msg.fromUser -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = container),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (msg.fromUser) "RICHIESTA ISTITUZIONALE" else "XILON CIVITAS AI • RISPOSTA NON VERIFICATA",
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor.copy(alpha = 0.8f)
                            )
                            if (msg.isStreaming) {
                                Spacer(Modifier.width(8.dp))
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                            }
                        }
                        Text(
                            text = msg.text.ifBlank { "Analisi delle evidenze 2026 in corso..." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor
                        )
                        if (!msg.fromUser && !msg.isError && !msg.isStreaming && msg.text.isNotBlank()) {
                            TextButton(enabled = speechReady, onClick = {
                                speech?.speak(msg.text.take(TextToSpeech.getMaxSpeechInputLength()), TextToSpeech.QUEUE_FLUSH, null, msg.id)
                            }) { Text("Ascolta risposta") }
                            TextButton(enabled = speechReady, onClick = { speech?.stop() }) { Text("Ferma audio") }
                        }
                    }
                }
            }
        }

        if (voiceError) Text("Riconoscimento vocale non disponibile.", modifier = Modifier.padding(8.dp))
        TextButton(enabled = !isBusy, onClick = {
            try {
                voiceError = false
                voice.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "it-IT")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Detta una domanda pubblica")
                })
            } catch (e: android.content.ActivityNotFoundException) { voiceError = true }
        }) { Text("Detta domanda (servizio vocale del telefono)") }
        // Input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it.take(600) },
                placeholder = { Text(labels.askAssistantHint) },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("ai_prompt_input")
            )
            IconButton(
                onClick = {
                    val q = inputText.trim()
                    if (q.isNotBlank() && !isBusy) {
                        if (q.lowercase(java.util.Locale.ITALIAN) in setOf("briefing", "briefing del sindaco", "situazione comunale", "priorità operative", "priorita operative", "priorità", "proposte operative", "controllo operativo")) {
                            inputText = ""
                            onAskQuestion(q)
                        } else pending = q
                    }
                },
                enabled = !isBusy && inputText.isNotBlank(),
                modifier = Modifier.size(48.dp).testTag("ai_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = labels.send)
            }
        }
    }
}
