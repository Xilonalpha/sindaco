"""Local execution foundation. No network listener or remote command execution."""
import argparse
import json
import os
from pathlib import Path
import shutil
import sys

ROOT = Path.home() / "Sindaco" / "Pratiche"

def document_path(name):
    p = (ROOT / name).resolve()
    if not p.is_relative_to(ROOT.resolve()) or p.suffix.lower() not in {".pdf", ".docx", ".txt"}:
        raise ValueError("Documento non consentito")
    return p

def execute(action, name="", source=""):
    ROOT.mkdir(parents=True, exist_ok=True)
    if action == "list":
        return {"documents": [str(p.relative_to(ROOT)) for p in ROOT.rglob("*") if p.is_file() and p.suffix.lower() in {".pdf", ".docx", ".txt"} and p.resolve().is_relative_to(ROOT.resolve())]}
    p = document_path(name)
    if action == "import":
        src = Path(source).resolve(strict=True)
        if not src.is_file() or src.suffix.lower() != p.suffix.lower():
            raise ValueError("Formato non valido")
        p.parent.mkdir(parents=True, exist_ok=True)
        with src.open("rb") as f, p.open("xb") as out:
            shutil.copyfileobj(f, out)
        return {"imported": name}
    if not p.is_file():
        raise FileNotFoundError(name)
    if sys.platform != "win32":
        raise RuntimeError("Operazione disponibile su Windows")
    if action == "open":
        os.startfile(str(p))
        return {"opened": name}
    if action == "print":
        os.startfile(str(p), "print")
        return {"submitted_to_print_handler": name, "physical_print_verified": False}
    raise ValueError("Operazione sconosciuta")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=["list", "import", "open", "print"])
    parser.add_argument("--name", default="")
    parser.add_argument("--source", default="")
    args = parser.parse_args()
    try:
        print(json.dumps(execute(args.action, args.name, args.source), ensure_ascii=False))
    except Exception as exc:
        print(json.dumps({"error": str(exc)}, ensure_ascii=False))
        sys.exit(1)
