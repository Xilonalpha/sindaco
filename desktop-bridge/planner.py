"""Deterministic local planner; no personal information sent to external APIs."""
from bridge import document_path
from pdf_forms import inspect as inspect_pdf
from word_forms import inspect as inspect_word
from executor import run

def prepare(documents, values, print_requested=False):
    if not isinstance(documents, list) or not 1 <= len(documents) <= 16:
        raise ValueError("Elenco documenti non valido")
    if not isinstance(values, dict) or type(print_requested) is not bool:
        raise ValueError("Parametri non validi")
    plan, missing, outputs = [], [], set()
    for item in documents:
        name, output = item["template"], item["output"]
        source, target = document_path(name), document_path(output)
        if source == target or target.exists() or target in outputs:
            raise ValueError("Destinazione non disponibile")
        outputs.add(target)
        if source.suffix.lower() != target.suffix.lower():
            raise ValueError("Formato destinazione incompatibile")
        if source.suffix.lower() == ".pdf":
            fields = inspect_pdf(name)
            if not fields or any(f["type"] != "/Tx" for f in fields.values()):
                raise ValueError("Modulo PDF richiede mappatura o campi non supportati")
            action = "fill_pdf"
        elif source.suffix.lower() == ".docx":
            fields = inspect_word(name)
            if not fields:
                raise ValueError("Modello Word senza segnaposto")
            action = "fill_word"
        else:
            raise ValueError("Formato non supportato")
        supplied = values.get(name, {})
        if not isinstance(supplied, dict):
            raise ValueError("Valori non validi")
        for field in fields:
            if not isinstance(supplied.get(field), str) or not supplied[field].strip():
                missing.append({"document": name, "field": field})
        plan.append({"action":action,"name":name,"output":output,
                     "values":{f:supplied[f] for f in fields if f in supplied}})
    if missing:
        return {"status":"needs_information","missing":missing}
    if print_requested:
        plan.extend({"action":"print","name":item["output"]} for item in documents)
    return {"status":"ready","plan":plan}

def execute_request(documents, values, print_requested=False, print_options=None):
    prepared = prepare(documents, values, print_requested)
    if prepared["status"] != "ready":
        return prepared
    return run(prepared["plan"], print_options=print_options) if print_options is not None else run(prepared["plan"])
