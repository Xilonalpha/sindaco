export const transitions={SEGNALATO:['IN_VERIFICA'],IN_VERIFICA:['CONFERMATO','SEGNALAZIONE_SMENTITA'],CONFERMATO:['RISOLTO'],RISOLTO:[],SEGNALAZIONE_SMENTITA:[]};
export function nextStatuses(status){return transitions[status]??[];}
export function safePoint(r){return r.gpsConsentGranted===true&&r.locationPrecision==='PUNTO'&&Number.isFinite(r.latitude)&&Number.isFinite(r.longitude)&&Math.abs(r.latitude)<=90&&Math.abs(r.longitude)<=180;}
export async function verifyPhoto(blob,expected){if(blob.type!=='image/jpeg'||blob.size===0||blob.size>5000000||!/^[a-f0-9]{64}$/.test(expected??''))return false;const hash=await crypto.subtle.digest('SHA-256',await blob.arrayBuffer());return Array.from(new Uint8Array(hash),b=>b.toString(16).padStart(2,'0')).join('')===expected;}
