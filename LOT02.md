# LOT 02 — evidenze e console municipale
- Upload JPEG privato, ridimensionato, senza EXIF, SHA-256 dei byte; percorso Storage, non URI locale.
- Regole Storage default deny, lettura proprietario/personale, nessuna sovrascrittura.
- Console web separata: autenticazione Google, claims, listener Firestore, link mappa, foto e moderazione.
- Deploy non eseguito. Configurare bucket, CORS per getBlob, dominio Auth, regole e claims con amministratore Firebase. Servire mayor-web via HTTPS; verificare due account. Non rendere pubblico il bucket.
- Limiti: upload e Firestore non atomici (possibili foto orfane), nessuna verifica server del contenuto/hash, nessuna rimozione automatica dei volti, nessuna AI visiva nuova, nessun feed idrico o sensore integrato. Android build e regole non testati in emulator. Non usare dati personali reali prima di autorizzazione e collaudo.
- Test eseguito: sintassi JS dei due moduli; controllo integrità ZIP.
