package com.example.domain.model

/**
 * P1 Modular Sensor & Telemetry Connector Registry (01_PROMPT_INTEGRARE.txt).
 * Strictly read-only architecture:
 * - Zero fabricated feeds or simulated telemetry
 * - Zero automated valve control (SCADA is strictly read-only)
 * - Zero personal surveillance or facial recognition
 * - Zero exposure of sensitive underground utility schematics
 */
data class SensorConnectorSpec(
    val connectorId: String,
    val nameIt: String,
    val protocol: String,
    val readOnly: Boolean = true,
    val status: ModuleOperationalStatus = ModuleOperationalStatus.IN_ATTESA_DI_ACCESSO_AI_DATI,
    val coverageStatus: CoverageStatus = CoverageStatus.NON_COPERTO,
    val securityConstraintIt: String,
    val requiredAuthorizationIt: String
)

object SensorConnectorRegistry {

    val p1Connectors: List<SensorConnectorSpec> = listOf(
        SensorConnectorSpec(
            connectorId = "P1_CAMERE_AUTORIZZATE",
            nameIt = "Camere pubbliche autorizzate (viabilità / allagamenti)",
            protocol = "RTSP/HLS read-only dietro gateway anonimizzato",
            readOnly = true,
            status = ModuleOperationalStatus.IN_ATTESA_DI_ACCESSO_AI_DATI,
            coverageStatus = CoverageStatus.NON_COPERTO,
            securityConstraintIt = "Vietata sorveglianza individuale, riconoscimento facciale e tracciamento targhe. Solo rilevamento eventi ambientali/stradali previa convenzione.",
            requiredAuthorizationIt = "Autorizzazione Comune di Canicattì / Polizia Municipale + DPIA GDPR"
        ),
        SensorConnectorSpec(
            connectorId = "P1_MQTT_SCADA_ACQUA",
            nameIt = "Telemetria idrica MQTT / SCADA (pressione e portata)",
            protocol = "MQTT over TLS / REST read-only (sola lettura)",
            readOnly = true,
            status = ModuleOperationalStatus.IN_ATTESA_DI_ACCESSO_AI_DATI,
            coverageStatus = CoverageStatus.NON_COPERTO,
            securityConstraintIt = "SOLA LETTURA: nessun controllo automatico delle valvole o attuatori. Vietata l'esposizione di tracciati di rete sensibili.",
            requiredAuthorizationIt = "Convenzione tecnica AICA + credenziali sola lettura aggregate per distretto"
        ),
        SensorConnectorSpec(
            connectorId = "P1_SENSORI_ACUSTICI",
            nameIt = "Sensori acustici perdite idriche",
            protocol = "LoRaWAN / Webhook JSON autenticato (sola lettura)",
            readOnly = true,
            status = ModuleOperationalStatus.IN_ATTESA_DI_ACCESSO_AI_DATI,
            coverageStatus = CoverageStatus.NON_COPERTO,
            securityConstraintIt = "Le anomalie acustiche sono indicatori di possibile perdita, non diagnosi certa senza sopralluogo tecnico.",
            requiredAuthorizationIt = "Installazione fisica autorizzata AICA / Comune + calibrazione certificata"
        ),
        SensorConnectorSpec(
            connectorId = "P1_ISPEZIONI_MOBILI",
            nameIt = "Ispezioni mobili su campo (squadre tecniche)",
            protocol = "App mobile autenticata Google + GPS ±m + Foto senza EXIF",
            readOnly = false,
            status = ModuleOperationalStatus.IMPLEMENTATO,
            coverageStatus = CoverageStatus.SCONOSCIUTO,
            securityConstraintIt = "Ogni sopralluogo richiede operatore autenticato, motivazione e prova documentata; nessuna chiusura automatica.",
            requiredAuthorizationIt = "Assegnazione ruolo Tecnico comunale / Operatore autorizzato"
        )
    )

    val initialCollaudoChecklist: List<CollaudoItem> = listOf(
        CollaudoItem(1, "Build e typecheck senza errori; salvare log."),
        CollaudoItem(2, "Aprire su due dispositivi; verificare login Google e separazione ruoli."),
        CollaudoItem(3, "Fotografare una criticità realmente osservata in sicurezza, senza persone identificabili; registrare posizione e precisione (m) con consenso."),
        CollaudoItem(4, "Inviare e verificare ID persistente; ricaricare app; verificare comparsa sul secondo dispositivo e misurare latenza effettiva."),
        CollaudoItem(5, "Verificare che l'AI descriva solo evidenze visibili senza inventare portata/causa; operatore conferma o respinge."),
        CollaudoItem(6, "Assegnare internamente a un tecnico autorizzato; non inviare richieste ufficiali senza consenso."),
        CollaudoItem(7, "Verificare che un cittadino non possa modificare stato, leggere foto altrui o dati riservati."),
        CollaudoItem(8, "Importare un documento 2026 reale e aprire la fonte dal dashboard; verificare hash SHA-256 e periodo."),
        CollaudoItem(9, "Verificare che fonte indisponibile mostri errore e non dati inventati; provare perdita connessione e retry senza duplicati."),
        CollaudoItem(10, "Esportare rapporto italiano con fonti; verificare assenza di statistiche fittizie."),
        CollaudoItem(11, "Non segnare risolto senza evidenza reale di riparazione. Se non avvenuta, lasciare aperto."),
        CollaudoItem(12, "Verificare backup, ripristino, segreti server-side e costi/quote.")
    )
}
