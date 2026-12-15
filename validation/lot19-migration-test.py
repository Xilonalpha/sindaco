import sqlite3, pathlib, re
p=pathlib.Path(__file__).resolve().parents[1]/"app/src/main/java/com/example/data/local/CivicDatabase.kt"
s=p.read_text()
assert "fallbackToDestructiveMigration" not in s
sql=re.search(r'db.execSQL\("(CREATE TABLE[^"\n]+)"\)',s).group(1)
c=sqlite3.connect(":memory:")
c.execute("CREATE TABLE observations_2026 (id TEXT PRIMARY KEY)")
c.execute("INSERT INTO observations_2026 VALUES ('preserved')")
c.execute(sql); c.execute(sql)
assert c.execute("SELECT id FROM observations_2026").fetchone()==('preserved',)
cols=c.execute("PRAGMA table_info(local_citizen_reports_2026)").fetchall()
assert len(cols)==22 and cols[0][5]==1
print("PASS: SQL migration preserves existing table and creates 22-column citizen registry")
