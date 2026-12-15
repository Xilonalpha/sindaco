import argparse
import json
from pypdf import PdfReader, PdfWriter
from bridge import document_path

def inspect(name):
    reader = PdfReader(document_path(name))
    return {key: {"type": str(field.get("/FT", ""))} for key, field in (reader.get_fields() or {}).items()}

def fill(name, output, values):
    source, target = document_path(name), document_path(output)
    if source.suffix.lower() != ".pdf" or target.suffix.lower() != ".pdf":
        raise ValueError("Solo PDF")
    fields = inspect(name)
    if not fields:
        raise ValueError("PDF senza campi compilabili: necessaria mappatura manuale")
    if not isinstance(values, dict) or not values:
        raise ValueError("Valori mancanti")
    for key, value in values.items():
        if key not in fields or fields[key]["type"] != "/Tx" or not isinstance(value, str) or len(value) > 4000:
            raise ValueError("Campo non supportato o valore non valido")
    writer = PdfWriter(clone_from=str(source))
    for page in writer.pages:
        writer.update_page_form_field_values(page, values, auto_regenerate=False)
    target.parent.mkdir(parents=True, exist_ok=True)
    created = False
    try:
        with target.open("xb") as stream:
            created = True
            writer.write(stream)
        actual = PdfReader(target).get_fields() or {}
        if any(str(actual.get(k, {}).get("/V", "")) != v for k,v in values.items()):
            raise ValueError("Verifica dei valori PDF fallita")
    except Exception:
        if created:
            target.unlink(missing_ok=True)
        raise
    return {"output": output, "verified_fields": len(values), "legal_completeness_verified": False}

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=["inspect", "fill"])
    parser.add_argument("name")
    parser.add_argument("--output")
    args = parser.parse_args()
    result = inspect(args.name) if args.action == "inspect" else fill(args.name, args.output, json.load(__import__("sys").stdin))
    print(json.dumps(result, ensure_ascii=False))
