import tkinter as tk
from tkinter import ttk
import subprocess
import sys
from pathlib import Path
from urllib.parse import urlsplit

def main():
    root=tk.Tk()
    root.title("Sindaco Desktop")
    root.geometry("560x480")
    origin=tk.StringVar()
    status=tk.StringVar(value="Inserire l'indirizzo HTTPS del portale autorizzato.")
    children=[]
    ttk.Label(root,text="Sindaco — Comune di Canicattì",font=("Segoe UI",18)).pack(pady=18)
    ttk.Entry(root,textvariable=origin,width=55).pack(pady=8)
    def start(mode):
        try:
            if mode=="server":
                u=urlsplit(origin.get())
                if u.scheme!="https" or not u.hostname or u.path or u.query or u.fragment or u.username:
                    raise ValueError("Origine HTTPS non valida")
                if any(m=="server" and p.poll() is None for m,p in children):
                    status.set("Servizio già avviato.");return
            args=[sys.executable] if getattr(sys,"frozen",False) else [sys.executable,str(Path(__file__).resolve())]
            args += [mode]
            if mode=="server":args += ["--origin",origin.get()]
            p=subprocess.Popen(args,creationflags=getattr(subprocess,"CREATE_NEW_CONSOLE",0))
            children.append((mode,p))
            status.set("Servizio avviato. Verificare la finestra aperta.")
        except Exception as exc:status.set(str(exc))
    ttk.Button(root,text="Collega al portale",command=lambda:start("server")).pack(pady=10)
    ttk.Button(root,text="Scansiona e prepara fascicolo",command=lambda:start("scan")).pack(pady=10)
    ttk.Button(root,text="Stampa documenti",command=lambda:start("print")).pack(pady=10)
    ttk.Button(root,text="Compila applicazioni comunali",command=lambda:start("computer")).pack(pady=10)
    ttk.Label(root,textvariable=status,wraplength=460).pack(pady=12)
    def close():
        for mode,p in children:
            if mode=="server" and p.poll() is None:p.terminate()
        root.destroy()
    root.protocol("WM_DELETE_WINDOW",close)
    root.mainloop()

if __name__=="__main__":
    if len(sys.argv)>1 and sys.argv[1]=="server":
        import argparse
        from server import serve
        parser=argparse.ArgumentParser()
        parser.add_argument("--origin",required=True)
        args=parser.parse_args(sys.argv[2:])
        serve(args.origin,8766)
    elif len(sys.argv)>1 and sys.argv[1]=="scan":
        from scan_review import main as scan
        scan()
    elif len(sys.argv)>1 and sys.argv[1]=="print":
        from print_dialog import main as print_main
        print_main()
    elif len(sys.argv)>1 and sys.argv[1]=="computer":
        from computer_dialog import main as computer_main
        computer_main()
    else:main()
