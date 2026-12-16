import tkinter as tk
from tkinter import ttk
from bridge import ROOT
from printers import printer_inventory,print_word,print_pdf

def main():
    root=tk.Tk();root.title("Sindaco — Stampa documenti")
    status=tk.StringVar()
    files=[str(p.relative_to(ROOT)) for p in (ROOT/"Generati").rglob("*") if p.suffix.lower() in {".pdf",".docx"} and p.is_file() and p.resolve().is_relative_to((ROOT/"Generati").resolve())]
    printers=printer_inventory()
    document=tk.StringVar()
    printer=tk.StringVar(value=printers["default"] or "")
    copies=tk.StringVar(value="1")
    for label,var,values in [("Documento",document,files),("Stampante",printer,[p["name"] for p in printers["printers"]])]:
        ttk.Label(root,text=label).pack(pady=5)
        ttk.Combobox(root,textvariable=var,values=values,state="readonly",width=65).pack(padx=12)
    ttk.Label(root,text="Numero copie").pack(pady=5)
    ttk.Spinbox(root,from_=1,to=20,textvariable=copies).pack()
    def submit():
        button.configure(state="disabled")
        try:
            fn=print_pdf if document.get().lower().endswith(".pdf") else print_word
            result=fn(document.get(),printer.get(),int(copies.get()))
            status.set("Richiesta inviata. Verificare la stampa fisica.")
        except Exception as exc:status.set("Stampa non confermata: "+type(exc).__name__)
        finally:button.configure(state="normal")
    button=ttk.Button(root,text="Stampa",command=submit);button.pack(pady=12)
    ttk.Label(root,textvariable=status).pack(pady=8)
    root.mainloop()
if __name__=="__main__":main()
