import unittest
from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
class Tests(unittest.TestCase):
 def test_speech(self):
  s=(root/'app/src/main/java/com/example/ui/screens/AssistantScreen.kt').read_text()
  for x in ['Locale.ITALY','engine.shutdown()','QUEUE_FLUSH','!msg.isStreaming','!msg.isError','Ferma audio']: self.assertIn(x,s)
 def test_manifest(self):
  tree=ET.parse(root/'app/src/main/AndroidManifest.xml'); self.assertTrue(any(x.get('{http://schemas.android.com/apk/res/android}name')=='android.intent.action.TTS_SERVICE' for x in tree.findall('./queries/intent/action')))
if __name__=='__main__': unittest.main()
