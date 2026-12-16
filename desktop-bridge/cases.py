import json
import uuid
from pathlib import Path
from bridge import ROOT, document_path
from planner import prepare, execute_request

PROCEDURES = {"residenza","cie","matrimonio","divorzio","certificati","nascita","morte","edilizia","tributi","suap","protocollo","sociale","scuola","elettorale"}

def case_documents(procedure, citizenship, case_id):
    if procedure not in PROCEDURES or citizenship not in {"italiano","ue","extra_ue","unknown"}:
        raise ValueError("Procedura non valida")
    if str(uuid.UUID(case_id)) != case_id:
        raise ValueError("Identificativo non valido")
    if procedure == "residenza" and citizenship == "unknown":
        raise ValueError("Specificare la cittadinanza")
    manifest = ROOT / "Configurazione" / "procedure.json"
    catalog = json.loads(manifest.read_text(encoding="utf-8"))
    entry = catalog[procedure]
    names = entry["common"] + entry.get(citizenship, [])
    if not isinstance(names,list) or not 1 <= len(names) <= 16 or len(set(names)) != len(names):
        raise ValueError("Catalogo non valido")
    documents = []
    for index,name in enumerate(names):
        if not isinstance(name,str) or not name.startswith("Modelli/"):
            raise ValueError("Modello non approvato")
        source = document_path(name)
        if not source.is_relative_to((ROOT / "Modelli").resolve()) or not source.is_file():
            raise ValueError("Modello non disponibile")
        documents.append({"template":name,"output":f"Generati/{case_id}/{index+1:02d}-{source.name}"})
    return documents

def prepare_case(procedure, citizenship, case_id, values, print_requested=False):
    docs = case_documents(procedure,citizenship,case_id)
    return prepare(docs,values,print_requested)

def execute_case(procedure, citizenship, case_id, values, print_requested=False, print_options=None):
    docs = case_documents(procedure,citizenship,case_id)
    return execute_request(docs,values,print_requested,print_options)
