import tkinter as tk
from tkinter import ttk, messagebox
from scanner import scan_interactive
from ocr_engine import recognize
from citizen_fields import extract_candidates
from local_case import open_case_window

def main():
    root=tk.Tk()
    root.title("Sindaco — Scansione e verifica")
    root.geometry("800x600")
    status=tk.StringVar(value="Acquisire un documento. Il testo OCR deve essere verificato.")
    ttk.Label(root,textvariable=status,wraplength=760).pack(padx=12,pady=12)
    text=tk.Text(root,wrap="word")
    text.pack(fill="both",expand=True,padx=12,pady=12)
    def acquire():
        text.delete("1.0","end")
        try:
            scan=scan_interactive()
            if scan["status"]!="saved":
                status.set("Scansione annullata.")
                return
            result=recognize(scan["file"])
            text.insert("1.0",result["text"])
            candidates=extract_candidates(result["text"])
            status.set("Testo non verificato — campi candidati: "+(", ".join(candidates) or "nessuno")+". Confrontare con il documento originale.")
        except Exception as exc:
            status.set("Operazione non riuscita: "+type(exc).__name__)
    def review(target='case'):
        from tkinter import simpledialog
        candidates=extract_candidates(text.get('1.0','end'))
        reviewed={}
        for key,entry in candidates.items():
            value=simpledialog.askstring('Verifica dato',key+' — confrontare con originale',initialvalue=entry['candidates'][0] if len(entry['candidates'])==1 else '',parent=root)
            if value and value.strip():reviewed[key]={'value':value.strip(),'verified':True}
        if target == 'computer':
            from computer_dialog import main as open_editor
            open_editor(root, reviewed)
        else:
            open_case_window(root,reviewed)
    ttk.Button(root,text='Verifica dati e prepara fascicolo',command=review).pack(pady=8)
    ttk.Button(root,text='Verifica dati e compila applicazione',command=lambda:review('computer')).pack(pady=8)
    ttk.Button(root,text="Scansiona e riconosci",command=acquire).pack(pady=8)
    ttk.Button(root,text="Chiudi",command=root.destroy).pack(pady=8)
    root.mainloop()

if __name__=="__main__":
    main()
