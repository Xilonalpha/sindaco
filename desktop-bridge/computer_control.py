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
