export function briefing(reports,jobs,now=new Date()){
 const open=reports.filter(r=>!['RISOLTO','SEGNALAZIONE_SMENTITA'].includes(r.moderationStatus));
 const counts=new Map(); for(const r of open){const k=r.category||'Non classificato';counts.set(k,(counts.get(k)||0)+1);}
 return ['XILON CIVITAS AI — Quadro operativo riservato',`Generato: ${now.toISOString()}`,'Copertura: solo registri disponibili; non censimento cittadino.',`Segnalazioni aperte: ${open.length}`, ...[...counts].sort((a,b)=>b[1]-a[1]).map(([k,v])=>`${k}: ${v}`),`Interventi registrati: ${jobs.length}`,`Interventi completati: ${jobs.filter(j=>j.status==='COMPLETATO').length}`,'Nessuna stima di perdita idrica senza misurazioni.'].join('\n');
}
export function newConfirmed(previous,current){return current.filter(r=>r.moderationStatus==='CONFERMATO'&&previous.has(r.id)&&previous.get(r.id)!=='CONFERMATO');}
