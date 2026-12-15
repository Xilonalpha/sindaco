import sys,tempfile,pathlib,json,hashlib,unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]/'monitoring'))
from publish_candidates import records
class Test(unittest.TestCase):
 def test_candidates(self):
  with tempfile.TemporaryDirectory() as t:
   p=pathlib.Path(t);(p/'documents').mkdir();b=b'test fixture';d=hashlib.sha256(b).hexdigest();(p/'documents'/d).write_bytes(b);u='https://www.aicaonline.it/test';r=dict(sha256=d,url=u,finalUrl=u,status='ARCHIVED_NOT_VERIFIED');(p/'extracted.json').write_text('[]')
   for patch,expected in [({},1),({'finalUrl':'https://example.com'},0),({'status':'CONFIRMED'},0),({'sha256':'../bad'},0),({'url':'http://www.aicaonline.it/test'},0)]:
    (p/'documents.json').write_text(json.dumps([dict(r,**patch)]));out=list(records(p));self.assertEqual(len(out),expected)
    if out:self.assertIsNone(out[0][1]['referenceYear'])
   (p/'documents.json').write_text(json.dumps([r]));(p/'documents'/d).write_bytes(b'changed');self.assertEqual(list(records(p)),[])
if __name__=='__main__':unittest.main()
