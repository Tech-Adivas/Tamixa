# Gate 1 Foundation Verification

Run against `feature/tamixa-mvp-foundation` based on source HEAD `a1be054445837f094705c1c7134937d50278e7de` on 2026-11-12.

## Passing checks

- `python3 .github/scripts/test-gate1-controls.py` — 7 tests passed after Charter/Risk Register alignment.
- `python3 .github/scripts/validate-gate1-controls.py` — 18 risks and 26 controls valid with reciprocal mappings.
- Web: `npm run lint`, `npm test` (14 files, 51 tests), and `npm run build` passed.
- Admin: `npm run lint` passed with a pre-existing React hook dependency warning; Jest passed (6 suites, 55 tests) with `--watchman=false --runInBand` because local Watchman could not set permissions under the user state directory; `npm run build` passed with network access for existing Google Font fetches.
- Story pipeline: `npm run typecheck` and `npm run build` passed.
- Android: `bash gradlew :mobile:composeApp:compileDevDebugKotlinAndroid --no-daemon` passed, with existing Kotlin hierarchy, SDK path, and deprecation warnings.
- Backend: `bash gradlew :backend:test -Ptamixa.backendOnly=true --no-daemon -q` passed after fixing stale test fixtures and adding the missing JUnit Platform Suite dependency.

## Security findings and CI follow-up

- Admin package ranges were refreshed within their declared versions and PostCSS was pinned to the patched 8.5.23+ line. Admin audit has no high or critical advisories; 21 moderate and 3 low advisories remain, primarily in Jest tooling. Admin lint reports an existing missing `activeLangTab` dependency warning.
- Web lockfile updates resolve the reported high Vite, undici, and source-map-js advisories. Nine moderate advisories remain, including React Router 6 issues whose available fix requires a breaking major upgrade to v7.
- Story-pipeline Zod was upgraded to v4.6.7; audit now reports zero vulnerabilities, and typecheck/build pass. Current schema code remains type-compatible.
- GitHub Actions run 84 on the prior PR head failed in backend compilation, the obsolete Android SDK `tools` install, and the admin critical audit. Those causes were fixed; run 85 on commit `0510b2d5dc6bcfd36863f8283109ffe88bc21a3a` passed all six jobs, including backend tests, Android compile, and the updated security audits.
- The first sandboxed admin build could not resolve `fonts.googleapis.com`; rerunning with network access passed. This is an existing build-time external font dependency.
- Local project setup warns that `local.properties` points to an Android SDK directory that does not exist on this machine; Gradle used the available SDK environment sufficiently to compile.

## Charter and risk-register alignment

Reviewed the supplied `TAMIXA — MVP Risk Register and Release Gates.xlsx` (prepared 2026-11-11), including MVP Gate, Risk Register, MVP Controls, Evidence Log, Decision Log, Policy & Sources, and Gate 1 Owners. The repository foundation now reflects the proposed 8–12-minute Village → Pottery → Bridge → Riverbank episode for ages 6–8, three integrated activities, fictional/offline development default, three distinct release milestones, and the workbook’s NO-GO/pending-approval status. The JSON policy mirrors source risk IDs R01–R18 and P0 controls C01–C26 and their mappings. CI validation is structural and does not signify owner or specialist approval.

Workbook entries identify 14 release-blocking risks, 26 P0 controls not yet approved, nine decisions awaiting approval, a draft-only Charter, proposed/unassigned owner nominations, and missing actual-device GPU and child-usability evidence. These remain governance/evidence items, not completed controls.

## R01–R05 development increment

The user approved proceeding with R01–R05 development on 2026-11-12. Implemented the first shared mobile domain increment in `com.tamixa.village`: a fixed four-place route, typed authored interaction responses, adjacency-limited travel, activity-introduction checks, resettable in-memory progress, and route/interaction definition validation. It uses no child/profile fields, persistence, networking, or runtime-generated text. Five new common tests cover route connectivity, blocked movement, place-bound interaction, activity gating/reset, and invalid manifests. `:mobile:composeApp:testDevDebugUnitTest` passed 85 tests with zero failures.

The shared domain increment establishes testable route/interaction logic; it does not test continuous spatial movement, collision safety, motion comfort, animation quality, cinematic fidelity, or supported-device performance. R01/R02 art approval, R03 observed navigation evidence, R04 production rig/animation, and R05 the target-device matrix and signed engine ADR remain outstanding.

The next increment adds a Compose graybox screen reachable from Profile only in Android `devDebug`. It provides a draggable route-progress control, accessible step controls, a location-bound interaction placeholder, activity completion state, and session reset. It deliberately shows an art-pending state and a schematic route map, not a fabricated village scene. No production/QA/iOS entry point is enabled. The mobile unit task passed again after this screen was added; no emulator/device visual review was performed.

## Evidence still required

- The workbook's Charter decisions and risk dispositions remain unapproved. MD confirmation, named owners, specialist signoffs, actual device evidence, and later-gate privacy/safeguarding/learning evidence are still required before their respective gates can pass.
- No visual, physical-device interaction, performance, accessibility, parent privacy, or child-user approval is claimed. These require recorded evidence in later gates.
