import re
from docx import Document
from bridge import document_path

TOKEN = re.compile(r"\{\{([A-Za-z0-9_]+)\}\}")

def paragraphs(container):
    yield from container.paragraphs
    for table in container.tables:
        for row in table.rows:
            for cell in row.cells:
                yield from paragraphs(cell)

def all_paragraphs(doc):
    yield from paragraphs(doc)
    for section in doc.sections:
        yield from paragraphs(section.header)
        yield from paragraphs(section.footer)

def inspect(name):
    doc = Document(document_path(name))
    return sorted({key for p in all_paragraphs(doc) for key in TOKEN.findall(p.text)})

def fill(name, output, values):
    source, target = document_path(name), document_path(output)
    if source.suffix.lower() != ".docx" or target.suffix.lower() != ".docx":
        raise ValueError("Solo DOCX")
    required = set(inspect(name))
    if not required or set(values) != required:
        raise ValueError("Campi mancanti o sconosciuti")
    if any(not isinstance(v,str) or not v.strip() or len(v)>4000 or TOKEN.search(v) for v in values.values()):
        raise ValueError("Valori non validi")
    doc = Document(source)
    count = 0
    for p in all_paragraphs(doc):
        if not TOKEN.search(p.text):
            continue
        if any(TOKEN.search(r.text) for r in p.runs):
            for r in p.runs:
                r.text, n = TOKEN.subn(lambda m: values[m.group(1)], r.text)
                count += n
        if TOKEN.search(p.text):
            raise ValueError("Segnaposto diviso tra stili: correggere il modello")
    target.parent.mkdir(parents=True, exist_ok=True)
    created = False
    try:
        with target.open("xb") as f:
            created = True
            doc.save(f)
        if inspect(output):
            raise ValueError("Segnaposto residui")
    except Exception:
        if created:
            target.unlink(missing_ok=True)
        raise
    return {"output":output,"replacements":count,"legal_completeness_verified":False}
