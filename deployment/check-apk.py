"""Verify APK signing fingerprint against an explicitly authorized certificate."""
import argparse, re, subprocess, sys

def normalize(value):
    value=value.replace(':','').strip().lower()
    if not re.fullmatch(r'[0-9a-f]{64}',value): raise ValueError('Expected SHA-256 certificate fingerprint')
    return value

def verify(output, expected):
    fingerprints=re.findall(r'^Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F:]+)\s*$',output,re.M)
    return len(fingerprints)==1 and normalize(fingerprints[0])==normalize(expected)

if __name__=='__main__':
    p=argparse.ArgumentParser(); p.add_argument('apk'); p.add_argument('--apksigner',required=True); p.add_argument('--expected',required=True); a=p.parse_args()
    result=subprocess.run([a.apksigner,'verify','--print-certs',a.apk],capture_output=True,text=True)
    ok=result.returncode==0 and verify(result.stdout,a.expected)
    print('APK certificate: '+('PASS' if ok else 'FAIL'))
    sys.exit(0 if ok else 1)
