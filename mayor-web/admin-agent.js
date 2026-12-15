import {adminPlanUrl} from './config.js';
const categories=[
 ['residenza',/\bresidenza\b/],['cie',/carta (di )?identit[aà]|\bcie\b/],['matrimonio',/matrimonio/],['divorzio',/divorzio|separazione/],['certificati',/certificat/],['nascita',/nascita/],['morte',/morte|decesso/],['edilizia',/edilizi/],['tributi',/tributi|\bimu\b|\btari\b/],['suap',/\bsuap\b/],['protocollo',/protocollo/],['sociale',/sociale/],['scuola',/scuola/],['elettorale',/elettoral/]];
let session=null;
export function setAgentSession(user){session=user;}
export function classify(text){
 const q=text.toLowerCase(), matches=categories.filter(([,r])=>r.test(q));
 if(matches.length!==1)return null;
 const citizenship=/extra\s*ue|extracomunitar|non comunitar/.test(q)?'extra_ue':/italian/.test(q)?'italiano':/rumen|romen|europe|comunitar|\bue\b/.test(q)?'ue':'unknown';
 const operations=['prepare','inspect','fill'];
 if(/stamp/.test(q))operations.push('print');
 return {procedure:matches[0][0],citizenship,operations};
}
export async function planAdministrative(text){
 const intent=classify(text), user=session;
 if(!intent)return null;
 const fallback={...intent,steps:intent.operations,provider:'local-rules'};
 if(!adminPlanUrl||!user)return fallback;
 try{
  const url=new URL(adminPlanUrl,location.origin);
  if(url.origin!==location.origin||url.protocol!=='https:')throw Error('origin');
  const response=await fetch(url,{method:'POST',headers:{Authorization:'Bearer '+await user.getIdToken(),'Content-Type':'application/json'},body:JSON.stringify(intent),redirect:'error',cache:'no-store',signal:AbortSignal.timeout(20000)});
  if(!response.ok)throw Error('gateway');
  const plan=await response.json();
  if(session!==user)return null;
  if(plan.procedure!==intent.procedure||JSON.stringify(plan.steps)!==JSON.stringify(intent.operations))throw Error('plan');
  return {...intent,steps:plan.steps,provider:'AI'};
 }catch(e){return session===user?fallback:null;}
}
