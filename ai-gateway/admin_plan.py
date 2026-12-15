import json

PROCEDURES = ("residenza","cie","matrimonio","divorzio","certificati","nascita","morte","edilizia","tributi","suap","protocollo","sociale","scuola","elettorale")
OPERATIONS = ("prepare","inspect","fill","print")
CITIZENSHIP = ("italiano","ue","extra_ue","unknown")

def plan(router, data):
    if not isinstance(data, dict) or set(data) != {"procedure","citizenship","operations"}:
        raise ValueError("Richiesta non valida")
    procedure, citizenship, operations = data["procedure"],data["citizenship"],data["operations"]
    if procedure not in PROCEDURES or citizenship not in CITIZENSHIP or not isinstance(operations,list) or not operations or len(operations)>4 or any(o not in OPERATIONS for o in operations):
        raise ValueError("Parametri non validi")
    if len(set(operations)) != len(operations):
        raise ValueError("Operazioni duplicate")
    prompt = "Proponi un piano amministrativo preliminare. Restituisci solo JSON con chiave steps, lista di azioni tra quelle richieste, senza testo libero. Non inventare moduli o requisiti. Dati pubblici: "+json.dumps(data)
    result = router.answer(prompt)
    parsed = json.loads(result["answer"])
    if not isinstance(parsed,dict) or set(parsed)!={"steps"}:
        raise ValueError("Risposta AI non valida")
    steps=parsed["steps"]
    if not isinstance(steps,list) or any(not isinstance(s,str) for s in steps) or len(steps)!=len(operations) or set(steps)!=set(operations):
        raise ValueError("Piano AI non autorizzato")
    if steps != sorted(steps,key=OPERATIONS.index):
        raise ValueError("Ordine non sicuro")
    return {"procedure":procedure,"steps":steps,"provider":result["provider"],"requires_local_templates":True,"legal_validation":False}
