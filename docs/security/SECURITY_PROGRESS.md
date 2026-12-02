# Security progress

Living status of the security and governance work. Keep it short; update after every completed task.
Details: rules [SECURITY_RULES.md](SECURITY_RULES.md) · review procedure [SECURITY_REVIEW.md](SECURITY_REVIEW.md) ·
findings and statuses [SECURITY_AUDIT_2026-12.md](SECURITY_AUDIT_2026-12.md) · report draft [reports/](reports/).

_Last updated: 2026-12-02. Branch `android/development`, baseline `ce33a78`. Security work committed in `8e803b9` and pushed to `dev` (merge `5a06d81`)._

## 1. Governance — done, verified
`CLAUDE.md` (imports `AGENTS.md` + rules; verified in a fresh session) · `docs/security/SECURITY_RULES.md` ·
`docs/security/SECURITY_REVIEW.md` · `.claude/agents/security-reviewer.md` (6 review passes so far) · `.claude/settings.json`
(secret deny rules, verified) · Cursor/Kiro/Copilot pointer files (links only, not tested in those tools).

## 2. Tools / CI
| Item | State |
|---|---|
| `.github/workflows/security-scan.yml` (new): gitleaks 8.30.1, Semgrep CE 1.187.0, Trivy 0.77.0 (fs + config), mobsfscan 1.2.0, Gradle dependency submission | **Configured, not executed** (runs on GitHub after push). All jobs `continue-on-error` = report-only. Actions pinned to commit SHAs; gitleaks/Trivy downloads SHA-256-verified; Trivy action deliberately not used. YAML parsed OK |
| `.github/dependabot.yml` | Extended 5 → 9 entries: `/mobile` Gradle, `/story-pipeline` npm, `/xtts-service` pip, Dockerfiles |
| Blocking enforcement, local scanner runs | **Awaiting approval** |

## 3. Vulnerabilities (full register in the audit file)
- **Fixed + verified (tests, mutation, review):** S-01, S-03, S-02 core, **S-02c, S-02d, S-02e, S-05, S-07**.
- **Partial:** S-06 (secure codes done; rate limit, join approval, teacher verification open).
- **Open / blocked:** S-02a, S-02b (teammate/approval), S-11 (teammate), S-18 email-case normalisation (needs migration approval).
- **Awaiting verification:** S-04, S-08, S-09, S-10, S-12–S-16.
- **False positive in production:** S-17 (admin delete FK — Flyway schema cascades; only the Hibernate test schema fails).
- Second-batch code: `application/auth/AccountStatusService.kt` (new), `api/config/JwtAuthenticationFilter.kt`,
  `api/config/SecurityConfig.kt`, `api/auth/AuthController.kt`, `application/auth/AuthService.kt`,
  `application/admin/AdminService.kt`, `api/education/QuizController.kt`, `application/service/QuizService.kt`,
  `application/port/QuizRepositoryPort.kt`, `infrastructure/adapter/QuizRepositoryAdapter.kt`,
  `application/service/TeacherService.kt`, `api/education/VocabularyController.kt`, `api/exception/GlobalExceptionHandler.kt`.

## 4. Verified test results (latest code)
| Run | Result |
|---|---|
| Full backend suite | **605 tests, 115 classes: 576 passed, 29 failed, 0 skipped** (8 min 40 s). The 29 failures are the same 9 pre-existing classes as on baseline `ce33a78` |
| Affected security classes | 43/43: ownership IT 6, account status IT 4, logout IT 2, classroom/account-status unit 5, `AuthServiceTest` 18, `SecurityIntegrationTest` 5, `AuthApiIntegrationTest` 3 |
| Mutation (second batch) | 13 controls removed one by one or in groups; every one failed its test on the security assertion (e.g. 401 expected/200, 429/201, 3/8); originals restored, SHA-256 verified |
| Admin jest | 98 tests: 97 passed, 1 pre-existing failure (fix proposed, not applied) |

## 5. Pending governance
Approve and enable blocking (gitleaks first) and run scanners; `local.properties` migration (plan in audit; teammate);
admin test expected-list fix (separate commit); 29 pre-existing backend failures; run integration tests on the Flyway
schema; Redis revocation adapter test; proxy route-handler test.

## 6. Blockers and uncommitted changes
- **Blockers:** teammate (S-02a web mutex, S-02b web, S-11 iOS); approvals (Batch 2 enforcement and scanner downloads,
  mobile logout change in `commonMain`, S-18 migration).
- **Committed and pushed to `dev`:** security `8e803b9`, admin/story tools `4cbe1bd`, mobile `5b2475e`, merge `5a06d81`.
  `local.properties` (root + mobile) left uncommitted on purpose.

## 6b. Local scanner run (2026-12-02, report-only, approved) — IN PROGRESS
| Scanner | Result | Action |
|---|---|---|
| gitleaks 8.30.1 (git history) | 27 hits, all doc placeholders (`YOUR_JWT_TOKEN`, `$TOKEN`) → **false positives**. No real secret in history | — |
| gitleaks (working tree) | **SCAN-01 (High, confirmed):** `RestTemplateConfig` 429 warning logged the full Gemini URL incl. `?key=` (590 times in local `backend/logs`, git-ignored, never committed). Also Spring "generated security password" startup line (low) | **Fixed:** `PiiMask.urlWithoutQuery` used in `RestTemplateConfig` + `FFmpegShareClipRenderAdapter`; unit test added to `PiiMaskTest` (**not yet run**). **Owner action: rotate the Gemini API key** (hosted logs may contain it); delete old local logs |
| Trivy 0.77.0 deps (web, admin, story-pipeline, e2e, xtts-service) | 1 CRITICAL + 6 HIGH, all fixable. Admin: `next` 15.5.26 (RCE in image optimisation + DoS), `postcss` 8.4.31, `sharp`, `source-map-js`. Web: `react-router` 6.30.6 ReDoS (fix only in 7.x) | **Admin fixed:** `next` 15.5.28, `eslint-config-next` 15.5.28, override `next → postcss ^8.5.18`; admin re-scan **0 critical/high**; `next build` OK (30/30 pages); jest 97/98 (pre-existing failure). **Web: teammate** (major upgrade) |
| Trivy config (Dockerfiles, Terraform) | 3 HIGH: S3 not using customer-managed KMS (hardening preference), `web/Dockerfile` and `xtts-service/Dockerfile` run as root | Documented; not changed (teammate / infra) |
| Semgrep CE 1.187.0 (rerun 2026-12-02, after the push) | 2,461 files; **1 finding**: SCAN-02 `scripts/seed-admin.sql` seeds an ADMIN on the real company email with a password written in the file. 6 partial-parse warnings (JSX text, Gradle DSL), not findings | SCAN-02 logged in the audit; owner to confirm no shared/hosted admin uses that password |
| mobsfscan 1.2.0 (2026-12-02) | ERROR: cleartext (11) + backup (11) = **S-08**; `debuggable` (9) only in local `build/` debug manifests → FP; task hijacking (2, minSdk 26 < 29, StrandHogg 2) → Low. WARNING: 6 hardcoded strings in iOS `NsUserDefaultsPreferences.kt` are preference key names → FP. INFO: 28 log calls (check none log PII), no certificate pinning in the shipped app. `mobile/androidApp` is not in `settings.gradle.kts` (dead module); its placeholder pins (`AAAA…`) are inert | S-08 fix awaiting approval; consider removing the dead `androidApp` module |

Changed in this step (committed in `8e803b9`): `backend/.../infrastructure/logging/PiiMask.kt`, `.../config/RestTemplateConfig.kt`,
`.../shareclip/FFmpegShareClipRenderAdapter.kt`, `backend/src/test/.../logging/PiiMaskTest.kt`, `admin/package.json`, `admin/package-lock.json`.

## 6c. Blocking thresholds (2026-12-02, in `security-scan.yml`, not yet pushed)
- **Blocking:** gitleaks (pushes now scan every pushed commit, `before..sha`); Trivy dependencies CRITICAL with a fix.
- **Report-only:** Semgrep, mobsfscan, Trivy HIGH and IaC, Gradle submission.
- Fixed a workflow bug: Trivy takes one target per run; the step now loops over the folders.
- Local check: gitleaks on the 12 pushed commits → no leaks. Trivy not rerun locally (DB download ~1.5 h on today's network); earlier scan had no CRITICAL left after the admin fix. GitHub's first run confirms.
- Branch protection to apply in GitHub: [BRANCH_PROTECTION.md](BRANCH_PROTECTION.md) (owner action).
- **S-08 fixed:** cleartext only in debug; release refuses non-https API URLs and ignores the saved override (Ktor CIO ignores the manifest flag); tokens excluded from backups. `ApiBaseUrlPolicyTest` 4/4, mutation → 2 fail, independent review done (follow-ups S-08b–e in the audit). A `devRelease` built with an http URL now stops at start-up on purpose. Android unit tests need `-Pkotlin.daemon.jvmargs=-Xmx6g` (compiler OOM at 4 GB).

## 7. Next tasks (priority order)
0. **Resume here:** `security-scan` now runs on GitHub: read its first results. Finish Semgrep triage and run mobsfscan; set blocking thresholds in
   `security-scan.yml` from verified results (gitleaks block; Trivy block CRITICAL with fix; Semgrep/mobsfscan/config report-only);
   write the branch-protection settings doc; then S-06 lookup limit, S-18 (migration → ask approval), S-02a, the 29 old failures.
1. Approve Batch 2 enforcement → push branch, read the first `security-scan` results, triage, then make gitleaks blocking.
2. Verify the "awaiting" findings (S-08 Android cleartext/backup and S-10 child-media deletion first).
3. S-06 remainder (rate limit on code lookup, teacher approval) and S-18 (email normalisation migration).
4. Investigate the 29 pre-existing backend failures (premium gating and admin story list first).
5. With the teammate: S-02a (web refresh mutex → refresh rotation), S-02b, S-11.
