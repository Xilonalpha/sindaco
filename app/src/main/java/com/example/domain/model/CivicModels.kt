package com.example.domain.model

enum class SourceStatus(val labelIt: String) {
    OPERATIVA("Operativa"),
    PARZIALMENTE_DISPONIBILE("Parzialmente disponibile"),
    NON_RAGGIUNGIBILE("Non raggiungibile"),
    ACCESSO_RISERVATO("Accesso riservato"),
    DATI_2026_ASSENTI("Dati 2026 assenti"),
    VERIFICA_NECESSARIA("Verifica necessaria")
}

enum class LocationPrecision(val labelIt: String) {
    PUNTO("Punto dispositivo (GPS)"),
    SEGMENTO("Segmento stradale"),
    STRADA("Strada (manuale)"),
    QUARTIERE("Quartiere / Zona"),
    SCONOSCIUTA("Localizzazione sconosciuta")
}

/**
 * Exact Water & Urban Protocol state machine (05_PROTOCOLLO_ACQUA.txt):
 * SEGNALATO -> IN_VERIFICA -> CONFERMATO -> ASSEGNATO -> IN_CORSO -> RISOLTO
 * Alternatives: RESPINTO, STATO_ATTUALE_NON_VERIFICATO (plus legacy INTERVENTO_PROGRAMMATO/INTERVENTO_IN_CORSO/SEGNALAZIONE_SMENTITA compatibility).
 */
enum class VerificationStatus(val labelIt: String) {
    SEGNALATO("Segnalato"),
    IN_VERIFICA("In verifica"),
    CONFERMATO("Confermato"),
    ASSEGNATO("Assegnato"),
    IN_CORSO("In corso"),
    INTERVENTO_PROGRAMMATO("Intervento programmato"),
    INTERVENTO_IN_CORSO("Intervento in corso"),
    RISOLTO("Risolto"),
    STATO_ATTUALE_NON_VERIFICATO("Stato non verificato"),
    RESPINTO("Respinto"),
    SEGNALAZIONE_SMENTITA("Segnalazione smentita");

    fun isClosedState(): Boolean =
        this == RISOLTO || this == RESPINTO || this == SEGNALAZIONE_SMENTITA
}

/**
 * Water Loss Protocol evidence distinction (05_PROTOCOLLO_ACQUA.txt):
 * Photo proves visible surface water — NEVER automatic pipe diagnosis or flow rate.
 */
enum class WaterEvidenceClass(val labelIt: String) {
    ACQUA_VISIBILE("Acqua visibile in superficie"),
    POSSIBILE_PERDITA("Possibile perdita — verifica richiesta"),
    ORIGINE_CONFERMATA_TECNICO("Origine confermata da sopralluogo tecnico")
}

/**
 * Water distribution schedule state (01_PROMPT_INTEGRARE.txt):
 * A scheduled rotation NEVER proves actual water flow.
 */
enum class WaterScheduleStatus(val labelIt: String) {
    PROGRAMMATO("Turno programmato"),
    CONFERMATO("Turno confermato da fonte"),
    POSTICIPATO("Turno posticipato / rinviato"),
    SCONOSCIUTO("Stato turno sconosciuto")
}

/**
 * Official vs civic secondary source classification (01_PROMPT_INTEGRARE.txt & 06_FONTI.txt).
 */
enum class WaterSourceClass(val labelIt: String, val isOfficial: Boolean) {
    UFFICIALE_AICA("Ufficiale AICA", true),
    UFFICIALE_COMUNE("Ufficiale Comune di Canicattì", true),
    SECONDARIA_CIVICA("Fonte secondaria civica (NON ufficiale)", false)
}

/**
 * P1 Coverage Map classification: strictly separates monitored, unknown, and uncovered areas.
 */
enum class CoverageStatus(val labelIt: String) {
    MONITORIZZATO("Monitorizzato (flusso reale 2026)"),
    SCONOSCIUTO("Sconosciuto / non verificato"),
    NON_COPERTO("Non coperto (accesso non autorizzato)")
}

enum class PriorityClass(val labelIt: String) {
    EMERGENZA_UFFICIALE("Emergenza ufficiale"),
    PRIORITA_ALTA_DOCUMENTATA("Priorità alta documentata"),
    PRIORITA_ORDINARIA("Priorità ordinaria"),
    VERIFICA_TECNICA_NECESSARIA("Verifica tecnica necessaria"),
    DATI_INSUFFICIENTI("Dati insufficienti")
}

enum class EvidenceType(val labelIt: String) {
    CAUSA_DIMOSTRATA("Causa dimostrata"),
    CAUSA_RIPORTATA("Causa riportata"),
    ASSOCIAZIONE("Associazione (senza causalità)"),
    IPOTESI("Ipotesi")
}

enum class ObservationKind(val labelIt: String) {
    MISURAZIONE_DIRETTA("Misurazione diretta"),
    INDICATORE_DERIVATO("Indicatore derivato"),
    ATTO_AMMINISTRATIVO("Atto amministrativo"),
    METADATO_SATELLITARE("Metadato satellitare")
}

enum class ModuleOperationalStatus(val labelIt: String) {
    VERIFICATO_CON_DATI_REALI_2026("VERIFICATO CON DATI REALI 2026"),
    PARZIALMENTE_OPERATIVO("PARZIALMENTE OPERATIVO"),
    IN_ATTESA_DI_ACCESSO_AI_DATI("IN ATTESA DI ACCESSO AI DATI"),
    IMPLEMENTATO("IMPLEMENTATO"),
    NON_OPERATIVO("NON OPERATIVO")
}

enum class MacroDomain(val labelIt: String, val labelRo: String, val labelEn: String) {
    ACQUA_INFRASTRUTTURE("Acqua e Infrastrutture", "Apă și Infrastructură", "Water & Infrastructure"),
    AMBIENTE_TERRITORIO("Ambiente e Territorio", "Mediu și Teritoriu", "Environment & Territory"),
    BILANCIO_INVESTIMENTI("Bilancio e Investimenti", "Buget și Investiții", "Budget & Investments"),
    SERVIZI_URBANI("Servizi e Città", "Servicii și Oraș", "Urban Services"),
    PROTEZIONE_CIVILE("Protezione Civile e Rischi", "Protecție Civilă și Riscuri", "Civil Protection & Hazards")
}

enum class WorkspaceRole(val labelIt: String, val canModerate: Boolean, val canAssign: Boolean) {
    SINDACO("Sindaco (autorizzazione completa)", canModerate = true, canAssign = true),
    OPERATORE("Operatore autorizzato", canModerate = true, canAssign = true),
    TECNICO_COMUNALE("Tecnico comunale", canModerate = true, canAssign = false),
    AMMINISTRATORE("Amministratore", canModerate = true, canAssign = true),
    DIRIGENTE("Dirigente", canModerate = true, canAssign = true),
    PROTEZIONE_CIVILE("Protezione Civile", canModerate = true, canAssign = true),
    ASSESSORE("Assessore (consultazione)", canModerate = false, canAssign = false),
    AUDITOR("Auditor (sola lettura)", canModerate = false, canAssign = false),
    CITTADINO("Cittadino (accesso libero)", canModerate = false, canAssign = false)
}

enum class CitizenCategory(val key: String, val labelIt: String, val moduleId: Int) {
    PERDITE_ACQUA("perdite_acqua", "Perdite d'acqua", 3),
    BUCHE("buche", "Buche stradali", 5),
    RIFIUTI("rifiuti", "Rifiuti / Discariche", 13),
    ILLUMINAZIONE("illuminazione", "Illuminazione pubblica", 8),
    MARCIAPIEDI("marciapiedi", "Marciapiedi", 5),
    BARRIERE("barriere_architettoniche", "Barriere architettoniche", 34),
    FOGNATURE("fognature", "Fognature", 4),
    EDIFICI_PERICOLANTI("edifici_pericolanti", "Edifici pericolanti", 28),
    AMBIENTE("ambiente", "Ambiente / Verde", 18)
}

data class DataSourceDefinition(
    val sourceId: String,
    val name: String,
    val url: String,
    val institution: String,
    val license: String,
    val method: String,
    val allowedFrequencyMinutes: Int,
    val moduleIds: List<Int>,
    val isLiveApiConnector: Boolean,
    val accessNote: String,
    val isSecondaryUnofficial: Boolean = false
)

data class CivicModuleDefinition(
    val id: Int,
    val titleIt: String,
    val titleRo: String,
    val titleEn: String,
    val domain: MacroDomain,
    val responsibleAuthority: String,
    val sourceIds: List<String>,
    val supportsInstitutionalImport: Boolean = true,
    val scientificNote: String
)

data class DataQualityIssue(
    val id: String,
    val severity: String,
    val moduleId: Int?,
    val sourceId: String?,
    val title: String,
    val description: String,
    val detectedAtIso: String
)

/**
 * 12-point Collaudo 16/12/2026 item (04_COLLAUDO.txt).
 * All items initialize strictly to NON_ESEGUITO — never fabricated as PASS.
 */
enum class CollaudoOutcome(val labelIt: String) {
    NON_ESEGUITO("NON ESEGUITO"),
    PASS("PASS"),
    FAIL("FAIL")
}

data class CollaudoItem(
    val number: Int,
    val descriptionIt: String,
    val outcome: CollaudoOutcome = CollaudoOutcome.NON_ESEGUITO
)
