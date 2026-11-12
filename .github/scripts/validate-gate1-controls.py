#!/usr/bin/env python3
"""Fail CI when the Gate 1 safety defaults or risk traceability are weakened."""

import json
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
POLICY = ROOT / "docs/product/gate1-controls.json"


def validate(policy: dict) -> list[str]:
    errors: list[str] = []
    defaults = policy.get("defaults", {})
    required_defaults = {
        "fictionalContentOnly": True,
        "collectChildPersonalData": False,
        "collectChildVoiceOrPhoto": False,
        "microphoneOrCameraAccess": False,
        "preciseLocation": False,
        "runtimeGeneratedDialogue": False,
        "thirdPartyAnalytics": False,
        "thirdPartyTracking": False,
        "socialSharing": False,
        "purchasesOrAds": False,
        "parentControlledEntryAndExit": True,
        "resettableSessionProgress": True,
    }
    for key, expected in required_defaults.items():
        if defaults.get(key) is not expected:
            errors.append(f"defaults.{key} must be {str(expected).lower()}")

    restricted = set(policy.get("restrictedFeatures", []))
    for feature in (
        "user-generated-content",
        "open-chat",
        "child-voice-or-video-capture",
        "voice-cloning",
        "precise-location",
        "social-sharing",
        "purchases",
        "targeted-advertising",
        "runtime-generated-dialogue",
        "unrestricted-ai-dialogue",
        "stranger-contact",
        "microphone-or-camera-access",
        "third-party-tracking-or-analytics",
    ):
        if feature not in restricted:
            errors.append(f"restrictedFeatures must include {feature}")

    if policy.get("releasePosture", {}).get("decision") != "NO-GO":
        errors.append("releasePosture.decision must remain NO-GO until release approvals are evidenced")
    if set(policy.get("developmentApproval", {}).get("approvedRiskIds", [])) != {
        "R01", "R02", "R03", "R04", "R05"
    }:
        errors.append("developmentApproval must record user authorization for R01-R05")
    if policy.get("proposedScope", {}).get("approvalStatus") != "pending":
        errors.append("proposedScope.approvalStatus must remain pending until Gate 1 product approval")

    risk_prefix = policy.get("sourceRiskIds", [])
    control_prefix = policy.get("sourceControlIds", [])
    expected_risks = {f"R{i:02d}" for i in range(1, 19)}
    expected_controls = {f"C{i:02d}" for i in range(1, 27)}
    if set(risk_prefix) != expected_risks or len(risk_prefix) != len(expected_risks):
        errors.append("sourceRiskIds must contain each workbook risk R01-R18 exactly once")
    if set(control_prefix) != expected_controls or len(control_prefix) != len(expected_controls):
        errors.append("sourceControlIds must contain each workbook P0 control C01-C26 exactly once")

    risks = policy.get("risks", [])
    risk_ids = {risk.get("id") for risk in risks}
    if risk_ids != expected_risks or len(risks) != len(expected_risks):
        errors.append("risks must define each workbook risk R01-R18 exactly once")
    controls = policy.get("controls", [])
    control_ids = {control.get("id") for control in controls}
    if control_ids != expected_controls or len(controls) != len(expected_controls):
        errors.append("controls must define each workbook P0 control C01-C26 exactly once")
    for risk in risks:
        for field in ("risk", "ownerRole", "gate", "controls", "status"):
            if not risk.get(field):
                errors.append(f"risk {risk.get('id', '<missing id>')} must include {field}")
        if risk.get("status") == "Approved":
            errors.append(f"risk {risk.get('id')} cannot be Approved by repository policy alone")
        for control_id in risk.get("controls", []):
            if control_id not in control_ids:
                errors.append(f"risk {risk.get('id')} references unknown control {control_id}")
    for control in controls:
        for field in ("riskIds", "gate", "status"):
            if not control.get(field):
                errors.append(f"control {control.get('id', '<missing id>')} must include {field}")
        if control.get("status") == "Approved":
            errors.append(f"control {control.get('id')} cannot be Approved by repository policy alone")
        for risk_id in control.get("riskIds", []):
            if risk_id not in risk_ids:
                errors.append(f"control {control.get('id')} references unknown risk {risk_id}")
    for risk in risks:
        for control_id in risk.get("controls", []):
            control = next((item for item in controls if item.get("id") == control_id), {})
            if risk.get("id") not in control.get("riskIds", []):
                errors.append(f"mapping {risk.get('id')}->{control_id} is not reciprocal")
    for control in controls:
        for risk_id in control.get("riskIds", []):
            risk = next((item for item in risks if item.get("id") == risk_id), {})
            if control.get("id") not in risk.get("controls", []):
                errors.append(f"mapping {control.get('id')}->{risk_id} is not reciprocal")
    return errors


def main() -> int:
    try:
        policy = json.loads(POLICY.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        print(f"Gate 1 control policy cannot be read: {exc}")
        return 1
    errors = validate(policy)
    if errors:
        print("Gate 1 control policy validation failed:")
        for error in errors:
            print(f"- {error}")
        return 1
    print(f"Gate 1 controls valid ({len(policy['risks'])} risks, {len(policy['controls'])} controls).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
