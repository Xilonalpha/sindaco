import json, os, sys
from pathlib import Path
from urllib.parse import urlparse
root=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(root/'ai-gateway'))
from router import load_configs
checks={}
config=json.loads((root/'app/google-services.json').read_text())
checks['firebase_project_matches']=config['project_info']['project_id']==os.getenv('CIVITAS_FIREBASE_PROJECT')
url=urlparse(os.getenv('CIVITAS_AI_URL',''))
checks['gateway_https']=url.scheme=='https' and bool(url.hostname) and url.path=='/ai' and not url.username and not url.password and not url.query and not url.fragment
try:
    providers=load_configs()
    checks['provider_configured']=bool(providers)
    checks['fallback_configured']=len(providers)>=2
except ValueError:
    checks['provider_configured']=False
    checks['fallback_configured']=False
for name,ok in checks.items(): print(f'{name}: {"PASS" if ok else "NOT READY"}')
print('Configuration checks only; no live authentication, billing or provider verification.')
sys.exit(0 if all(checks.values()) else 1)
