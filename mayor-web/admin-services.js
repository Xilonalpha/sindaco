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
function render(){list.replaceChildren();const q=norm(input.value.trim());const terms=q.split(/\s+/).filter(Boolean);const rows=services.filter(s=>!q||terms.some(t=>t.length>=3&&norm(s.slice(0,3).join(' ')).includes(t)));add(list,'p',rows.length+' servizi trovati');for(const [office,title,keywords,url,note] of rows){const a=add(list,'article','');add(a,'h3',title);add(a,'p',office);add(a,'p',note);const link=add(a,'a','Consulta il portale istituzionale');link.href=url;link.target='_blank';link.rel='noopener noreferrer';}if(!rows.length)add(list,'p','Nessun servizio trovato. Prova una parola chiave o consulta il sito comunale.');}
input.addEventListener('input',render);document.getElementById('adminReset').onclick=()=>{input.value='';render();input.focus();};render();
new MutationObserver(()=>{if(document.getElementById('quick').hidden){input.value='';render();}}).observe(document.getElementById('quick'),{attributes:true,attributeFilter:['hidden']});
