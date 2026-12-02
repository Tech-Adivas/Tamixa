# Security audit — December 2026

Scope: Phase A–C discovery (2026-12-02); verification and fixes of the three high-priority findings; two
independent `security-reviewer` passes; mutation tests. Local/test environments only; nothing was tested against
production. Secret values are never recorded here. **This report does not establish that the application is free
of vulnerabilities.** Rules: [SECURITY_RULES.md](SECURITY_RULES.md) · procedure: [SECURITY_REVIEW.md](SECURITY_REVIEW.md)

Status legend: **Fixed** = verified and fixed (tests + mutation proof) · **Partial** = partially resolved ·
**Open** = confirmed but unresolved · **FP** = false positive · **Awaiting** = awaiting verification.

## High-priority findings (original)

| ID | Sev | Status | Summary | Control / evidence |
|---|---|---|---|---|
| S-01 | High | **Fixed** | Any signed-in parent could read and change another family's child data (streaks, levels, vocabulary, quiz results/submissions) and teacher/classroom data; nothing checked ownership. | `ChildAccessService` (child→own parent; teacher profile→own parent; classroom→its teacher or a parent with an enrolled child), 404 on denial. `ChildDataOwnershipIntegrationTest` 4/4 alone and in the full suite; owner vs other parent with identical valid requests; DB side-effect checks. Mutation: removing the checks made all 4 fail on their security assertions. |
| S-02 | High | **Partial** (only S-02a/b left, both blocked) | Refresh ignored revocation and suspension; logout never revoked the refresh token; suspension ended no sessions. | Refresh checks token + user-wide revocation, deletion and suspension; suspension revokes all sessions; logout revokes the caller's own refresh token; `jti` per token; same-second gap closed (`<=`); bad tokens → 401. `AuthServiceTest` 18/18 incl. positive control; mutation made the 3 refusal tests fail with "nothing was thrown". Open parts: S-02a–e. |
| S-02a | Med | **Open** | No one-time refresh rotation; a stolen refresh token stays usable up to 7 days (until logout/user revocation). | Needs a single-flight refresh in the web client (teammate) first, then revoke-on-use with a short grace window. |
| S-02b | Low | **Open** | Mobile and web clear tokens locally without calling `/auth/logout` (admin now does). | Mobile change is in shared `commonMain`; web is teammate's. |
| S-02c | Med | **Fixed** | Logout needed a valid access token. | `/auth/logout` permitAll; refresh token alone (signature + type checked) is revoked. `LogoutRevocationIntegrationTest` 2/2 (in-memory revocation); mutation → fail. |
| S-02d | Med | **Fixed** | Suspended user's live access token worked without Redis. | `AccountStatusService` (per-email cache 30 s, exact-email key, fails closed) checked in `JwtAuthenticationFilter`: account must exist, not be suspended, role must match the token. `AccountStatusIntegrationTest` 4/4 with Redis revocation off; mutation → fail. |
| S-02e | Med | **Fixed** | Role/email change and admin delete kept sessions. | `AdminService.endSessions` (revoke + cache evict, again after commit) on suspend, role change, email change, delete; filter role check. Tests + mutation. Tokens are still keyed by email (residual, low). |
| S-02f | — | **FP** | Token type confusion (access as refresh or vice versa). | Rejected by `type` claim checks in `JwtService`. |
| S-02g | — | **FP** | Refresh keeps a stale role. | Refresh reads the role from the database. |
| S-03 | Low | **Fixed** | Admin proxy forwarded encoded traversal (`%2F..`, and `.%09.` found by review) outside `/api/v1/` with the caller's token; 502 leaked internal error text. | Segment allowlist, re-encoded URL, resolved path must stay under `/api/v1/`; detail only in dev. `proxy-path.test.ts` 5/5; mutation → 3 fail; live: traversal → 404, normal calls work. Route handler itself not unit-tested. |

## Other findings

| ID | Sev | Status | Where | Summary / next step |
|---|---|---|---|---|
| S-04 | Low–Med | Awaiting | `StoryLibraryService` update/publish | Admin edits to child-facing scene text publish without moderation; script check reads only the summary. |
| S-05 | Med | **Fixed** | `QuizController.submitQuiz`, `QuizService`, `QuizRepositoryAdapter` | Quiz now loaded by its own id (also fixes the mobile id mismatch), its story must be the caller's, child ownership; 3 attempts per child+quiz per 24 h (429) under a PostgreSQL advisory lock (race fixed). Owner success, cross-family 404, 4th → 429, 8 parallel → exactly 3. Mutation → fail. |
| S-06 | Med | **Partial** | `TeacherService.generateClassroomCode` | Fixed: 10-char SecureRandom codes (31-char alphabet), regenerated on collision, DB UNIQUE. Open: code-lookup rate limit, teacher approval of joins, teacher verification, insert-race retry (negligible odds). |
| S-07 | Low | **Fixed** | `VocabularyController`, `QuizController` | page ≥ 0, size 1–100, limits clamped; paging IT; mutation → 500 without bounds. |
| S-08 | Med | **Fixed** (2026-12-02) | composeApp manifest, `TamixaApplication`, `network/ApiBaseUrlPolicy.kt` | Cleartext only in debug (manifest placeholder; merged manifests checked: devDebug true, prodRelease false). Ktor CIO ignores that flag (review F1), so release builds also refuse a non-https API URL at start-up and ignore the saved API override (`ApiBaseUrlPolicyTest` 4/4; mutation → 2 fail). Token prefs excluded from cloud backup, device transfer and legacy backup. Open follow-ups: S-08b child data (notes, crisis vault, craft photos) still in backups — owner decision; S-08c debug allows http to any host; S-08d no build-time check for future build types; S-08e token store crashes if unreadable (no recovery). Not device-tested (backup/restore). |
| SCAN-02 | Med | **Open** | `scripts/seed-admin.sql` (Semgrep) | Seeds an ADMIN on the real company email with a password stated in the file; anyone who runs it on a shared DB creates a known-password admin. Fix: dev-only header + password supplied at run time; confirm no hosted admin uses it. |
| S-09 | Med | Awaiting | `application.yml` JWT secret | Hardcoded fallback blocked only in prod profile. |
| S-10 | Med | Awaiting | `AccountDeletionService` | Child photos/cartoons, voice answers, rhyme recordings may stay in S3 after deletion. |
| S-11 | Med | **Open** (documented only) | iOS `TokenStorage.ios.kt` (teammate) | Tokens in `NSUserDefaults`; use Keychain (`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`). Not changed without teammate approval. |
| S-12 | Low | Awaiting | `GlobalExceptionHandler` | Catch-all returns `e.message`; LLM errors up to 2000 chars of provider text. |
| S-13 | Med | Awaiting | admin/web token storage | Tokens in `localStorage` + script-readable cookie (XSS exposure); proxy cookie fallback needs CSRF review. |
| S-14 | Low | Awaiting | `StorySafetyMiddleware.isGeneratedContentChildSafe` | Plain substring blocklist, weak for Tamil. |
| S-15 | Low | Awaiting | `DebugController`, dev passwordless check | No `@Profile` on `DebugController` (URL rule only); dev passwordless `check()` is a no-op. |
| S-17 | — | **FP in production** | `AdminService.deleteParent` | FK error seen only in tests: production (Flyway) cascades every child-linked table (verified in the local Flyway DB); tests build the schema with Hibernate `create`, which has no cascades. Logged as test-infrastructure debt. |
| S-18 | Low | **Open** | Email case | `register` stores email as typed, passwordless lowercases; `UNIQUE(email)` is case-sensitive, so case-twins can exist. Needs normalisation + `UNIQUE(lower(email))` migration (human approval). |
| S-16 | Med | Awaiting | Repo hygiene | `local.properties` (root + mobile) tracked; build reads Play signing passwords from it. Migration plan below. |

## Test infrastructure findings
- **Fixed:** `test` profile could not start any integration test (no token-revocation bean with Redis excluded) →
  no-op adapter in `application-test.yml`. CI's backend job has the same profile, so its integration tests were
  likely failing to start too (**Awaiting** confirmation on CI).
- **Fixed:** full suite hit `OutOfMemoryError` at context startup with the 512 MB default test heap → `maxHeapSize = "2g"`.
- **Fixed:** logout/refresh now have HTTP integration tests (in-memory revocation); quiz test seeds a real quiz (owner success).
- **Open:** Redis adapter itself untested; integration tests use a Hibernate-generated schema, not Flyway (constraints differ, see S-17); proxy route handler untested.

## Firebase / `google-services.json`
Tracked file is a placeholder (`tamixa-kids-placeholder`, zeroed ids); only Crashlytics is used; no Firestore /
Storage / Realtime Database rules exist. Firebase Android API keys are client identifiers, not secrets: when a real
config is added, restrict the key in Google Cloud to the package + signing SHA and the APIs used.

## `local.properties` migration plan (not executed)
1. Add `local.properties.example` (root and `mobile/`) with placeholder keys.
2. Tell the teammate first: **copy `local.properties` aside before pulling** — git deletes an untracked-in-commit
   file from other checkouts.
3. One commit: add `local.properties` to `.gitignore`; `git rm --cached local.properties mobile/local.properties`.
4. Teammate restores their copy after pulling (Android Studio also recreates `sdk.dir`). Signing values stay in
   env/CI secrets only.

## Verified controls (updated 2026-12-02, second batch)
Account-status check on every request; refresh-token-only logout; admin changes end sessions; quiz ownership + attempt limit (race-safe); secure classroom codes; paging bounds.
Education-endpoint ownership (S-01); refresh revocation/suspension/deletion checks; suspension revokes sessions;
admin logout revokes server-side; proxy confinement (S-03); Claude secret-file deny rules (`.env*`, keystores,
credential files blocked; `.env.example` readable; shell `cat .env` blocked); fresh Claude sessions load
`CLAUDE.md` → `AGENTS.md` + `SECURITY_RULES.md`. Pre-existing and observed, not re-tested: BCrypt, `@PreAuthorize`
on admin controllers, signed + idempotent payment webhooks, parental consent at registration.

## Unverified / remaining risks
Redis revocation fails open; revocation disabled where `app.jwt.revocation.enabled=false`; no SAST, secret,
dependency, container or IaC scanning in CI (Batch 2, on hold); no mobile security checks or tests in CI; every
**Open** and **Awaiting** item above.
