"""Archive candidate source bytes, not verified municipal observations."""
import hashlib,json,pathlib,urllib.request,urllib.parse,datetime
from probe import SOURCES
ROOT=pathlib.Path(__file__).parent
LIMIT=10_000_000
def allowed(url,host):
 u=urllib.parse.urlsplit(url);return u.scheme=='https' and u.hostname==host and not u.username and not u.password and u.port in (None,443)
class Restricted(urllib.request.HTTPRedirectHandler):
 def __init__(self,host): self.host=host
 def redirect_request(self,req,fp,code,msg,headers,newurl):
  if not allowed(newurl,self.host): raise ValueError('Redirect outside source')
  return super().redirect_request(req,fp,code,msg,headers,newurl)
def run():
 archive=ROOT/'documents';archive.mkdir(exist_ok=True);results=[]
 for source in json.loads((ROOT/'candidates.json').read_text()):
  host=urllib.parse.urlsplit(SOURCES[source['source']]).hostname
  for candidate in (source.get('candidates') or [])[:20]:
   url=candidate['url'];row={'url':url,'checkedAt':datetime.datetime.now(datetime.timezone.utc).isoformat(),'referenceYear':None}
   try:
    if not allowed(url,host): raise ValueError('Outside source')
    with urllib.request.build_opener(Restricted(host)).open(urllib.request.Request(url,headers={'User-Agent':'CivitasSourceMonitor/1.0'}),timeout=20) as r:
     body=r.read(LIMIT+1)
     if len(body)>LIMIT: raise ValueError('Too large')
     digest=hashlib.sha256(body).hexdigest();(archive/digest).write_bytes(body);row.update(sha256=digest,bytes=len(body),contentType=r.headers.get_content_type(),finalUrl=r.url,status='ARCHIVED_NOT_VERIFIED')
   except Exception as e: row.update(status='UNAVAILABLE',error=str(e))
   results.append(row)
 tmp=ROOT/'documents.tmp';tmp.write_text(json.dumps(results,ensure_ascii=False,indent=2));tmp.replace(ROOT/'documents.json')
if __name__=='__main__':run()
