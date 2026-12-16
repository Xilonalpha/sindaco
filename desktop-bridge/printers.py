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
