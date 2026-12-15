import {getMessaging,getToken,deleteToken,isSupported} from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-messaging.js';
import {doc,setDoc,deleteDoc,serverTimestamp} from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js';
export function startPush(app,db,user,vapidKey){
 const box=document.querySelector('#push');box.replaceChildren();let active=true;
 const status=document.createElement('p');box.append(status);
 if(!vapidKey){status.textContent='Notifiche push non configurate';return ()=>box.replaceChildren();}
 const on=document.createElement('button'),off=document.createElement('button');on.textContent='Attiva notifiche';off.textContent='Disattiva notifiche';box.append(on,off);
 const path=doc(db,'municipalities','084011','push_subscriptions',user.uid);
 on.onclick=async()=>{try{if(!await isSupported())throw Error('Browser non supportato');if(await Notification.requestPermission()!=='granted')throw Error('Permesso negato');const registration=await navigator.serviceWorker.register('./firebase-messaging-sw.js');const token=await getToken(getMessaging(app),{vapidKey,serviceWorkerRegistration:registration});if(!active)return;await setDoc(path,{token,updatedAt:serverTimestamp()});status.textContent='Notifiche attivate';}catch(e){status.textContent=e.message;}};
 off.onclick=async()=>{try{await deleteDoc(path);await deleteToken(getMessaging(app));status.textContent='Notifiche disattivate';}catch(e){status.textContent=e.message;}};
 return ()=>{active=false;box.replaceChildren();};
}
