import json
import uuid
from bridge import ROOT
from cases import case_documents, prepare_case, execute_case
from citizen_fields import map_reviewed_values

def initial_values(procedure,citizenship,case_id,reviewed):
    docs=case_documents(procedure,citizenship,case_id)
    mapping=json.loads((ROOT/"Configurazione"/"campi.json").read_text(encoding="utf-8"))
    selected={d["template"]:mapping.get(d["template"],{}) for d in docs}
    return map_reviewed_values(reviewed,selected)

def open_case_window(parent,reviewed):
    import tkinter as tk
    from tkinter import ttk
    from cases import PROCEDURES
    window=tk.Toplevel(parent)
    window.title("Sindaco — Fascicolo locale")
    procedure=tk.StringVar(value="residenza")
    citizenship=tk.StringVar(value="unknown")
    printing=tk.BooleanVar(value=False)
    ttk.Combobox(window,textvariable=procedure,values=sorted(PROCEDURES),state="readonly").pack(padx=12,pady=8)
    ttk.Combobox(window,textvariable=citizenship,values=["unknown","italiano","ue","extra_ue"],state="readonly").pack(padx=12,pady=8)
    ttk.Checkbutton(window,text="Stampa dopo la compilazione",variable=printing).pack()
    status=tk.StringVar(value="Selezionare la procedura.")
    ttk.Label(window,textvariable=status,wraplength=600).pack(pady=8)
    area=ttk.Frame(window);area.pack(fill="both",expand=True)
    state={}
    def prepare():
        for child in area.winfo_children():child.destroy()
        state.clear();run.configure(state="disabled")
        try:
            p,c,i=procedure.get(),citizenship.get(),str(uuid.uuid4())
            values=initial_values(p,c,i,reviewed)
            result=prepare_case(p,c,i,values,printing.get())
            entries=[]
            for item in result.get("missing",[]):
                ttk.Label(area,text=item["document"]+" — "+item["field"]).pack(anchor="w")
                field=ttk.Entry(area,width=60);field.pack(fill="x")
                entries.append((item,field))
            state.update(p=p,c=c,i=i,values=values,entries=entries,printing=printing.get())
            status.set("Verificare i campi e generare il fascicolo.")
            run.configure(state="normal")
        except Exception as exc:status.set("Preparazione non riuscita: "+type(exc).__name__)
    def execute():
        run.configure(state="disabled")
        try:
            for item,field in state["entries"]:
                if not field.get().strip():
                    status.set("Completare tutti i campi.");run.configure(state="normal");return
                state["values"].setdefault(item["document"],{})[item["field"]]=field.get()
            result=execute_case(state["p"],state["c"],state["i"],state["values"],state["printing"])
            status.set("Esito: "+result["status"]+" — "+state["i"])
            state.clear()
            for child in area.winfo_children():child.destroy()
        except Exception as exc:status.set("Verificare i file locali: "+type(exc).__name__)
    ttk.Button(window,text="Prepara",command=prepare).pack(pady=8)
    run=ttk.Button(window,text="Genera fascicolo",command=execute,state="disabled");run.pack(pady=8)
