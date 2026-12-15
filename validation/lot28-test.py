import sys, tempfile, unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'ai-gateway'))
from healthcheck import probe
class Test(unittest.TestCase):
 def test_probe(self):
  configs=[dict(provider=n,key='test',model='test:free',daily_limit=1,minute_limit=1) for n in ('groq','openrouter')]
  def transport(url,*args):
   if 'groq' in url: raise OSError()
   return {'choices':[{'message':{'content':'OK'}}]}
  with tempfile.TemporaryDirectory() as d:
   p=str(Path(d)/'q.db')
   self.assertEqual(probe(configs,p,transport),{'groq':False,'openrouter':True})
   self.assertEqual(probe(configs,p,transport),{'groq':False,'openrouter':False})
 def test_empty(self): self.assertEqual(probe([],None),{})
if __name__=='__main__': unittest.main()
