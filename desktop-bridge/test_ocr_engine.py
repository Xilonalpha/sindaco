import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from types import SimpleNamespace
import ocr_engine as ocr

class OCRTests(unittest.TestCase):
    def test_local_scan(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            (root/"Scansioni").mkdir()
            (root/"Scansioni"/"test.png").write_bytes(b"fixture")
            with patch.object(ocr,"ROOT",root),patch.object(ocr.shutil,"which",return_value="tesseract"),patch.object(ocr.subprocess,"run",return_value=SimpleNamespace(stdout=b"test")) as run:
                result=ocr.recognize("Scansioni/test.png")
                self.assertFalse(result["verified"])
                self.assertTrue(result["requires_review"])
                self.assertEqual(result["text"],"test")
                self.assertIn("ita",run.call_args.args[0])
    def test_reject_outside_scan_folder(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            (root/"other.png").write_bytes(b"fixture")
            with patch.object(ocr,"ROOT",root),patch.object(ocr.subprocess,"run") as run:
                with self.assertRaises(ValueError):
                    ocr.recognize("other.png")
                run.assert_not_called()
