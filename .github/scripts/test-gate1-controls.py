import importlib.util
import unittest
from pathlib import Path


SCRIPT = Path(__file__).with_name("validate-gate1-controls.py")
SPEC = importlib.util.spec_from_file_location("gate1_controls", SCRIPT)
MODULE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MODULE)


class Gate1ControlsTest(unittest.TestCase):
    def setUp(self):
        import json

        self.policy = json.loads(MODULE.POLICY.read_text(encoding="utf-8"))

    def test_repository_policy_is_valid(self):
        self.assertEqual([], MODULE.validate(self.policy))

    def test_real_child_data_cannot_be_enabled_by_default(self):
        self.policy["defaults"]["collectChildPersonalData"] = True
        self.assertIn(
            "defaults.collectChildPersonalData must be false",
            MODULE.validate(self.policy),
        )

    def test_each_risk_requires_an_owner_control_evidence_and_release_check(self):
        self.policy["risks"][0]["ownerRole"] = ""
        self.assertIn(
            "risk R01 must include ownerRole",
            MODULE.validate(self.policy),
        )

    def test_child_voice_capture_remains_restricted(self):
        self.policy["restrictedFeatures"].remove("child-voice-or-video-capture")
        self.assertIn(
            "restrictedFeatures must include child-voice-or-video-capture",
            MODULE.validate(self.policy),
        )

    def test_all_workbook_risks_and_controls_are_traceable(self):
        self.policy["controls"].pop()
        self.assertTrue(
            any("each workbook P0 control C01-C26" in error for error in MODULE.validate(self.policy))
        )

    def test_repository_policy_cannot_mark_a_control_approved(self):
        self.policy["controls"][0]["status"] = "Approved"
        self.assertTrue(
            any("cannot be Approved by repository policy alone" in error for error in MODULE.validate(self.policy))
        )

    def test_release_cannot_be_marked_go_by_repository_policy(self):
        self.policy["releasePosture"]["decision"] = "GO"
        self.assertIn(
            "releasePosture.decision must remain NO-GO until release approvals are evidenced",
            MODULE.validate(self.policy),
        )

    def test_risk_development_approval_does_not_approve_release_scope(self):
        self.assertEqual(
            "pending",
            self.policy["proposedScope"]["approvalStatus"],
        )
        self.assertEqual(
            "NO-GO",
            self.policy["releasePosture"]["decision"],
        )


if __name__ == "__main__":
    unittest.main()
