"""Local operator tool. No arbitrary shell commands or remote UI endpoint."""
import json
import sys
from pathlib import Path
from bridge import ROOT

def approved_application(app_id):
    catalog=json.loads((ROOT/"Configurazione"/"applicazioni.json").read_text(encoding="utf-8"))
    entry=catalog[app_id]
    exe=Path(entry["executable"])
    if not exe.is_absolute() or exe.suffix.lower()!=".exe" or not exe.is_file():
        raise ValueError("Applicazione non valida")
    return exe.resolve(),entry["controls"]

def connect(app_id,pid):
    if sys.platform!="win32":
        raise RuntimeError("Windows richiesto")
    import psutil
    from pywinauto import Application
    exe,controls=approved_application(app_id)
    if type(pid) is not int or pid<=0 or Path(psutil.Process(pid).exe()).resolve()!=exe:
        raise ValueError("Processo non autorizzato")
    app=Application(backend="uia").connect(process=pid,timeout=5)
    return app,controls

def perform(app_id,pid,control_id,action,value=None):
    app,controls=connect(app_id,pid)
    spec=controls[control_id]
    if action not in spec["actions"] or action not in {"read","fill","invoke"}:
        raise ValueError("Azione non autorizzata")
    windows=app.windows()
    if len(windows)!=1:
        raise ValueError("Finestra ambigua")
    matches=[c for c in windows[0].descendants() if c.element_info.automation_id==spec["automation_id"] and c.element_info.control_type==spec["control_type"]]
    if len(matches)!=1:
        raise ValueError("Controllo assente o ambiguo")
    target=matches[0]
    if not target.is_visible() or not target.is_enabled():
        raise ValueError("Controllo non disponibile")
    if action=="read":
        return {"value":target.get_value()}
    if action=="fill":
        if spec["control_type"]!="Edit" or not isinstance(value,str) or len(value)>4000:
            raise ValueError("Valore non valido")
        target.set_edit_text(value)
        if target.get_value()!=value:
            raise RuntimeError("Verifica del valore fallita")
        return {"status":"verified"}
    if spec["control_type"]!="Button":
        raise ValueError("Pulsante richiesto")
    target.invoke()
    return {"status":"invoked","effect_verified":False}


def running_applications():
    if sys.platform!="win32":
        raise RuntimeError("Windows richiesto")
    import psutil
    catalog=json.loads((ROOT/"Configurazione"/"applicazioni.json").read_text(encoding="utf-8"))
    approved={key:approved_application(key)[0] for key in catalog}
    result=[]
    for process in psutil.process_iter(["pid","exe"]):
        try:
            if not process.info["exe"]:
                continue
            path=Path(process.info["exe"]).resolve()
            for key,exe in approved.items():
                if path==exe:
                    result.append({"application":key,"pid":process.info["pid"]})
        except (OSError,psutil.Error):
            continue
    return result

def launch(app_id):
    if sys.platform!="win32":
        raise RuntimeError("Windows richiesto")
    import subprocess
    exe,_=approved_application(app_id)
    process=subprocess.Popen([str(exe)],cwd=str(exe.parent),shell=False)
    return {"pid":process.pid,"status":"started","window_verified":False}

def discover_controls(app_id,pid):
    app,controls=connect(app_id,pid)
    windows=app.windows()
    if len(windows)!=1:
        raise ValueError("Finestra ambigua")
    elements=windows[0].descendants()
    result=[]
    for key,spec in controls.items():
        matches=[c for c in elements if c.element_info.automation_id==spec["automation_id"] and c.element_info.control_type==spec["control_type"]]
        result.append({"control":key,"available":len(matches)==1 and matches[0].is_visible() and matches[0].is_enabled(),"actions":spec["actions"]})
    return result

def execute_plan(app_id,pid,steps,approve_invoke=None):
    if not isinstance(steps,list) or not 1<=len(steps)<=50:
        raise ValueError("Piano non valido")
    _,controls=approved_application(app_id)
    for step in steps:
        if not isinstance(step,dict) or not {"control","action"}<=set(step) or set(step)-{"control","action","value"}:
            raise ValueError("Passaggio non valido")
        action=step["action"]
        if action not in {"read","fill","invoke"} or action not in controls[step["control"]]["actions"]:
            raise ValueError("Azione non autorizzata")
        if action=="fill" and (not isinstance(step.get("value"),str) or len(step["value"])>4000):
            raise ValueError("Valore non valido")
    results=[]
    for index,step in enumerate(steps):
        try:
            if step["action"]=="invoke" and (approve_invoke is None or not approve_invoke(step["control"])):
                return {"status":"approval_required","completed":len(results),"next":index}
            result=perform(app_id,pid,step["control"],step["action"],step.get("value"))
            results.append({"index":index,"status":result.get("status","read")})
        except Exception as exc:
            return {"status":"interrupted","completed":len(results),"failed":index,"error":type(exc).__name__}
    return {"status":"completed","completed":len(results),"results":results}
