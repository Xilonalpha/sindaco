import importlib.util, unittest
from pathlib import Path
root=Path(__file__).resolve().parents[1]
s=importlib.util.spec_from_file_location('signing',root/'deployment/check-google-signing.py'); m=importlib.util.module_from_spec(s); s.loader.exec_module(m)
class Signing(unittest.TestCase):
    def setUp(self):
        self.h='ab'*20; self.p='com.example'; self.o={'client_type':1,'android_info':{'package_name':self.p,'certificate_hash':self.h}}; self.c={'client':[{'client_info':{'android_client_info':{'package_name':self.p}},'oauth_client':[self.o]}]}
    def test_match(self): self.assertTrue(m.matches(self.c,self.p,':'.join(['AB']*20)))
    def test_wrong_hash(self): self.assertFalse(m.matches(self.c,self.p,'cd'*20))
    def test_wrong_package(self): self.assertFalse(m.matches(self.c,'other',self.h))
    def test_wrong_type(self): self.o['client_type']=3; self.assertFalse(m.matches(self.c,self.p,self.h))
    def test_empty(self): self.assertFalse(m.matches({},self.p,self.h))
    def test_invalid(self): self.assertFalse(m.matches(self.c,self.p,'ab'))
if __name__=='__main__': unittest.main()
