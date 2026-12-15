from pathlib import Path
import unittest
class Registry(unittest.TestCase):
 def test_shared_paths(self):
  s=Path('app/src/main/java/com/example/data/repository/CivicCloudRepository.kt').read_text(); r=Path('firestore.rules').read_text()
  for n in ('problems','interventions','institutional_imports'):
   self.assertNotIn(f'db.collection("users").document(uid).collection("{n}")',s)
   self.assertIn(f'db.collection("municipalities").document("084011").collection("{n}")',s)
   self.assertIn(f'match /municipalities/{{municipalityId}}/{n}/',r)
 def test_no_rules_relaxation(self):
  r=Path('firestore.rules').read_text(); self.assertIn("request.auth.token.municipalityCode == '084011'",r); self.assertIn("request.auth.token.municipalRole != 'AUDITOR'",r)
if __name__=='__main__': unittest.main()
