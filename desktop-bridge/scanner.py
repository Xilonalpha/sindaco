import sys
import uuid
from bridge import ROOT

def scanner_inventory():
    if sys.platform!="win32":
        raise RuntimeError("Windows richiesto")
    import win32com.client
    manager=win32com.client.Dispatch("WIA.DeviceManager")
    return {"scanners":[{"id":str(d.DeviceID),"name":str(d.Properties("Name").Value)} for d in manager.DeviceInfos if d.Type==1]}

def scan_interactive():
    """Local interactive scan; no silent remote acquisition."""
    if sys.platform!="win32":
        raise RuntimeError("Windows richiesto")
    import win32com.client
    dialog=win32com.client.Dispatch("WIA.CommonDialog")
    image=dialog.ShowAcquireImage(1,0,0,"{B96B3CAF-0728-11D3-9D7B-0000F81EF32E}",True,True,False)
    if image is None:
        return {"status":"cancelled"}
    folder=(ROOT/"Scansioni").resolve()
    if not folder.is_relative_to(ROOT.resolve()):
        raise ValueError("Cartella non valida")
    folder.mkdir(parents=True,exist_ok=True)
    path=folder/(str(uuid.uuid4())+".png")
    if str(image.FormatID).upper()!="{B96B3CAF-0728-11D3-9D7B-0000F81EF32E}":
        raise ValueError("Formato scansione non supportato")
    image.SaveFile(str(path))
    return {"status":"saved","file":str(path.relative_to(ROOT))}
