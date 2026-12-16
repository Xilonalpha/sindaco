import {planAdministrative} from './admin-agent.js';
import {startCase} from './case-ui.js';
// Navigation aid only: no citizen data, no official issuance.
const portal='https://www.comune.canicatti.ag.it/it';
const desk='https://sportellotelematico.comune.canicatti.ag.it/';
const services=[
['Anagrafe','Carta di identità elettronica','cie carta identita documento buletin','https://www.cartaidentita.interno.gov.it/','Consultare le istruzioni CIE e verificare appuntamento e requisiti con Anagrafe.'],
['Anagrafe','Cambio di residenza','residenza domicilio trasferimento','https://www.anagrafenazionale.interno.it/','Verificare la procedura ANPR e le istruzioni comunali applicabili.'],
['Anagrafe','Certificati anagrafici e stato di famiglia','famiglia certificato anagrafico','https://www.anagrafenazionale.interno.it/','Verificare il certificato richiesto e il titolo di accesso.'],
['Stato civile','Matrimonio e pubblicazioni','matrimonio nozze sposarsi',desk,'Verificare la procedura con Stato civile.'],
['Stato civile','Separazione e divorzio','divorzio separazione',desk,'Verificare se il caso rientra nelle competenze dell’ufficiale di stato civile.'],
['Stato civile','Nascita e decesso','nascita morte decesso',desk,'Consultare la procedura e i termini applicabili.'],
['Edilizia e urbanistica','Pratiche edilizie e accesso agli atti','casa edilizia costruzione scia cila permesso',desk,'Individuare il procedimento SUE; non attestare conformità senza verifica tecnica.'],
['Edilizia e urbanistica','Proprietà e catasto','proprieta catasto immobile visura', 'https://www.agenziaentrate.gov.it/','Distinguere atti comunali, visure catastali e titoli di proprietà notarili.'],
['Tributi','IMU e TARI','imu tari tasse tributi',desk,'Consultare modulistica, regolamenti e scadenze vigenti.'],
['Servizi sociali','Assistenza e benefici','sociale bonus assistenza',desk,'Verificare avviso vigente e requisiti.'],
['Protocollo','Presentazione e accesso ai documenti','protocollo accesso atti istanza',desk,'Utilizzare il canale istituzionale e verificare il numero di protocollo.'],
['SUAP','Attività produttive','suap commercio impresa negozio',desk,'Individuare la pratica e lo sportello competente.'],
['Scuola','Mensa e trasporto scolastico','scuola mensa trasporto',desk,'Verificare disponibilità e avvisi correnti.'],
['Elettorale','Tessera elettorale','elettorale voto tessera',portal,'Consultare l’ufficio elettorale.'],
['Polizia municipale','Viabilità e autorizzazioni','polizia parcheggio viabilita',portal,'Consultare il procedimento comunale competente.']
];
const root=document.getElementById('adminCatalog'), input=document.getElementById('adminSearch'), list=document.getElementById('adminResults');
const norm=s=>s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'');
function add(p,t,v){const e=document.createElement(t);e.textContent=v;p.append(e);return e;}
const stepsByOffice={
'Anagrafe':['Identificare il procedimento richiesto.','Consultare requisiti e modulistica ufficiali aggiornati.','Verificare identità e titolo di accesso nel sistema autorizzato.','Registrare la pratica nel sistema istituzionale.'],
'Stato civile':['Individuare il tipo di atto e la competenza territoriale.','Verificare condizioni e documentazione con l’ufficiale competente.','Utilizzare il registro istituzionale autorizzato.'],
'Edilizia e urbanistica':['Distinguere accesso agli atti, titolo edilizio e visura catastale.','Consultare SUE o ente competente.','Richiedere verifica tecnica prima di attestazioni.'],
'Tributi':['Identificare il tributo e l’anno di riferimento.','Consultare regolamenti, aliquote e scadenze ufficiali.','Utilizzare il gestionale tributario autorizzato.']
};
const municipalForms='https://www.comune.canicatti.ag.it/it/page/modulistica';
const registryForms='https://www.comune.canicatti.ag.it/it/documenti_pubblici/modulistica-anagrafe';
const localSources={
'Carta di identità elettronica':[['Modulistica Anagrafe — richiesta per non deambulanti',registryForms]],
'Cambio di residenza':[['Modulo ministeriale e allegati A (extra UE) e B (UE)',registryForms],['Servizi comunali per la residenza','https://www.comune.canicatti.ag.it/it/topics/residenza']],
'Certificati anagrafici e stato di famiglia':[['Richiesta certificati e autocertificazioni',registryForms],['Procedimento comunale e documenti richiesti','https://sportellotelematico.comune.canicatti.ag.it/procedure%3As_italia%3Acertificati?source=553']],
'Matrimonio e pubblicazioni':[['Procedimenti matrimoniali','https://www.comune.canicatti.ag.it/it/topics/matrimonio']],
'Separazione e divorzio':[['Procedimenti di separazione e divorzio','https://www.comune.canicatti.ag.it/it/topics/matrimonio']]
};
const directForms={
'Cambio di residenza':[['Dichiarazione di residenza (PDF, 5 pagine)','https://municipium-images-production.s3-eu-west-1.amazonaws.com/s3/1237/allegati/modulistica/variazioni-anagrafiche-cambio-di-residenza-cambio-di-indirizzo/modello_dichiarazione_variazione_di_residenza__modello_ministeriale_.pdf'],['Allegato A — cittadini extra UE (PDF)','https://municipium-images-production.s3-eu-west-1.amazonaws.com/s3/1237/allegati/modulistica/variazioni-anagrafiche-cambio-di-residenza-cambio-di-indirizzo/allegato_a__documentazione_necessaria_per_l__iscrizione_dei_cittadini_non_comunitari_.pdf'],['Allegato B — cittadini UE (PDF)','https://municipium-images-production.s3-eu-west-1.amazonaws.com/s3/1237/allegati/modulistica/variazioni-anagrafiche-cambio-di-residenza-cambio-di-indirizzo/allegato_b__documentazione_necessaria_per_l__iscrizione_dei_cittadini_comunitari_.pdf']],
'Carta di identità elettronica':[['Richiesta per non deambulanti (DOC, apertura da verificare)','https://municipium-images-production.s3-eu-west-1.amazonaws.com/s3/1237/allegati/modulistica/variazioni-anagrafiche-cambio-di-residenza-cambio-di-indirizzo/richiesta_carta_di_identit__non_deambulanti.doc']],
'Certificati anagrafici e stato di famiglia':[['Richiesta certificati (DOC, apertura da verificare)','https://municipium-images-production.s3-eu-west-1.amazonaws.com/s3/1237/allegati/modulistica/variazioni-anagrafiche-cambio-di-residenza-cambio-di-indirizzo/richiesta_certificati_anagrafici.doc']]
};
function procedure(card,office,title,url){
 if(directForms[title]){
 const panel=add(card,'details','');add(panel,'summary','Apri direttamente il modulo');
 for(const [label,href] of directForms[title]){const a=add(add(panel,'p',''),'a',label);a.href=href;a.target='_blank';a.rel='noopener noreferrer';}
 if(title==='Cambio di residenza')add(panel,'p','Attenzione: l’allegato B contiene importi riferiti al 2012. Non utilizzarli come soglie attuali; verificare i requisiti vigenti con Anagrafe.');
 add(panel,'p','Fonte: Modulistica Anagrafe del Comune. Verifica dei collegamenti PDF: 16/12/2026. Consultare sempre la pagina originale per aggiornamenti.');
 }

 const sources=add(card,'details','');add(sources,'summary','Moduli e fonti del Comune');
 for(const [label,href] of [...(localSources[title]||[]),['Indice generale della modulistica comunale',municipalForms]]){const line=add(sources,'p','');const a=add(line,'a',label);a.href=href;a.target='_blank';a.rel='noopener noreferrer';}
 add(sources,'p','Pagine istituzionali consultate il 15/12/2026. Aprire la pagina per scaricare la versione corrente; i singoli file non sono archiviati in Sindaco.');

 const details=add(card,'details','');add(details,'summary','Come procedere');
 const steps=stepsByOffice[office]||['Individuare il procedimento sul portale ufficiale.','Verificare requisiti, modulistica e competenza.','Registrare la richiesta nel sistema istituzionale autorizzato.'];
 const ol=add(details,'ol','');for(const step of steps)add(ol,'li',step);
 add(details,'p','Promemoria orientativo, non elenco legale dei documenti richiesti.');
 const print=add(details,'button','Stampa promemoria');print.type='button';print.onclick=()=>{const w=window.open('','_blank');if(!w)return;const d=w.document;d.title='Sindaco — Promemoria';for(const line of ['Comune di Canicattì — Promemoria non ufficiale',title,office,...steps,'Fonte da consultare: '+url,'Non costituisce certificato o ricevuta di protocollo.']){const el=d.createElement('p');el.textContent=line;d.body.append(el);}w.opener=null;w.print();};
}
function render(){list.replaceChildren();const q=norm(input.value.trim());const terms=q.split(/\s+/).filter(Boolean);const rows=services.filter(s=>!q||terms.some(t=>t.length>=3&&norm(s.slice(0,3).join(' ')).includes(t)));add(list,'p',rows.length+' servizi trovati');for(const [office,title,keywords,url,note] of rows){const a=add(list,'article','');add(a,'h3',title);add(a,'p',office);add(a,'p',note);const link=add(a,'a','Consulta il portale istituzionale');link.href=url;link.target='_blank';link.rel='noopener noreferrer';procedure(a,office,title,url);}if(!rows.length)add(list,'p','Nessun servizio trovato. Prova una parola chiave o consulta il sito comunale.');}
input.addEventListener('input',render);document.getElementById('adminReset').onclick=()=>{input.value='';render();input.focus();};render();
new MutationObserver(()=>{if(document.getElementById('quick').hidden){input.value='';render();}}).observe(document.getElementById('quick'),{attributes:true,attributeFilter:['hidden']});

let pendingResidence=false, originalRequest='', requestEpoch=0;
function speak(message){if('speechSynthesis' in window){speechSynthesis.cancel();const u=new SpeechSynthesisUtterance(message);u.lang='it-IT';speechSynthesis.speak(u);}}
new MutationObserver(()=>{if(document.getElementById('quick').hidden){pendingResidence=false;originalRequest='';requestEpoch++;document.getElementById('practiceRequest').value='';document.getElementById('practiceOutput').replaceChildren();window.speechSynthesis?.cancel();}}).observe(document.getElementById('quick'),{attributes:true,attributeFilter:['hidden']});
export function awaitingPracticeAnswer(){return pendingResidence;}
export function preparePractice(query){
 if(document.getElementById('quick').hidden)return;
 let q=norm(query);const g=++requestEpoch;
 if(pendingResidence){
  if(/annulla/.test(q)){pendingResidence=false;originalRequest='';document.getElementById('practiceOutput').replaceChildren();speak('Richiesta annullata');return;}
  if(/^(italiano|italiana|ue|europeo|europea|comunitario|extra ue|extracomunitario|extracomunitaria|non comunitario|romeno|rumeno|romena|rumena)$/.test(q.trim())){q=originalRequest+' '+q;pendingResidence=false;originalRequest='';}
  else{ speak('Indica italiano, europeo oppure extra UE.');return;}
 }
 const outputPanel=document.getElementById('practiceOutput');
 if(/residenza/.test(q)&&!/italian|rumen|romen|europe|comunitari|\bue\b/.test(q)){
  pendingResidence=true;originalRequest=q;outputPanel.replaceChildren();const question='Il cittadino è italiano, europeo oppure extra UE?';add(outputPanel,'p',question);for(const answer of ['Italiano','Europeo','Extra UE']){const b=add(outputPanel,'button',answer);b.onclick=()=>preparePractice(answer);}speak(question);return;
 }
 const matches=services.filter(([office,title,keywords])=>keywords.split(' ').some(k=>k.length>=4&&new RegExp('\\b'+k+'\\b').test(q)));
 const output=document.getElementById('practiceOutput');output.replaceChildren();
 if(matches.length!==1){add(output,'p',matches.length?'Specificare una sola pratica.':'Pratica non riconosciuta. Indicare il tipo di procedimento.');return;}
 const [office,title,,url,note]=matches[0];
 add(output,'h3','Fascicolo preparatorio: '+title);add(output,'p',office);add(output,'p',note);
 const forms=directForms[title]||[];
 const selected=title!=='Cambio di residenza'?forms:forms.filter(([label])=>/italian/.test(q)?!label.includes('Allegato'):/extra|non comunitario/.test(q)?!label.includes('Allegato B'):!label.includes('Allegato A'));
 const files=add(output,'ul','');for(const [label,href] of selected){const a=add(add(files,'li',''),'a',label);a.href=href;a.target='_blank';a.rel='noopener noreferrer';}
 if(!selected.length)add(output,'p','Moduli individuali non ancora verificati: consultare la fonte ufficiale.');
 procedure(output,office,title,url);speak('Ho preparato il fascicolo preliminare per '+title+'. Verifica i moduli e i requisiti ufficiali.');
 planAdministrative(q).then(plan=>{if(g===requestEpoch&&!document.getElementById('quick').hidden&&plan)startCase(plan);});
 add(output,'p','Fascicolo preliminare: moduli non compilati. Verificare requisiti aggiornati e documenti del cittadino nel sistema autorizzato.');
}
document.getElementById('preparePractice').onclick=()=>preparePractice(document.getElementById('practiceRequest').value);
