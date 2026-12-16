# Sindaco Desktop — installazione

Requisiti: Windows, Python 3.12 con launcher py, accesso alla rete per installare le librerie. Per OCR installare Tesseract con lingua italiana e aggiungerlo al PATH.

Il tecnico scarica la cartella desktop-bridge dal repository verificato e avvia PowerShell nella cartella. Esegue:

` .\install.ps1 -Origin "https://HOST-AUTORIZZATO" `

Sostituire HOST-AUTORIZZATO con l'origine HTTPS effettiva del portale. Non disabilitare le protezioni di PowerShell.

L'installazione è per utente, non richiede normalmente privilegi amministrativi e non sovrascrive i fascicoli. Crea due collegamenti sul desktop: Sindaco Desktop e Sindaco Scansione.

Il primo mostra il codice temporaneo di collegamento al portale; il secondo apre la scansione locale. Chiudere il servizio quando non utilizzato.

Il tecnico deve predisporre Modelli e Configurazione nella cartella Sindaco/Pratiche dell'utente, con procedure.json, campi.json e applicazioni.json approvati dal Comune. Nessun modello dimostrativo è un modulo ufficiale.

Verificare accesso al portale, collegamento locale, generazione di un documento di prova non personale, scanner e stampante prima dell'uso reale. Non utilizzare dati dei cittadini per i test.

Python e Tesseract sono prerequisiti: questo script non li installa. Nessuna verifica su hardware comunale è implicita nell'installazione.
