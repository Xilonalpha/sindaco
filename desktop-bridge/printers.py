import sys

def printer_inventory():
    if sys.platform != "win32":
        raise RuntimeError("Windows richiesto")
    import win32print
    flags=win32print.PRINTER_ENUM_LOCAL | win32print.PRINTER_ENUM_CONNECTIONS
    try:
        default=win32print.GetDefaultPrinter()
    except Exception:
        default=None
    printers=[]
    for item in win32print.EnumPrinters(flags,None,2):
        name=item["pPrinterName"]
        printers.append({"name":name,"default":name==default,"status_code":item["Status"],"queued_jobs":item["cJobs"]})
    return {"printers":printers,"default":default,"physical_print_verified":False}


def queue_status(name):
    if sys.platform != "win32":
        raise RuntimeError("Windows richiesto")
    import win32print
    if name not in {p["name"] for p in printer_inventory()["printers"]}:
        raise ValueError("Stampante non disponibile")
    handle=win32print.OpenPrinter(name)
    try:
        jobs=win32print.EnumJobs(handle,0,100,1)
        return {"printer":name,"jobs":[{"id":j["JobId"],"status_code":j["Status"],"pages":j["TotalPages"],"pages_printed":j["PagesPrinted"]} for j in jobs],"physical_print_verified":False}
    finally:
        win32print.ClosePrinter(handle)


def print_word(name,printer,copies=1):
    from bridge import ROOT,document_path
    if type(copies) is not int or not 1<=copies<=20:
        raise ValueError("Numero copie non valido")
    path=document_path(name)
    if path.suffix.lower()!=".docx" or not path.is_file() or not path.is_relative_to((ROOT/"Generati").resolve()):
        raise ValueError("Documento generato Word richiesto")
    if printer not in {p["name"] for p in printer_inventory()["printers"]}:
        raise ValueError("Stampante non disponibile")
    import win32com.client
    word=win32com.client.DispatchEx("Word.Application")
    doc=None
    previous=None
    try:
        word.Visible=False
        word.DisplayAlerts=0
        word.AutomationSecurity=3
        previous=word.ActivePrinter
        word.ActivePrinter=printer
        if word.ActivePrinter!=printer:
            raise RuntimeError("Nome stampante Word non corrispondente")
        doc=word.Documents.Open(str(path),ReadOnly=True,AddToRecentFiles=False)
        doc.PrintOut(Background=False,Copies=copies)
        return {"status":"submitted","copies":copies,"printer":printer,"physical_print_verified":False}
    finally:
        try:
            if doc is not None:doc.Close(False)
        finally:
            try:
                if previous is not None:word.ActivePrinter=previous
            finally:word.Quit(False)


def print_pdf(name,printer,copies=1):
    import subprocess
    import os
    from pathlib import Path
    from bridge import ROOT,document_path
    if type(copies) is not int or not 1<=copies<=20:
        raise ValueError("Numero copie non valido")
    path=document_path(name)
    if path.suffix.lower()!=".pdf" or not path.is_file() or not path.is_relative_to((ROOT/"Generati").resolve()):
        raise ValueError("Documento PDF generato richiesto")
    if printer not in {p["name"] for p in printer_inventory()["printers"]}:
        raise ValueError("Stampante non disponibile")
    candidates=[Path(os.environ[key])/"SumatraPDF"/"SumatraPDF.exe" for key in ("ProgramFiles","ProgramFiles(x86)","LOCALAPPDATA") if os.environ.get(key)]
    exe=next((p for p in candidates if p.is_file()),None)
    if exe is None:
        raise RuntimeError("SumatraPDF non installato")
    subprocess.run([str(exe),"-print-to",printer,"-print-settings",str(copies)+"x","-silent",str(path)],check=True,timeout=120)
    return {"status":"submitted","copies":copies,"printer":printer,"physical_print_verified":False}
