import unittest
from unittest.mock import patch
from executor import run

class PreflightTests(unittest.TestCase):
    @patch("executor.fill_word")
    def test_unrelated_print_rejected_before_fill(self, fill):
        with self.assertRaises(ValueError):
            run([{"action":"fill_word","name":"Modelli/a.docx","output":"Generati/test/a.docx","values":{}},{"action":"print","name":"Generati/test/b.docx"}])
        fill.assert_not_called()

    @patch("executor.fill_word")
    def test_duplicate_destination_rejected_before_fill(self, fill):
        step={"action":"fill_word","name":"Modelli/a.docx","output":"Generati/test/a.docx","values":{}}
        with self.assertRaises(ValueError):
            run([step,dict(step)])
        fill.assert_not_called()
