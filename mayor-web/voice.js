import {listPrinters,listScanners,listApplications} from './desktop-client.js';
import {startCase} from './case-ui.js';
import {planAdministrative} from './admin-agent.js';
import {desktopVoice} from './desktop-ui.js';
import {preparePractice,awaitingPracticeAnswer} from './admin-services.js';
const button=document.getElementById('voiceStart'), status=document.getElementById('voiceStatus'), nav=document.getElementById('quick');
const Recognition=window.SpeechRecognition||window.webkitSpeechRecognition;
const commands=[[/\b(segnalazioni|reclami)\b/,'reports'],[/\b(documenti|atti)\b/,'documents'],[/\b(mappa|cartina)\b/,'gis'],[/\b(attività|interventi|assistente)\b/,'center'],[/\b(uffici|servizi)\b/,'services']];
let active=null,pendingPhrase='';
button.onclick=()=>{
 if(nav.hidden)return;
 if(active){active.abort();return;}
 if(!Recognition){status.textContent='Comandi vocali non disponibili. Usa i pulsanti del menu.';return;}
 if(!confirm('Il riconoscimento vocale del browser può usare un servizio esterno. Non pronunciare dati personali o riservati. Continuare?'))return;
 const rec=new Recognition();active=rec;rec.lang='it-IT';rec.continuous=false;rec.interimResults=false;
 rec.onstart=()=>{button.textContent='Interrompi ascolto';status.textContent='Pronuncia una pratica, apri modulo seguito dal nome, compila e salva oppure compila e stampa.';};
 rec.onresult=e=>{if(nav.hidden||active!==rec)return;const phrase=e.results[0][0].transcript.toLocaleLowerCase('it-IT');const hardware=phrase.trim().replace(/[.!?]+$/,'');const tools={'mostra stampanti':listPrinters,'mostra scanner':listScanners,'mostra applicazioni':listApplications};if(Object.hasOwn(tools,hardware)){status.textContent='Verifica dispositivi locali…';tools[hardware]().then(result=>{if(nav.hidden)return;const items=result.printers||result.scanners||result.applications||[];status.textContent=items.length?items.map(item=>item.name||item.application).join(' · '):'Nessun dispositivo disponibile.';}).catch(()=>{if(!nav.hidden)status.textContent='Collegare Sindaco Desktop e riprovare.';});return;}if(desktopVoice(phrase)){status.textContent='Comando locale ricevuto. Controllare lo stato del documento.';return;}if(awaitingPracticeAnswer()||/\b(prepara|preparami|predisponi)\b/.test(phrase)){nav.querySelector('[data-go="services"]')?.click();const followup=awaitingPracticeAnswer();preparePractice(phrase);const intentPhrase=followup&&pendingPhrase?pendingPhrase+' '+phrase:phrase;pendingPhrase=awaitingPracticeAnswer()?intentPhrase:'';status.textContent='Richiesta elaborata.';if(pendingPhrase)return;planAdministrative(intentPhrase).then(plan=>{if(nav.hidden||!plan)return;startCase(plan);status.textContent='Piano preliminare ('+plan.provider+'): '+plan.steps.map(s=>({prepare:'preparazione',inspect:'verifica campi',fill:'compilazione',print:'stampa'}[s])).join(' → ');});return;}const matches=commands.filter(([pattern])=>pattern.test(phrase));if(matches.length!==1){status.textContent='Comando non riconosciuto o ambiguo. Usa il menu.';return;}nav.querySelector('[data-go="'+matches[0][1]+'"]')?.click();status.textContent='Sezione aperta.';};
 rec.onerror=()=>{status.textContent='Microfono o riconoscimento non disponibile. Usa il menu.';};
 rec.onend=()=>{if(active===rec)active=null;button.textContent='🎙 Parla con Sindaco';};
 try{rec.start();}catch(e){active=null;status.textContent='Impossibile avviare il microfono.';}
};
new MutationObserver(()=>{if(nav.hidden){active?.abort();pendingPhrase='';status.textContent='';}}).observe(nav,{attributes:true,attributeFilter:['hidden']});
