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
        "preciseLocation": False,
        "runtimeGeneratedDialogue": False,
        "thirdPartyAnalytics": False,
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
        "user-generated-stories",
        "open-chat",
        "child-voice-or-photo-upload",
        "voice-cloning",
        "precise-location",
        "social-sharing",
        "purchases",
        "advertising",
        "runtime-generated-dialogue",
    ):
        if feature not in restricted:
            errors.append(f"restrictedFeatures must include {feature}")

    risks = policy.get("risks", [])
    risk_ids = {risk.get("id") for risk in risks}
    for risk_id in ("G1-01", "G1-02", "G1-03", "G1-04", "G1-05"):
        if risk_id not in risk_ids:
            errors.append(f"risks must include {risk_id}")
    for risk in risks:
        for field in ("risk", "ownerRole", "control", "evidence", "releaseCheck"):
            if not risk.get(field):
                errors.append(f"risk {risk.get('id', '<missing id>')} must include {field}")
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
    print(f"Gate 1 controls valid ({len(policy['risks'])} traceable risks).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
