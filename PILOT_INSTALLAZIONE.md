# XILON CIVITAS AI — Installazione pilota
## Comune di Canicattì
Stato: procedura di collaudo, non certificazione di produzione.

### Installazione
Il tecnico incaricato scarica l'artefatto civitas-debug-apk dalla pagina Actions dopo una compilazione riuscita, estrae l'APK e lo installa su un dispositivo Android 7.0 o successivo. Autorizzare temporaneamente l'installazione dalla sorgente utilizzata e revocare tale autorizzazione dopo l'installazione. La firma debug generata in CI cambia tra le esecuzioni: non usare questi APK come canale di aggiornamento di produzione. Non disinstallare un'app contenente dati non sincronizzati.

### Configurazione a cura del tecnico, non del sindaco
Predisporre autenticazione, autorizzazioni comunali e gateway HTTPS. Verificare che ogni provider AI abbia un piano gratuito effettivamente disponibile, senza fatturazione automatica, e limiti di utilizzo. Non inserire chiavi private nell'APK. Se nessun provider è disponibile, l'assistente deve segnalare l'indisponibilità. Nessun modello linguistico locale è richiesto.

### Collaudo prima della consegna
- [ ] APK compilato e firma verificata.
- [ ] Test unitari e lint superati.
- [ ] Avvio e navigazione su dispositivo reale.
- [ ] Accesso con account autorizzato e rifiuto degli account non autorizzati.
- [ ] Verifica dei 40 moduli con fonti reali, date e provenienza; nessun dato simulato.
- [ ] Verifica delle funzioni condivise, regole di accesso e isolamento dei dati.
- [ ] Assistente in italiano: domanda pubblica, risposta non verificata chiaramente indicata, fallback e indisponibilità.
- [ ] Verifica dei costi effettivi e delle quote dei servizi esterni.
- [ ] Firma stabile per distribuzione e aggiornamenti.
- [ ] Approvazione del responsabile comunale prima dell'uso con dati riservati.

Non dichiarare superato un controllo senza evidenza. La build debug non costituisce una release di produzione.
