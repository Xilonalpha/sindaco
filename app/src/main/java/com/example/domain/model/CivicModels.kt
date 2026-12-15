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
    PUNTO("Punto preciso"),
    SEGMENTO("Segmento stradale"),
    STRADA("Strada"),
    QUARTIERE("Quartiere / Zona"),
    SCONOSCIUTA("Localizzazione sconosciuta")
}

enum class VerificationStatus(val labelIt: String) {
    SEGNALATO("Segnalato"),
    IN_VERIFICA("In verifica"),
    CONFERMATO("Confermato"),
    INTERVENTO_PROGRAMMATO("Intervento programmato"),
    INTERVENTO_IN_CORSO("Intervento in corso"),
    RISOLTO("Risolto"),
    STATO_ATTUALE_NON_VERIFICATO("Stato attuale non verificato"),
    SEGNALAZIONE_SMENTITA("Segnalazione smentita");

    fun isTerminal(): Boolean = this == RISOLTO || this == SEGNALAZIONE_SMENTITA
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
    ASSOCIAZIONE("Associazione"),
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

enum class WorkspaceRole(val labelIt: String) {
    SINDACO("Sindaco"),
    ASSESSORE("Assessore"),
    DIRIGENTE("Dirigente"),
    TECNICO_COMUNALE("Tecnico comunale"),
    PROTEZIONE_CIVILE("Protezione Civile"),
    OPERATORE("Operatore"),
    AUDITOR("Auditor"),
    CITTADINO("Cittadino"),
    AMMINISTRATORE("Amministratore")
}

enum class CitizenCategory(val key: String, val labelIt: String, val moduleId: Int) {
    BUCHE("buche", "Buche stradali", 5),
    PERDITE_ACQUA("perdite_acqua", "Perdite d'acqua", 3),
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
    val accessNote: String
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
