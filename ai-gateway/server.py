import json, os
import firebase_admin
from firebase_admin import auth
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from router import Router, load_configs
from admin_plan import plan
router=Router(load_configs(), quota_path=os.environ.get("CIVITAS_QUOTA_DB", "quota.sqlite3")); firebase_admin.initialize_app(options={'projectId':os.environ['CIVITAS_FIREBASE_PROJECT']})
class Handler(BaseHTTPRequestHandler):
    def log_message(self,*args): pass
    def reply(self,status,data):
        body=json.dumps(data).encode(); self.send_response(status); self.send_header('Content-Type','application/json'); self.send_header('Cache-Control','no-store'); self.end_headers(); self.wfile.write(body)
    def do_POST(self):
        if self.path not in ('/ai','/admin-plan'): return self.reply(404,{})
        try:
            header=self.headers.get('Authorization','')
            if not header.startswith('Bearer '): raise ValueError()
            claims=auth.verify_id_token(header[7:],check_revoked=True)
            roles = ('SINDACO','ASSESSORE','DIRIGENTE') if self.path == '/ai' else ('AMMINISTRATORE','DIRIGENTE','TECNICO_COMUNALE','OPERATORE','PROTEZIONE_CIVILE')
            if claims.get('municipalityCode') != '084011' or claims.get('municipalRole') not in roles: return self.reply(403,{})
        except Exception: return self.reply(401,{})
        try:
            n=int(self.headers.get('Content-Length','0'))
            if not 0<n<=100000: raise ValueError()
            self.connection.settimeout(10); data=json.loads(self.rfile.read(n)); result=plan(router,data) if self.path == '/admin-plan' else router.answer(data['prompt']); self.reply(200,result)
        except (ValueError,KeyError,TypeError): self.reply(400,{'error':'Richiesta non valida'})
        except Exception: self.reply(503,{'error':'AI gratuita non disponibile'})
ThreadingHTTPServer(('127.0.0.1',8780),Handler).serve_forever()
