import sys, tempfile, unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'ai-gateway'))
from router import Router
class Test(unittest.TestCase):
 def test_restart(self):
  with tempfile.TemporaryDirectory() as d:
   p=str(Path(d)/'q.db'); c=[dict(provider='groq',key='test',model='test',daily_limit=1,minute_limit=1)]
   send=lambda *a:{'choices':[{'message':{'content':'ok'}}]}
   self.assertEqual(Router(c,send,p).answer('test')['answer'],'ok')
   with self.assertRaises(RuntimeError): Router(c,send,p).answer('test')
 def test_no_legacy(self):
  root=Path(__file__).resolve().parents[1]/'mayor-web'
  for name in ('assistant.js','vision.js'): self.assertNotIn('firebase-ai.js',(root/name).read_text())
if __name__=='__main__': unittest.main()
