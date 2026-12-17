let token='';
export function disconnectDesktop(){token='';}
async function request(path,data){
 if(!token)throw new Error('Collegare Sindaco Desktop');
 const response=await fetch('http://127.0.0.1:8766/'+path,{method:'POST',headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify(data),credentials:'omit',redirect:'error',cache:'no-store',signal:AbortSignal.timeout(60000)});
 if(!response.ok)throw new Error('Operazione locale non riuscita');
 return response.json();
}
export async function connectDesktop(code){
 token=code.trim();
 try{return await request('health',{});}catch(e){disconnectDesktop();throw e;}
}
export const prepareLocal=(documents,values,print_requested=false)=>request('prepare',{documents,values,print_requested});
export const executeLocal=(documents,values,print_requested=false)=>request('execute',{documents,values,print_requested});
const quick=document.getElementById('quick');
if(quick)new MutationObserver(()=>{if(quick.hidden)disconnectDesktop();}).observe(quick,{attributes:true,attributeFilter:['hidden']});

export const listLocal=()=>request('documents',{});
export const inspectLocal=name=>request('inspect',{name});

export const prepareCase=data=>request('case/prepare',data);
export const executeCase=data=>request('case/execute',data);

export const listApplications=()=>request('computer/apps',{});
export const listControls=(application,pid)=>request('computer/controls',{application,pid});
export const launchApplication=application=>request('computer/launch',{application});
export const listPrinters=()=>request('printers',{});

export const printerQueue=name=>request('printers/queue',{name});
export const listScanners=()=>request('scanners',{});

export const openComputerEditor=()=>request('computer/open-editor',{});
