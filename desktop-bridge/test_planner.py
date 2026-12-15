import unittest
from unittest.mock import patch
from pathlib import Path
import planner

class PlannerTests(unittest.TestCase):
    def setUp(self):
        self.docs=[{"template":"a.docx","output":"out-a.docx"},{"template":"b.docx","output":"out-b.docx"}]
    @patch("planner.inspect_word",return_value=["name"])
    @patch("planner.document_path",side_effect=lambda n: Path(n))
    def test_missing(self, path, inspect):
        result=planner.prepare(self.docs, {})
        self.assertEqual(result["status"],"needs_information")
        self.assertEqual(len(result["missing"]),2)
    @patch("planner.inspect_word",return_value=["name"])
    @patch("planner.document_path",side_effect=lambda n: Path(n))
    def test_print_last(self,path,inspect):
        result=planner.prepare(self.docs,{"a.docx":{"name":"Test"},"b.docx":{"name":"Test"}},True)
        self.assertEqual([s["action"] for s in result["plan"]],["fill_word","fill_word","print","print"])
    @patch("planner.document_path",side_effect=lambda n: Path(n))
    def test_same_destination(self,path):
        with self.assertRaises(ValueError):
            planner.prepare([{"template":"a.docx","output":"a.docx"}],{})
if __name__=="__main__":
    unittest.main()
