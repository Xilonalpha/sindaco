import {prepareCase,executeCase,listPrinters} from './desktop-client.js';
const $=id=>document.getElementById(id);
let epoch=0, request=null, fields=[], printControls=null;
function clear(){epoch++;request=null;fields=[];printControls=null;$('caseFields').replaceChildren();$('caseRun').disabled=true;$('caseStatus').textContent='';}
function valid(g){return g===epoch&&!$('quick').hidden;}
export async function startCase(plan){
 if($('quick').hidden||!plan)return;
 clear();const g=epoch;
 if(plan.procedure==='residenza'&&plan.citizenship==='unknown'){$('caseStatus').textContent='Specificare cittadinanza italiana, UE o extra UE.';return;}
 request={procedure:plan.procedure,citizenship:plan.citizenship,case_id:crypto.randomUUID(),values:{},print_requested:plan.steps.includes('print')};
 $('caseStatus').textContent='Analisi dei modelli locali...';
 try{
 const result=await prepareCase(request);if(!valid(g))return;
 if(result.status==='needs_information'){
 for(const item of result.missing){
 const label=document.createElement('label');label.style.display='block';label.textContent=item.document+' — '+item.field+' ';
 const input=document.createElement('input');input.autocomplete='off';input.maxLength=4000;label.append(input);$('caseFields').append(label);fields.push({item,input});
 }
 $('caseStatus').textContent='Completare '+fields.length+' campi richiesti. Non dettare dati personali al microfono del browser.';
 }else if(result.status==='ready'){$('caseStatus').textContent='Fascicolo pronto per la generazione.';}
 else{throw Error('unexpected');}
 if(request.print_requested){
 const inventory=await listPrinters();if(!valid(g))return;
 const label=document.createElement('label');label.textContent='Stampante ';
 const select=document.createElement('select');
 for(const p of inventory.printers){const option=document.createElement('option');option.value=p.name;option.textContent=p.name;option.selected=p.name===inventory.default;select.append(option);}
 const copies=document.createElement('input');copies.type='number';copies.min='1';copies.max='20';copies.value='1';copies.setAttribute('aria-label','Numero copie');
 label.append(select);$('caseFields').append(label,document.createTextNode(' Numero copie '),copies);
 printControls={select,copies};
 if(!select.value){$('caseStatus').textContent='Nessuna stampante disponibile.';return;}
 }
 $('caseRun').disabled=false;
 }catch(e){if(valid(g))$('caseStatus').textContent='Collegare il computer e verificare il catalogo dei modelli approvati.';}
}
$('caseRun').onclick=async()=>{
 if(!request||$('quick').hidden||$('caseRun').disabled)return;
 const g=epoch, data={...request,values:Object.create(null)};
 for(const {item,input} of fields){
 if(!input.value.trim()){input.focus();return;}
 if(!Object.hasOwn(data.values,item.document))data.values[item.document]=Object.create(null);
 data.values[item.document][item.field]=input.value;
 }
 if(data.print_requested){const copies=Number(printControls?.copies.value);const printer=printControls?.select.value;if(!printer||!Number.isInteger(copies)||copies<1||copies>20){$('caseStatus').textContent='Selezionare stampante e copie valide.';return;}data.print_options={printer,copies};}
 $('caseRun').disabled=true;
 try{
 const check=await prepareCase(data);if(!valid(g))return;
 if(check.status!=='ready'){$('caseStatus').textContent='Campi mancanti o modelli modificati.';$('caseRun').disabled=false;return;}
 const result=await executeCase(data);if(!valid(g))return;
 $('caseFields').replaceChildren();fields=[];request=null;
 $('caseStatus').textContent=result.status==='completed'?'Fascicolo generato: '+data.case_id+(data.print_requested?' — inviato al gestore di stampa.':''):'Esecuzione interrotta. Verificare i documenti locali prima di riprovare.';
 }catch(e){if(valid(g)){$('caseStatus').textContent='Esito incerto: verificare il fascicolo locale prima di riprovare.';request=null;}}
};
$('caseCancel').onclick=clear;
new MutationObserver(()=>{if($('quick').hidden)clear();}).observe($('quick'),{attributes:true,attributeFilter:['hidden']});
$('desktopDisconnect').addEventListener('click',clear);
