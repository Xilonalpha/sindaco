import unittest,csv
from pathlib import Path
r=Path(__file__).resolve().parents[1]
class Audit(unittest.TestCase):
 def test_catalog(self):
  with (r/'validation/module-audit.csv').open() as f: rows=list(csv.DictReader(f))
  self.assertEqual([int(x['id']) for x in rows],list(range(1,41)))
  self.assertTrue(all(not x['unknown_sources'] and x['live_verified']=='NO' for x in rows))
 def test_status(self):
  s=(r/'app/src/main/java/com/example/data/repository/CivicIngestionRepository.kt').read_text()
  self.assertIn('confirmed ->',s);self.assertIn('it.observationKind == "MISURAZIONE_DIRETTA"',s);self.assertNotIn('modObs > 0 || modImports > 0 || hasSat || hasCitizen ->',s)
 def test_weather(self):
  s=(r/'app/src/main/java/com/example/data/remote/RealConnectors.kt').read_text()
  self.assertNotIn('moduleId = 23,',s);self.assertIn('p != null && et != null && p.isFinite() && et.isFinite()',s)
if __name__=='__main__':unittest.main()
