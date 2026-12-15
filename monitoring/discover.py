"""Discover candidate document links, never promote them to verified observations."""
import datetime, hashlib, json, pathlib, urllib.request, urllib.parse
from html.parser import HTMLParser
from probe import SOURCES
class Links(HTMLParser):
    def __init__(self): super().__init__(); self.links=[]; self.href=None; self.label=[]
    def handle_starttag(self,tag,attrs):
        if tag=='a': self.href=dict(attrs).get('href'); self.label=[]
    def handle_data(self,data):
        if self.href: self.label.append(data)
    def handle_endtag(self,tag):
        if tag=='a' and self.href: self.links.append((self.href,' '.join(' '.join(self.label).split()))); self.href=None

def candidates(body,base):
    p=Links(); p.feed(body); result={}
    for href,label in p.links:
        url=urllib.parse.urljoin(base,href); u=urllib.parse.urlsplit(url)
        if u.scheme!='https' or u.hostname!=urllib.parse.urlsplit(base).hostname or u.username or u.password: continue
        if '2026' not in (label+' '+url): continue
        url=urllib.parse.urldefrag(url)[0]
        result[url]={'url':url,'label':label[:500],'status':'CANDIDATE_NOT_VERIFIED','referenceYear':None}
    return list(result.values())[:500]

def run():
    rows=[]
    for name in ('comune','aica'):
        url=SOURCES[name]; row={'source':name,'url':url,'checkedAt':datetime.datetime.now(datetime.timezone.utc).isoformat(),'candidates':None}
        try:
            with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'CivitasSourceMonitor/1.0'}),timeout=20) as r:
                body=r.read(2000001)
                if len(body)>2000000: raise ValueError('Response too large')
                row.update(sha256=hashlib.sha256(body).hexdigest(),finalUrl=r.url,candidates=candidates(body.decode(r.headers.get_content_charset() or 'utf-8',errors='replace'),r.url),status='DISCOVERY_ONLY')
        except Exception as e: row.update(status='UNAVAILABLE',error=str(e))
        rows.append(row)
    path=pathlib.Path(__file__).with_name('candidates.json'); tmp=path.with_suffix('.tmp'); tmp.write_text(json.dumps(rows,ensure_ascii=False,indent=2)); tmp.replace(path)
if __name__=='__main__': run()
