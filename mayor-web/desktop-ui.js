import {connectDesktop,disconnectDesktop,listLocal,inspectLocal,prepareLocal,executeLocal} from './desktop-client.js';
const $=id=>document.getElementById(id);
const panel=$('desktopPanel'), status=$('desktopStatus'), select=$('desktopTemplate'), fields=$('desktopFields');
let generation=0, selected='', inputs=[];
function reset(){generation++;disconnectDesktop();$('desktopCode').value='';select.replaceChildren();fields.replaceChildren();inputs=[];selected='';$('desktopRun').disabled=true;$('desktopPrint').checked=false;status.textContent='Non collegato';}
function active(g){return g===generation&&!$('quick').hidden;}
$('desktopConnect').onclick=async()=>{
 if($('quick').hidden)return;
 const code=$('desktopCode').value;reset();const g=generation;
 try{await connectDesktop(code);const result=await listLocal();if(!active(g))return;
 for(const name of result.documents.filter(n=>/\.(pdf|docx)$/i.test(n))){const o=document.createElement('option');o.value=name;o.textContent=name;select.append(o);}
 status.textContent='Collegato. Seleziona un modello approvato.';
 }catch(e){if(active(g)){reset();status.textContent='Collegamento non riuscito.';}}
};
$('desktopInspect').onclick=async()=>{
 const g=++generation;fields.replaceChildren();inputs=[];selected='';$('desktopRun').disabled=true;
 try{const name=select.value;if(!name)return;const result=await inspectLocal(name);if(!active(g))return;
 const keys=Array.isArray(result.fields)?result.fields:Object.keys(result.fields);
 if(!keys.length||(!Array.isArray(result.fields)&&keys.some(k=>result.fields[k].type!=='/Tx')))throw Error('unsupported');
 selected=name;
 for(const key of keys){const label=document.createElement('label');label.style.display='block';label.textContent=key+' ';const input=document.createElement('input');input.autocomplete='off';input.maxLength=4000;label.append(input);fields.append(label);inputs.push([key,input]);}
 $('desktopRun').disabled=false;status.textContent='Compila i campi richiesti. I valori sono inviati al servizio locale.';
 }catch(e){if(active(g))status.textContent='Modello non compilabile o non disponibile.';}
};
$('desktopRun').onclick=async()=>{
 if($('quick').hidden||!selected)return;
 const g=generation, name=selected, values=Object.fromEntries(inputs.map(([k,i])=>[k,i.value]));
 const output='Generati/'+crypto.randomUUID()+name.slice(name.lastIndexOf('.'));
 const docs=[{template:name,output}], print=$('desktopPrint').checked;
 $('desktopRun').disabled=true;
 try{const plan=await prepareLocal(docs,{[name]:values},print);if(!active(g))return;
 if(plan.status!=='ready'){status.textContent='Completare tutti i campi richiesti.';return;}
 const result=await executeLocal(docs,{[name]:values},print);if(!active(g))return;
 status.textContent=result.status==='completed'?'Documento salvato: '+output+(print?' — inviato al gestore di stampa, esito fisico non verificato.':''):'Esecuzione interrotta. Verificare i file generati.';
 }catch(e){if(active(g))status.textContent='Operazione non riuscita. Verificare il servizio locale.';}
 finally{if(active(g))$('desktopRun').disabled=false;}
};
new MutationObserver(()=>{if($('quick').hidden)reset();}).observe($('quick'),{attributes:true,attributeFilter:['hidden']});
$('desktopDisconnect').onclick=reset;
reset();

export function desktopVoice(phrase){
 if($('quick').hidden)return false;
 const q=phrase.trim().replace(/[.!?]+$/,'');
 if(!/^(apri modulo|compila e salva|compila e stampa|annulla modulo)( |$)/.test(q))return false;
 $('quick').querySelector('[data-go="services"]')?.click();
 if(q==='annulla modulo'){generation++;fields.replaceChildren();inputs=[];selected='';$('desktopRun').disabled=true;status.textContent='Modulo annullato. Eventuali operazioni già inviate non sono revocate.';return true;}
 if(q.startsWith('apri modulo ')){
  const term=q.slice(12).trim().normalize('NFD').replace(/[\u0300-\u036f]/g,'');
  const matches=[...select.options].filter(o=>o.textContent.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'').includes(term));
  if(!term||matches.length!==1){status.textContent='Modello non trovato o ambiguo. Selezionare il modello.';return true;}
  select.value=matches[0].value;$('desktopInspect').click();return true;
 }
 if(q==='compila e salva'||q==='compila e stampa'){
  if(!selected||$('desktopRun').disabled){status.textContent='Aprire prima un modello disponibile.';return true;}
  if(inputs.some(([,i])=>!i.value.trim())){status.textContent='Completare i campi mancanti senza dettare dati personali al riconoscimento del browser.';inputs.find(([,i])=>!i.value.trim())?.[1].focus();return true;}
  $('desktopPrint').checked=q==='compila e stampa';$('desktopRun').click();return true;
 }
 status.textContent='Specificare il nome del modulo.';return true;
}
