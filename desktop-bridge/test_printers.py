import unittest
from unittest.mock import patch
import printers

class PrintTests(unittest.TestCase):
    def test_invalid_copies(self):
        for count in (0,21,True,"2"):
            with self.assertRaises(ValueError):
                printers.print_pdf("Generati/a.pdf","printer",count)
    def test_missing_document(self):
        with patch("bridge.document_path") as path:
            path.return_value.suffix=".pdf"
            path.return_value.is_file.return_value=False
            with self.assertRaises(ValueError):
                printers.print_pdf("Generati/a.pdf","printer",1)
