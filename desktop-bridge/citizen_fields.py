import re
from datetime import datetime

LABELS={
 "nome":r"nome",
 "cognome":r"cognome",
 "codice_fiscale":r"codice fiscale",
 "data_nascita":r"data di nascita",
 "luogo_nascita":r"luogo di nascita",
 "indirizzo":r"indirizzo|residenza",
}
def extract_candidates(text):
    if not isinstance(text,str) or len(text)>200000:
        raise ValueError("Testo non valido")
    result={}
    for key,label in LABELS.items():
        values=[]
        for match in re.finditer(r"(?im)^\s*(?:"+label+r")[ \t]*:[ \t]*([^\r\n]{1,240})$",text):
            value=match.group(1).strip()
            if key=="codice_fiscale":
                value=value.upper()
                if not re.fullmatch(r"[A-Z0-9]{16}",value): continue
            if key=="data_nascita":
                try: datetime.strptime(value,"%d/%m/%Y")
                except ValueError: continue
            if value and value not in values: values.append(value)
        if values: result[key]={"candidates":values,"verified":False}
    return result

def map_reviewed_values(reviewed,mapping):
    if not isinstance(reviewed,dict) or not isinstance(mapping,dict):
        raise ValueError("Mappatura non valida")
    result={}
    for document,fields in mapping.items():
        if not isinstance(fields,dict): raise ValueError("Campi non validi")
        result[document]={}
        for field,key in fields.items():
            if key not in LABELS: raise ValueError("Campo non autorizzato")
            entry=reviewed.get(key)
            if entry is None: continue
            if entry.get("verified") is not True: continue
            value=entry.get("value")
            if not isinstance(value,str) or not value.strip() or len(value)>240:
                raise ValueError("Valore non valido")
            result[document][field]=value
    return result
