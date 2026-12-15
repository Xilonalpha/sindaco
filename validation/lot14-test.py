import sys, unittest, urllib.request, urllib.error
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'ai-gateway'))
from router import Router, NoRedirect
class Tests(unittest.TestCase):
 def test_paid_block(self):
  r=Router([dict(provider='openrouter',model='paid',key='test',daily_limit=1,minute_limit=1)],lambda *a:self.fail('paid request'))
  with self.assertRaises(RuntimeError): r.answer('test')
 def test_redirect(self):
  with self.assertRaises(urllib.error.HTTPError): NoRedirect().redirect_request(urllib.request.Request('https://example.org'),None,302,'',{},'https://example.net')
 def test_unknown(self):
  with self.assertRaises(RuntimeError): Router([dict(provider='unknown')]).answer('test')
 def test_ui(self):
  s=(Path(__file__).resolve().parents[1]/'app/src/main/java/com/example/ui/screens/AssistantScreen.kt').read_text()
  self.assertIn('RISPOSTA NON VERIFICATA',s); self.assertIn('pending = q',s); self.assertIn('it-IT',s)
if __name__=='__main__': unittest.main()
