# Avvio del progetto pilota

## Per il referente tecnico (prima della consegna)
- Configurare il gateway HTTPS `/ai` con credenziali Firebase autorizzate e almeno due fornitori AI con piano gratuito verificato. Non inserire chiavi dei fornitori nell'APK.
- Eseguire `python3 deployment/pilot-preflight.py` con le variabili del gateway e `CIVITAS_AI_URL` impostate. Il controllo non effettua chiamate esterne.
- Configurare `CIVITAS_DEBUG_KEYSTORE_B64` nel repository e registrare SHA-1/SHA-256 in Firebase; aggiornare google-services.json. Impostare `CIVITAS_AI_URL` nelle variabili Actions.
- Avviare Android pilot, scaricare l'APK e verificare accesso Google, ruolo SINDACO, dati pubblici, voce italiana, registri e AI sul dispositivo. Non usare dati personali reali prima delle autorizzazioni.

## Per il sindaco
1. Installare l'APK fornito dal referente tecnico.
2. Aprire Xilon Civitas e accedere con l'account Google autorizzato.
3. Consultare i moduli e i registri comunali. Le informazioni mancanti non sono dati confermati.
4. Aprire l'assistente e formulare una domanda pubblica in italiano, anche tramite il microfono. Non inviare dati personali.
5. Segnalare al referente eventuali errori di accesso o dati mancanti.

Nessuna chiave API deve essere configurata dal sindaco. La disponibilità gratuita dei fornitori deve essere verificata dal referente; il servizio non è ancora certificato in produzione.

## Verifica reale dei fornitori
Dopo aver verificato il piano gratuito e configurato le credenziali, eseguire dal percorso di lavoro del gateway `python3 healthcheck.py --live`. Il test consuma una richiesta per fornitore e usa lo stesso database quote del gateway. Il risultato positivo richiede almeno due fornitori funzionanti; non certifica la fatturazione. Non stampa le chiavi.

## Avvio persistente del gateway su Linux
Installare il progetto in `/opt/civitas`, creare l'utente di sistema `civitas-ai`, creare il virtualenv `/opt/civitas/venv` e installare `ai-gateway/requirements.txt`. Configurare `/etc/civitas/ai.env` (root, modalità 0600) con le variabili richieste dal router e il percorso delle credenziali Firebase leggibili dall'utente del servizio. Non inserire credenziali nel repository. Copiare `civitas-ai.service` in `/etc/systemd/system/`, quindi eseguire `systemctl daemon-reload` e `systemctl enable --now civitas-ai`. Configurare un dominio reale e HTTPS usando il modello Caddyfile. Verificare i log con `journalctl -u civitas-ai`. Nessun server viene attivato automaticamente da questo archivio.

## Controllo della firma APK
Impostare la variabile Actions `CIVITAS_CERT_SHA256` con l'impronta SHA-256 del certificato autorizzato in Firebase. Se impostata, la pipeline verifica la firma effettiva dell'APK prima di caricarlo. Se assente, il controllo viene saltato: l'APK non è certificato per l'accesso Google. La corrispondenza del certificato non sostituisce il test di accesso sul dispositivo.

## Diagnosi OAuth Android
La pipeline confronta anche SHA-1 effettivo dell'APK con il client OAuth Android presente in google-services.json. Il controllo è diagnostico e non impedisce il download dell'APK di prova. In caso di NOT READY, registrare il certificato stabile in Firebase, scaricare nuovamente google-services.json e ricompilare. Un PASS non certifica l'accesso reale.

## Compilazione locale
Con Java 21, SDK Android 36.1 e il keystore autorizzato, eseguire `bash deployment/pilot-local.sh`. Il pacchetto e la sua impronta vengono salvati in `pilot-output/`. Un errore OAuth richiede verifica prima della consegna.
