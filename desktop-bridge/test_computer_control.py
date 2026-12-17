import unittest
from unittest.mock import patch
import computer_control as cc

class PlanTests(unittest.TestCase):
    def setUp(self):
        self.catalog=patch.object(cc,"approved_application",return_value=(None,{"name":{"actions":["fill"]},"save":{"actions":["invoke"]}}))
        self.catalog.start()
        self.addCleanup(self.catalog.stop)
    @patch.object(cc,"perform")
    def test_reject_unknown_before_execution(self,perform):
        with self.assertRaises(ValueError):
            cc.execute_plan("app",1,[{"control":"name","action":"fill","value":"test"},{"control":"save","action":"read"}])
        perform.assert_not_called()
    @patch.object(cc,"perform",return_value={"status":"verified"})
    def test_approval(self,perform):
        result=cc.execute_plan("app",1,[{"control":"name","action":"fill","value":"test"},{"control":"save","action":"invoke"}])
        self.assertEqual(result["status"],"approval_required")
        self.assertEqual(perform.call_count,1)
    @patch.object(cc,"perform",side_effect=RuntimeError())
    def test_stop(self,perform):
        result=cc.execute_plan("app",1,[{"control":"name","action":"fill","value":"test"}]*2)
        self.assertEqual(result["status"],"interrupted")
        self.assertEqual(perform.call_count,1)

    @patch.object(cc,"perform",return_value={"status":"verified"})
    def test_multiple_fields_then_approved_button(self,perform):
        steps=[{"control":"name","action":"fill","value":"first"},
               {"control":"name","action":"fill","value":"second"},
               {"control":"save","action":"invoke"}]
        result=cc.execute_plan("app",1,steps,approve_invoke=lambda key:key=="save")
        self.assertEqual(result["status"],"completed")
        self.assertEqual(result["completed"],3)
        self.assertEqual(perform.call_args_list[-1].args,("app",1,"save","invoke",None))

    @patch.object(cc,"perform")
    def test_explicit_denial_never_invokes(self,perform):
        result=cc.execute_plan("app",1,[{"control":"save","action":"invoke"}],
                               approve_invoke=lambda _:False)
        self.assertEqual(result["status"],"approval_required")
        perform.assert_not_called()
