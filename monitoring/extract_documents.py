"""Extract candidate PDF text locally; never certify date or truth automatically."""
import hashlib,json,pathlib,subprocess,tempfile,re
ROOT=pathlib.Path(__file__).parent

def extract(row,root=ROOT):
    result={'sha256':row.get('sha256'),'referenceYear':None,'status':'NOT_EXTRACTED'}
    digest=row.get('sha256','')
    if row.get('status')!='ARCHIVED_NOT_VERIFIED' or not re.fullmatch('[a-f0-9]{64}',digest): return result
    try:
        data=(root/'documents'/digest).read_bytes()
        if len(data)>10_000_000 or hashlib.sha256(data).hexdigest()!=digest: raise ValueError('Integrity mismatch')
        if not data.startswith(b'%PDF-'): return result
        with tempfile.TemporaryDirectory() as tmp:
            src=pathlib.Path(tmp)/'input.pdf';src.write_bytes(data)
            dst=pathlib.Path(tmp)/'text.txt'
            subprocess.run(['pdftotext','-f','1','-l','100','-enc','UTF-8',str(src),str(dst)],check=True,timeout=30,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
            with dst.open('rb') as f: text=f.read(1_000_001)
            if len(text)>1_000_000: raise ValueError('Text limit exceeded')
        if not text.strip(): return dict(result,status='OCR_REQUIRED')
        out=root/'extracted';out.mkdir(exist_ok=True);(out/digest).write_bytes(text)
        return dict(result,status='EXTRACTED_NOT_VERIFIED',textSha256=hashlib.sha256(text).hexdigest(),pagesLimit=100)
    except (OSError,ValueError,subprocess.SubprocessError) as e: return dict(result,status='EXTRACTION_FAILED',error=type(e).__name__)

def run():
    rows=json.loads((ROOT/'documents.json').read_text());tmp=ROOT/'extracted.tmp';tmp.write_text(json.dumps([extract(r) for r in rows],indent=2));tmp.replace(ROOT/'extracted.json')
if __name__=='__main__':run()
