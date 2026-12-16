import unittest
from citizen_fields import extract_candidates,map_reviewed_values

class FieldTests(unittest.TestCase):
    def test_conflict(self):
        result=extract_candidates("Nome: Mario\nNome: Luca\nCognome: Rossi")
        self.assertEqual(result["nome"]["candidates"],["Mario","Luca"])
        self.assertFalse(result["nome"]["verified"])
    def test_invalid_date(self):
        self.assertNotIn("data_nascita",extract_candidates("Data di nascita: 31/02/2000"))
    def test_mapping(self):
        mapping={"a.pdf":{"Name":"nome","Surname":"cognome"},"b.docx":{"first":"nome"}}
        result=map_reviewed_values({"nome":{"value":"Mario","verified":True},"cognome":{"value":"Rossi","verified":False}},mapping)
        self.assertEqual(result,{"a.pdf":{"Name":"Mario"},"b.docx":{"first":"Mario"}})
