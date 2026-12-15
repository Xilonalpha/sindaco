import importlib.util, unittest
from pathlib import Path
spec=importlib.util.spec_from_file_location('check',Path(__file__).resolve().parents[1]/'deployment/check-apk.py'); m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
class Test(unittest.TestCase):
    def test_match(self): self.assertTrue(m.verify('Signer #1 certificate SHA-256 digest: '+'ab'*32,'AB:'*31+'AB'))
    def test_mismatch(self): self.assertFalse(m.verify('Signer #1 certificate SHA-256 digest: '+'ab'*32,'cd'*32))
    def test_missing(self): self.assertFalse(m.verify('', 'ab'*32))
    def test_multiple(self): self.assertFalse(m.verify(('Signer #1 certificate SHA-256 digest: '+'ab'*32+'\n')*2,'ab'*32))
    def test_invalid(self):
        with self.assertRaises(ValueError): m.normalize('abc')
if __name__=='__main__': unittest.main()
