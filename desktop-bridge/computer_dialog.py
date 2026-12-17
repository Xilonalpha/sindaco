"""Native local interface; citizen values never leave the workstation."""
import tkinter as tk
from tkinter import ttk, messagebox
from computer_control import running_applications, discover_controls, execute_plan

from computer_control import approved_application
from citizen_fields import map_reviewed_values

def reviewed_prefill(app_id, reviewed):
    _, controls = approved_application(app_id)
    mapping = {key: spec['citizen_field'] for key, spec in controls.items()
               if 'fill' in spec['actions'] and spec.get('control_type') == 'Edit' and 'citizen_field' in spec}
    return map_reviewed_values(reviewed, {app_id: mapping})[app_id]

def main(parent=None, reviewed=None):
    root = tk.Toplevel(parent) if parent is not None else tk.Tk()
    root.title("Sindaco - Compilazione applicazioni")
    root.geometry("780x650")
    selection = tk.StringVar()
    apps = {}
    fields = {}
    buttons = []
    ttk.Label(root, text="Applicazione autorizzata", font=("Arial", 16)).pack(pady=10)
    combo = ttk.Combobox(root, textvariable=selection, state="readonly", width=65)
    combo.pack()
    status = tk.StringVar(value="Selezionare un'applicazione aperta.")
    ttk.Label(root, textvariable=status, wraplength=720).pack(pady=8)
    canvas = tk.Canvas(root)
    scroll = ttk.Scrollbar(root, orient="vertical", command=canvas.yview)
    canvas.configure(yscrollcommand=scroll.set)
    scroll.pack(side="right", fill="y")
    canvas.pack(fill="both", expand=True)
    panel = ttk.Frame(canvas)
    canvas.create_window((0,0), window=panel, anchor="nw")
    panel.bind("<Configure>", lambda _: canvas.configure(scrollregion=canvas.bbox("all")))

    def clear():
        fields.clear()
        buttons.clear()
        for child in panel.winfo_children():
            child.destroy()

    def refresh():
        clear()
        apps.clear()
        selection.set("")
        combo.configure(values=[])
        try:
            for app in running_applications():
                apps[f"{app['application']} (PID {app['pid']})"] = app
            combo.configure(values=list(apps))
            status.set("Selezionare un'applicazione." if apps else "Nessuna applicazione autorizzata aperta.")
        except Exception as exc:
            status.set("Inventario non disponibile: " + type(exc).__name__)

    def load(_=None):
        clear()
        app = apps.get(selection.get())
        if not app:
            return
        try:
            prefill = reviewed_prefill(app["application"], reviewed or {})
            for item in discover_controls(app["application"], app["pid"]):
                if not item["available"]:
                    continue
                key = item["control"]
                if "fill" in item["actions"]:
                    enabled = tk.BooleanVar()
                    value = tk.StringVar(value=prefill.get(key, ""))
                    ttk.Checkbutton(panel, text=key, variable=enabled).pack(anchor="w", pady=4)
                    ttk.Entry(panel, textvariable=value, width=65).pack(anchor="w")
                    fields[key] = (enabled, value)
                if "invoke" in item["actions"]:
                    buttons.append(key)
            status.set("Selezionare i campi da compilare.")
            for key in buttons:
                ttk.Button(panel, text="Esegui: " + key, command=lambda k=key: run(k)).pack(anchor="w", pady=5)
        except Exception as exc:
            clear()
            status.set("Lettura non riuscita: " + type(exc).__name__)

    def run(button=None):
        app = apps.get(selection.get())
        if not app:
            return
        steps = [{"control": key, "action": "fill", "value": value.get()}
                 for key, (enabled, value) in fields.items() if enabled.get()]
        if button:
            steps.append({"control": button, "action": "invoke"})
        if not steps:
            status.set("Nessuna operazione selezionata.")
            return
        try:
            result = execute_plan(app["application"], app["pid"], steps,
                approve_invoke=lambda key: messagebox.askyesno("Autorizzazione locale",
                    "Eseguire il pulsante " + key + "? Verificare i dati prima di confermare."))
            status.set(f"Esito: {result['status']}; operazioni completate: {result['completed']}.")
            if result["status"] == "completed":
                clear()
        except Exception as exc:
            status.set("Operazione non riuscita: " + type(exc).__name__)

    ttk.Button(root, text="Aggiorna applicazioni", command=refresh).pack(pady=5)
    ttk.Button(root, text="Compila campi selezionati", command=run).pack(pady=8)
    combo.bind("<<ComboboxSelected>>", load)
    refresh()
    if parent is None:
        root.mainloop()

if __name__ == "__main__":
    main()
