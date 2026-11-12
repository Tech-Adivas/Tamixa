# Gate 1 Foundation Verification

Run against `feature/tamixa-mvp-foundation` based on source HEAD `a1be054445837f094705c1c7134937d50278e7de` on 2026-11-12.

## Passing checks

- `python3 .github/scripts/test-gate1-controls.py` — 4 tests passed.
- `python3 .github/scripts/validate-gate1-controls.py` — 5 traceable risks valid.
- Web: `npm run lint`, `npm test` (14 files, 51 tests), and `npm run build` passed.
- Admin: `npm run lint` passed with a pre-existing React hook dependency warning; Jest passed (6 suites, 55 tests) with `--watchman=false --runInBand` because local Watchman could not set permissions under the user state directory; `npm run build` passed with network access for existing Google Font fetches.
- Story pipeline: `npm run typecheck` and `npm run build` passed.
- Android: `bash gradlew :mobile:composeApp:compileDevDebugKotlinAndroid --no-daemon` passed, with existing Kotlin hierarchy, SDK path, and deprecation warnings.
- Backend: `bash gradlew :backend:test -Ptamixa.backendOnly=true --no-daemon -q` passed after fixing stale test fixtures and adding the missing JUnit Platform Suite dependency.

## Security findings and CI follow-up

- Admin package ranges were refreshed within their declared versions and PostCSS was pinned to the patched 8.5.23+ line. Admin audit has no high or critical advisories; 21 moderate and 3 low advisories remain, primarily in Jest tooling. Admin lint reports an existing missing `activeLangTab` dependency warning.
- Web lockfile updates resolve the reported high Vite, undici, and source-map-js advisories. Nine moderate advisories remain, including React Router 6 issues whose available fix requires a breaking major upgrade to v7.
- Story-pipeline Zod was upgraded to v4.6.7; audit now reports zero vulnerabilities, and typecheck/build pass. Current schema code remains type-compatible.
- GitHub Actions run 84 on the prior PR head failed in backend compilation, the obsolete Android SDK `tools` install, and the admin critical audit. Those causes have been fixed locally: backend tests pass, the workflow now uses `android-actions/setup-android@v4`, and admin’s critical audit passes. A new GitHub Actions run is still required to verify the pushed changes.
- The first sandboxed admin build could not resolve `fonts.googleapis.com`; rerunning with network access passed. This is an existing build-time external font dependency.
- Local project setup warns that `local.properties` points to an Android SDK directory that does not exist on this machine; Gradle used the available SDK environment sufficiently to compile.

## Evidence still required

- The connected Google Drive charter and risk register could not be accessed from this session. Reconcile this repository-derived scope and risk list with those approved documents before calling Gate 1 complete.
- No visual, physical-device interaction, performance, accessibility, parent privacy, or child-user approval is claimed. These require recorded evidence in later gates.
