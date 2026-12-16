import subprocess
import shutil
import sys
from pathlib import Path
from bridge import ROOT

def recognize(name):
    folder=(ROOT/"Scansioni").resolve()
    source=(ROOT/name).resolve(strict=True)
    if not folder.is_relative_to(ROOT.resolve()) or not source.is_relative_to(folder) or source.suffix.lower()!=".png" or not source.is_file():
        raise ValueError("Scansione non valida")
    if source.stat().st_size>25*1024*1024:
        raise ValueError("Scansione troppo grande")
    exe=shutil.which("tesseract")
    if not exe:
        raise RuntimeError("Tesseract non installato")
    result=subprocess.run([exe,str(source),"stdout","-l","ita","--psm","3"],capture_output=True,timeout=60,check=True)
    if len(result.stdout)>200000:
        raise ValueError("Testo troppo lungo")
    return {"text":result.stdout.decode("utf-8"),"language":"ita","verified":False,"requires_review":True}

if __name__=="__main__":
    import argparse
    import json
    parser=argparse.ArgumentParser()
    parser.add_argument("scan")
    args=parser.parse_args()
    print(json.dumps(recognize(args.scan),ensure_ascii=False))
