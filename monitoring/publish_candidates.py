"""Publish archived candidate metadata only, using explicitly authorized ADC."""
import argparse, hashlib, json, pathlib, re, urllib.parse
from archive_documents import allowed
from probe import SOURCES
ROOT=pathlib.Path(__file__).parent

def records(root=ROOT):
    extracted={r.get('sha256'):r for r in json.loads((root/'extracted.json').read_text())}
    for r in json.loads((root/'documents.json').read_text()):
        d=r.get('sha256',''); url=r.get('url',''); final=r.get('finalUrl','')
        if r.get('status')!='ARCHIVED_NOT_VERIFIED' or not re.fullmatch('[a-f0-9]{64}',d): continue
        try:
            host=urllib.parse.urlsplit(url).hostname
            if host not in {urllib.parse.urlsplit(u).hostname for u in SOURCES.values()} or not allowed(url,host) or not allowed(final,host): continue
            data=(root/'documents'/d).read_bytes()
            if len(data)>10_000_000 or hashlib.sha256(data).hexdigest()!=d: continue
        except (OSError,ValueError): continue
        e=extracted.get(d,{})
        yield d, {'sha256':d,'sourceUrl':url,'finalUrl':final,'checkedAt':r.get('checkedAt'),'bytes':len(data),'status':'ARCHIVED_NOT_VERIFIED','referenceYear':None,'extractionStatus':e.get('status','NOT_EXTRACTED')}

def main():
    p=argparse.ArgumentParser();p.add_argument('--project',required=True);p.add_argument('--database',required=True);p.add_argument('--apply',action='store_true');a=p.parse_args()
    rows=list(records());print(f'{len(rows)} candidate records; not verified observations')
    if not a.apply:return
    from google.cloud import firestore
    db=firestore.Client(project=a.project,database=a.database)
    for digest,row in rows: db.collection('municipalities').document('084011').collection('document_candidates').document(digest).set(row)
if __name__=='__main__':main()
