import sys,pathlib,unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]/'monitoring'))
from notify_staff import eligible
class Test(unittest.TestCase):
 def test_roles(self):
  for role,code,expected in [('SINDACO','084011',True),('OPERATORE','084011',True),('AUDITOR','084011',False),('CITTADINO','084011',False),('SINDACO','other',False),('', '084011',False)]:
   self.assertEqual(eligible(dict(municipalRole=role,municipalityCode=code)),expected)
  self.assertFalse(eligible({}))
if __name__=='__main__':unittest.main()
