"""Explicit live probe: consumes one request per configured provider; no personal data."""
import argparse, os, sys
from router import Router, load_configs

def probe(configs, quota_path, transport=None):
    results = {}
    for config in configs:
        name = config['provider']
        try:
            Router([config], transport=transport, quota_path=quota_path).answer('Rispondi soltanto OK. Test tecnico senza dati personali.')
            results[name] = True
        except Exception:
            results[name] = False
    return results

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--live', action='store_true', required=True)
    parser.parse_args()
    results = probe(load_configs(), os.getenv('CIVITAS_QUOTA_DB', 'quota.sqlite3'))
    for name, ok in results.items(): print(name + ': ' + ('PASS' if ok else 'FAIL'))
    sys.exit(0 if sum(results.values()) >= 2 else 1)
