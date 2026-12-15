"""Check actual signing SHA-1 against Android OAuth clients in Firebase config."""
import argparse, json, re, subprocess

def matches(config, package, sha1):
    norm=lambda s:s.replace(':','').lower()
    if not re.fullmatch('[0-9a-f]{40}',norm(sha1)): return False
    return any(c.get('client_info',{}).get('android_client_info',{}).get('package_name')==package and any(o.get('client_type')==1 and o.get('android_info',{}).get('package_name')==package and norm(o.get('android_info',{}).get('certificate_hash',''))==norm(sha1) for o in c.get('oauth_client',[])) for c in config.get('client',[]))

if __name__=='__main__':
    p=argparse.ArgumentParser(); p.add_argument('apk'); p.add_argument('--apksigner',required=True); p.add_argument('--config',default='app/google-services.json'); p.add_argument('--package',default='com.aistudio.xiloncivitas.krmvqt'); a=p.parse_args()
    r=subprocess.run([a.apksigner,'verify','--print-certs',a.apk],capture_output=True,text=True)
    hashes=re.findall(r'^Signer #\d+ certificate SHA-1 digest: ([0-9a-fA-F:]+)\s*$',r.stdout,re.M)
    ok=r.returncode==0 and len(hashes)==1 and matches(json.load(open(a.config)),a.package,hashes[0])
    print('Google OAuth certificate in bundled configuration: '+('PASS' if ok else 'NOT READY'))
    raise SystemExit(0 if ok else 1)
