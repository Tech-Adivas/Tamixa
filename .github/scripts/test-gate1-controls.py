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
            "risk G1-01 must include ownerRole",
            MODULE.validate(self.policy),
        )

    def test_child_voice_capture_remains_restricted(self):
        self.policy["restrictedFeatures"].remove("child-voice-or-photo-upload")
        self.assertIn(
            "restrictedFeatures must include child-voice-or-photo-upload",
            MODULE.validate(self.policy),
        )


if __name__ == "__main__":
    unittest.main()
