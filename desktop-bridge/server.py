"""Run locally with an explicitly approved web origin. No remote listener."""
import argparse
import hmac
import json
import secrets
import time
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import urlsplit
from planner import prepare, execute_request
from cases import prepare_case, execute_case
from computer_control import running_applications, discover_controls, launch
from printers import printer_inventory, queue_status
from scanner import scanner_inventory
from bridge import execute, document_path
from pdf_forms import inspect as inspect_pdf
from word_forms import inspect as inspect_word

def serve(origin, port):
    parsed = urlsplit(origin)
    if parsed.scheme != "https" or not parsed.hostname or parsed.path or parsed.query or parsed.fragment or parsed.username:
        raise ValueError("Origine HTTPS esatta richiesta")
    token = secrets.token_urlsafe(32)
    expires = time.monotonic() + 8*60*60
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, *args):
            pass
        def respond(self, status, data):
            body = json.dumps(data).encode()
            self.send_response(status)
            if self.headers.get("Origin") == origin:
                self.send_header("Access-Control-Allow-Origin", origin)
                self.send_header("Vary", "Origin")
            self.send_header("Content-Type", "application/json")
            self.send_header("Cache-Control", "no-store")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
        def trusted(self):
            return self.headers.get("Origin") == origin and self.headers.get("Host") == f"127.0.0.1:{port}"
        def do_OPTIONS(self):
            if not self.trusted():
                return self.respond(403, {"error":"origin"})
            self.send_response(204)
            self.send_header("Access-Control-Allow-Origin", origin)
            self.send_header("Access-Control-Allow-Methods", "POST")
            self.send_header("Access-Control-Allow-Headers", "Authorization, Content-Type")
            self.send_header("Access-Control-Allow-Private-Network", "true")
            self.end_headers()
        def do_POST(self):
            if time.monotonic() >= expires or not self.trusted() or not hmac.compare_digest(self.headers.get("Authorization",""), "Bearer "+token):
                return self.respond(403, {"error":"authorization"})
            try:
                self.connection.settimeout(10)
                size = int(self.headers.get("Content-Length","0"))
                if not 0 < size <= 262144 or self.headers.get("Content-Type") != "application/json":
                    return self.respond(400, {"error":"request"})
                data = json.loads(self.rfile.read(size))
                if not isinstance(data,dict):
                    return self.respond(400, {"error":"request"})
                if self.path == "/health":
                    result = {"status":"ready","version":1}
                elif self.path == "/computer/apps":
                    result = {"applications":running_applications()}
                elif self.path == "/computer/controls":
                    result = {"controls":discover_controls(data["application"],data["pid"])}
                elif self.path == "/computer/launch":
                    result = launch(data["application"])
                elif self.path == "/computer/open-editor":
                    import subprocess
                    import sys
                    from pathlib import Path
                    args = [sys.executable] if getattr(sys, "frozen", False) else [sys.executable, str(Path(__file__).with_name("launcher.py"))]
                    subprocess.Popen(args + ["computer"], shell=False)
                    result = {"status":"editor_started","window_verified":False}
                elif self.path == "/printers":
                    result = printer_inventory()
                elif self.path == "/printers/queue":
                    result = queue_status(data["name"])
                elif self.path == "/scanners":
                    result = scanner_inventory()
                elif self.path == "/documents":
                    result = execute("list")
                elif self.path == "/inspect":
                    name = data["name"]
                    suffix = document_path(name).suffix.lower()
                    if suffix not in {".pdf", ".docx"}:
                        raise ValueError("Formato non supportato")
                    result = {"fields": inspect_pdf(name) if suffix == ".pdf" else inspect_word(name)}
                elif self.path in {"/case/prepare","/case/execute"}:
                    fn = prepare_case if self.path == "/case/prepare" else execute_case
                    args = (data["procedure"],data["citizenship"],data["case_id"],data.get("values",{}),data.get("print_requested",False))
                    result = fn(*args, print_options=data.get("print_options")) if self.path == "/case/execute" else fn(*args)
                elif self.path in {"/prepare","/execute"}:
                    fn = prepare if self.path == "/prepare" else execute_request
                    args = (data["documents"], data.get("values",{}), data.get("print_requested",False))
                    result = fn(*args, print_options=data.get("print_options")) if self.path == "/execute" else fn(*args)
                else:
                    return self.respond(404, {"error":"route"})
                self.respond(200,result)
            except Exception as exc:
                self.respond(400,{"error":type(exc).__name__})
    server = HTTPServer(("127.0.0.1",port),Handler)
    print("Codice di collegamento temporaneo:",token,flush=True)
    server.serve_forever()

if __name__ == "__main__":
    p=argparse.ArgumentParser()
    p.add_argument("--origin",required=True)
    p.add_argument("--port",type=int,default=8766)
    a=p.parse_args()
    serve(a.origin,a.port)
