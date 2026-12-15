"""Reachability only. Run periodically with cron; never creates observations."""
import urllib.request, hashlib, json, datetime, pathlib
SOURCES={'comune':'https://www.comune.canicatti.ag.it/','aica':'https://www.aicaonline.it/','ingv':'https://webservices.ingv.it/fdsnws/event/1/version'}
def run():
    out=[]
    for name,url in SOURCES.items():
        row={'source':name,'url':url,'checkedAt':datetime.datetime.now(datetime.timezone.utc).isoformat(),'eligibleRecords':None}
        try:
            with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'CivitasSourceMonitor/1.0'}),timeout=15) as r:
                body=r.read(2000001);row.update(httpStatus=r.status,finalUrl=r.url,sha256=hashlib.sha256(body).hexdigest() if len(body)<=2000000 else None,status='REACHABLE_NOT_VALIDATED')
        except Exception as e: row.update(status='UNAVAILABLE',error=str(e))
        out.append(row)
    p=pathlib.Path(__file__).with_name('latest.json');tmp=p.with_suffix('.tmp');tmp.write_text(json.dumps(out,indent=2));tmp.replace(p)
if __name__=='__main__':run()
