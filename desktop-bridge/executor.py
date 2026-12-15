import json
import sys
from bridge import execute, document_path
from pdf_forms import fill as fill_pdf, inspect as inspect_pdf
from word_forms import fill as fill_word, inspect as inspect_word

def run(plan):
    if not isinstance(plan, list) or not 1 <= len(plan) <= 50:
        raise ValueError("Piano non valido")
    allowed = {"inspect_pdf", "inspect_word", "fill_pdf", "fill_word", "open", "print"}
    for step in plan:
        if not isinstance(step, dict) or step.get("action") not in allowed:
            raise ValueError("Azione non consentita")
        document_path(step["name"])
        if step["action"].startswith("fill_"):
            document_path(step["output"])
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
