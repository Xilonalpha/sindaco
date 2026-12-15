import sys, unittest, os
sys.path.insert(0,os.path.join(os.path.dirname(__file__),'../ai-gateway'))
from router import Router,load_configs
class Test(unittest.TestCase):
 def config(self,name): return dict(provider=name,key='test',model='test:free',daily_limit=1,minute_limit=1)
 def test_fallback(self):
  def send(url,*args):
   if 'groq' in url: raise OSError()
   return {'choices':[{'message':{'content':'ok'}}]}
  r=Router([self.config('groq'),self.config('openrouter')],send); self.assertEqual(r.answer('test')['provider'],'openrouter')
  with self.assertRaises(RuntimeError): r.answer('test')
 def test_empty(self):
  with self.assertRaises(RuntimeError): Router([]).answer('test')
 def test_invalid(self):
  with self.assertRaises(ValueError): Router([]).answer('')
 def test_allowlist(self):
  from unittest.mock import patch
  with patch.dict(os.environ,{'OPENROUTER_API_KEY':'test','OPENROUTER_MODEL':'paid','OPENROUTER_FREE_ONLY_CONFIRMED':'yes'},clear=True): self.assertEqual(load_configs(),[])
if __name__=='__main__': unittest.main()
