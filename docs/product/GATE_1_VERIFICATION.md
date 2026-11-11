# Gate 1 Foundation Verification

Run against `feature/tamixa-mvp-foundation` based on source HEAD `a1be054445837f094705c1c7134937d50278e7de` on 2026-11-11.

## Passing checks

- `python3 .github/scripts/test-gate1-controls.py` — 4 tests passed.
- `python3 .github/scripts/validate-gate1-controls.py` — 5 traceable risks valid.
- Web: `npm run lint`, `npm test` (14 files, 51 tests), and `npm run build` passed.
- Admin: `npm run lint` passed with a pre-existing React hook dependency warning; Jest passed (6 suites, 55 tests) with `--watchman=false --runInBand` because local Watchman could not set permissions under the user state directory; `npm run build` passed with network access for existing Google Font fetches.
- Story pipeline: `npm run typecheck` and `npm run build` passed.
- Android: `bash gradlew :mobile:composeApp:compileDevDebugKotlinAndroid --no-daemon` passed, with existing Kotlin hierarchy, SDK path, and deprecation warnings.

## Failures and security findings

- Backend: `bash gradlew :backend:test -Ptamixa.backendOnly=true --no-daemon -q` fails during `compileTestKotlin` on existing source errors, including `AuthServiceTest` constructor arguments, unresolved `measureTimeMillis`/`describedAs`, missing performance-suite dependencies/repository methods, and type mismatches in workflow tests. The Gate 1 change does not touch backend Kotlin sources.
- Admin’s required CI audit (`npm audit --audit-level=critical`) fails: 21 advisories include a critical Next.js finding plus high findings in PostCSS, Sharp, and source-map-js. Other Jest dependency findings also include moderate advisories. The installed package tree is ignored and no lockfile upgrades were made.
- Web audit reports 14 advisories, including high findings in source-map-js, undici, and Vite; remaining findings are moderate. No dependency changes were made.
- Story-pipeline audit reports one high Zod advisory (and one low advisory); npm proposes a breaking Zod major upgrade for the high finding. No dependency changes were made.
- The first sandboxed admin build could not resolve `fonts.googleapis.com`; rerunning with network access passed. This is an existing build-time external font dependency.
- Local project setup warns that `local.properties` points to an Android SDK directory that does not exist on this machine; Gradle used the available SDK environment sufficiently to compile.

## Evidence still required

- The connected Google Drive charter and risk register could not be accessed from this session. Reconcile this repository-derived scope and risk list with those approved documents before calling Gate 1 complete.
- No visual, physical-device interaction, performance, accessibility, parent privacy, or child-user approval is claimed. These require recorded evidence in later gates.
