import json
import sys
from bridge import execute, document_path
from printers import print_pdf, print_word
from pdf_forms import fill as fill_pdf, inspect as inspect_pdf
from word_forms import fill as fill_word, inspect as inspect_word

def run(plan, print_options=None):
    if print_options is not None:
        if not isinstance(print_options,dict) or set(print_options)!={"printer","copies"} or not isinstance(print_options["printer"],str) or not print_options["printer"].strip() or type(print_options["copies"]) is not int or not 1<=print_options["copies"]<=20:
            raise ValueError("Opzioni stampa non valide")
    if not isinstance(plan, list) or not 1 <= len(plan) <= 50:
        raise ValueError("Piano non valido")
    allowed = {"inspect_pdf", "inspect_word", "fill_pdf", "fill_word", "open", "print"}
    planned_outputs = set()
    printing = False
    for step in plan:
        if not isinstance(step, dict) or step.get("action") not in allowed:
            raise ValueError("Azione non consentita")
        source = document_path(step["name"])
        if step["action"] == "print":
            printing = True
            if source not in planned_outputs:
                raise ValueError("Stampa di documento non generato nel piano")
        elif printing:
            raise ValueError("La stampa deve seguire tutte le operazioni di preparazione")
        if step["action"].startswith("fill_"):
            target = document_path(step["output"])
            if target == source or target.exists() or target in planned_outputs:
                raise ValueError("Destinazione non disponibile")
            planned_outputs.add(target)
            if not isinstance(step.get("values"), dict):
                raise ValueError("Valori mancanti")
    results = []
    generated = set()
    for index, step in enumerate(plan):
        action, name = step["action"], step["name"]
        try:
            if action.startswith("fill_"):
                fn = fill_pdf if action == "fill_pdf" else fill_word
                result = fn(name, step["output"], step["values"])
                generated.add(document_path(step["output"]))
            elif action.startswith("inspect_"):
                fn = inspect_pdf if action == "inspect_pdf" else inspect_word
                result = {"fields": fn(name)}
            else:
                if action == "print" and document_path(name) not in generated:
                    raise ValueError("Stampa automatica consentita solo per documenti prodotti nel piano")
                if action == "print" and print_options is not None:
                    fn = print_pdf if document_path(name).suffix.lower()==".pdf" else print_word
                    result = fn(name, **print_options)
                else:
                    result = execute(action, name)
            results.append({"step": index, "action": action, "status": "ok", "result": result})
        except Exception as exc:
            results.append({"step": index, "action": action, "status": "failed", "error_type": type(exc).__name__})
            return {"status": "stopped", "steps": results}
    return {"status": "completed", "steps": results, "legal_validation": False}

if __name__ == "__main__":
    try:
        result = run(json.load(sys.stdin))
        print(json.dumps(result, ensure_ascii=False))
        sys.exit(0 if result["status"] == "completed" else 1)
    except Exception as exc:
        print(json.dumps({"status":"rejected","error_type":type(exc).__name__}))
        sys.exit(1)
