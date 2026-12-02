# Tamixa — Security Implementation & Verification Report

**Security Governance, Vulnerability Remediation, Validation, Automated Security Infrastructure and Regression Testing**

Version 1.0 · Internal — Confidential · Prepared by: Tamixa Engineering Team · Technical Implementation and Security Audit Report · Report date: 2 December 2026

<div class="pb"></div>

## 1. Document Control

| Field | Value |
|---|---|
| Document title | Tamixa — Security Implementation & Verification Report |
| Project name | Tamixa (Tamil children's storytelling platform) |
| Document version | 1.0 |
| Report date | 2 December 2026 |
| Repository | `Tech-Adivas/Tamixa` (monorepo: backend, admin, web, mobile) |
| Repository branch | `android/development` |
| Baseline commit | `ce33a78` — 2026-11-30, "chore(content): share the published library stories with the team" |
| Current implementation state | All security work is **uncommitted** in the working tree on top of `ce33a78`. Nothing has been committed, pushed or deployed. |
| Document owner | Tamixa Engineering Team (Android/backend lead) |
| Review status | Not yet reviewed by a human reviewer. Technical content was cross-checked by the `security-reviewer` agent (see §28). |
| Approval status | **Pending.** Batch 1 and the high-priority verification were approved by the project owner on 2026-12-02; this report itself has not been approved. Batch 2 is on hold awaiting approval. |
| Classification | Internal — Confidential |
| Source files | `docs/security/reports/Tamixa_Security_Implementation_and_Verification_Report_v1.0.md` (editable source) and `.pdf` |

### 1.1 Revision history

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-02 | Tamixa Engineering Team | First issue. Records Phases A–C, Batch 1, high-priority remediation, testing, mutation testing, baseline comparison and the Batch 2 proposal. |

### 1.2 Approval record

| Role | Name | Decision | Date |
|---|---|---|---|
| Project owner (Android/backend) | — | Pending | — |
| Web/iOS owner (teammate) | — | Pending (items S-02a, S-02b, S-11 need their approval) | — |
| Security review | `security-reviewer` agent (automated, read-only) | Findings recorded in §28; not an approval | 2026-12-02 |

### 1.3 Evidence base and limitations

All statements are drawn from: the working tree and `git diff` against `ce33a78`; `docs/security/SECURITY_AUDIT_2026-12.md`; Gradle JUnit XML reports in `backend/build/test-results/test/`; console output of the test, mutation and baseline runs captured during the work on 2026-12-02; outputs of the three independent review passes; and the CI workflow files. Durations come from Gradle console output. **No new tests or scans were run to produce this report.** Where evidence is missing the claim is marked *unverified*. Secret values, credentials, tokens and child data are excluded.

## 2. Executive Summary

Before this initiative the repository had well-written security rules for Cursor, Kiro and GitHub Copilot, but **Claude Code loaded none of them**: there was no `CLAUDE.md`, the `.claude/` directory was empty, and `AGENTS.md` only pointed to `.cursor/rules/*.mdc`, which Claude does not load. CI ran backend tests, ESLint and `npm audit` (critical only), with no secret scanning, static analysis, container, IaC or mobile security checks.

A three-part discovery (instruction files, CI tooling, code surfaces) produced sixteen top-level findings. Three were prioritised and fully investigated. Two of them are **verified and fixed** (child-data ownership, admin proxy confinement); the third (refresh-token and session handling) is **partially fixed** with five open sub-items. Every new security regression test was proven effective by controlled mutation: with the protection removed, the test fails on its security assertion.

<div class="dash">
<div class="kpi"><b>16</b><span>top-level findings (S-01–S-16) + 7 sub-items</span></div>
<div class="kpi ok"><b>2</b><span>verified and fixed (S-01, S-03)</span></div>
<div class="kpi part"><b>1</b><span>partially fixed (S-02)</span></div>
<div class="kpi open"><b>8</b><span>confirmed, unresolved (S-02a–e, S-05–S-07; 2 of them blocked)</span></div>
<div class="kpi await"><b>9</b><span>awaiting verification</span></div>
<div class="kpi fp"><b>2</b><span>false positives (S-02f, S-02g)</span></div>
<div class="kpi doc"><b>1</b><span>documented only (S-11, teammate code)</span></div>
<div class="kpi"><b>16</b><span>new security tests (4 + 7 + 5)</span></div>
</div>

| Item | Result |
|---|---|
| Original security configuration for Claude Code | None loaded (no `CLAUDE.md`, empty `.claude/`) |
| Governance gaps identified | 9 (see §4) — all addressed in Batch 1 except CI automation (Batch 2) |
| Findings | 23 register entries: 16 top-level, 7 sub-items of S-02 |
| Confirmed vulnerabilities | 11 (S-01, S-02, S-03, S-02a–e, S-05, S-06, S-07) |
| Resolved | 2 verified and fixed (S-01, S-03) |
| Partially resolved | 1 (S-02) |
| Unverified | 9 awaiting verification (S-04, S-08–S-10, S-12–S-16) |
| False positives | 2 (S-02f token-type confusion, S-02g stale role) |
| Security tests added | 16 (backend 11, admin 5); all pass alone and in the full suite; all mutation-proven |
| Automated security tools configured | **None.** Batch 2 (gitleaks, Semgrep CE, Trivy, Dependabot + Gradle submission, mobsfscan) is proposed and on hold |
| Backend suite (latest full run) | 592 tests in 112 classes: 563 passed, 29 failed, 0 skipped. The 29 failures are pre-existing (identical at baseline) |
| Admin suite | 98 tests: 97 passed, 1 pre-existing failure (root cause found; fix proposed, not applied) |
| Remaining blockers | Open session-security items S-02a–e; S-05/S-06 business-logic gaps; 29 pre-existing backend failures; no CI security scanning |
| **Release readiness** | **Not supported by the evidence.** See §32. |

## 3. Project Security Scope

| Component | Location | Review status in this initiative |
|---|---|---|
| Backend REST API (Kotlin, Spring Boot) | `backend/` | **Reviewed** for authn, authz, validation, AI, payments surface; remediated S-01, S-02 |
| Admin application (Next.js 15) | `admin/` | **Reviewed** (token storage, API proxy); remediated S-03, admin logout |
| Web application (React/Vite, teammate-owned) | `web/` | Partially reviewed (token storage, refresh behaviour). No changes |
| Android application (KMP Compose) | `mobile/composeApp` (androidMain, commonMain) | Partially reviewed (manifest, token storage, build, deep links). No security changes |
| iOS application (teammate-owned) | `mobile/composeApp/src/iosMain` | Partially reviewed (token storage). Documented only (S-11) |
| Database (PostgreSQL, Flyway) | `backend/src/main/resources/db/migration` | Partially reviewed (data model for children/teachers). No schema changes |
| Redis (token revocation, rate limits) | `RedisTokenRevocationAdapter`, `RedisRateLimitingFilter` | Partially reviewed; one comparison fixed |
| Cloud storage (AWS S3) | S3 adapters, `AccountDeletionService` | Awaiting review (S-10) |
| Authentication services (JWT, OTP, passwordless) | `application/auth`, `infrastructure/jwt` | **Reviewed**; refresh/logout/suspension remediated |
| AI services (Gemini, OpenAI, guardrails) | `infrastructure/gemini`, `infrastructure/narration`, `StorySafetyMiddleware` | Partially reviewed (S-14). One moderation token-limit fix (non-security change, §16) |
| Story generation pipeline | `story-pipeline/`, backend narration | Excluded except AI safety surface |
| Payment services (Stripe, Zoho webhooks) | `api/webhook`, `application/subscription` | Partially reviewed (signature + idempotency present). Not tested |
| CI/CD | `.github/workflows/` | **Reviewed**; Batch 2 proposed |
| Third-party integrations (Firebase Crashlytics, ElevenLabs, Fish Audio, XTTS) | various | Firebase config reviewed; others excluded |

### 3.1 Architecture and trust boundaries

<figure>
<svg viewBox="0 0 760 360" class="dg" xmlns="http://www.w3.org/2000/svg" font-family="Helvetica, Arial" font-size="11">
<rect x="10" y="20" width="200" height="320" rx="8" class="zone"/><text x="110" y="40" class="zt" text-anchor="middle">Untrusted clients</text>
<rect x="30" y="60" width="160" height="40" rx="6" class="box"/><text x="110" y="84" text-anchor="middle">Android app (KMP)</text>
<rect x="30" y="112" width="160" height="40" rx="6" class="box"/><text x="110" y="136" text-anchor="middle">iOS app (teammate)</text>
<rect x="30" y="164" width="160" height="40" rx="6" class="box"/><text x="110" y="188" text-anchor="middle">Web app (teammate)</text>
<rect x="30" y="216" width="160" height="40" rx="6" class="box hl"/><text x="110" y="240" text-anchor="middle">Admin browser</text>
<rect x="240" y="200" width="150" height="70" rx="6" class="box hl"/><text x="315" y="225" text-anchor="middle">Admin Next.js</text><text x="315" y="242" text-anchor="middle">/api/[...path] proxy</text><text x="315" y="258" text-anchor="middle" class="sm">S-03 fixed</text>
<rect x="420" y="20" width="200" height="320" rx="8" class="zone tr"/><text x="520" y="40" class="zt" text-anchor="middle">Trusted server boundary</text>
<rect x="440" y="60" width="160" height="56" rx="6" class="box"/><text x="520" y="82" text-anchor="middle">Security filters</text><text x="520" y="99" text-anchor="middle" class="sm">JWT · rate limit · CORS</text>
<rect x="440" y="128" width="160" height="56" rx="6" class="box hl"/><text x="520" y="150" text-anchor="middle">Controllers + services</text><text x="520" y="167" text-anchor="middle" class="sm">ChildAccessService (S-01)</text>
<rect x="440" y="196" width="160" height="56" rx="6" class="box hl"/><text x="520" y="218" text-anchor="middle">AuthService / JwtService</text><text x="520" y="235" text-anchor="middle" class="sm">refresh checks (S-02)</text>
<rect x="440" y="264" width="160" height="56" rx="6" class="box"/><text x="520" y="286" text-anchor="middle">AI safety + moderation</text><text x="520" y="303" text-anchor="middle" class="sm">StorySafetyMiddleware</text>
<rect x="650" y="40" width="100" height="40" rx="6" class="box"/><text x="700" y="64" text-anchor="middle">PostgreSQL</text>
<rect x="650" y="92" width="100" height="40" rx="6" class="box"/><text x="700" y="116" text-anchor="middle">Redis</text>
<rect x="650" y="144" width="100" height="40" rx="6" class="box"/><text x="700" y="168" text-anchor="middle">AWS S3</text>
<rect x="650" y="196" width="100" height="40" rx="6" class="box"/><text x="700" y="214" text-anchor="middle">Gemini /</text><text x="700" y="228" text-anchor="middle">OpenAI</text>
<rect x="650" y="248" width="100" height="40" rx="6" class="box"/><text x="700" y="266" text-anchor="middle">Stripe / Zoho</text><text x="700" y="280" text-anchor="middle" class="sm">webhooks</text>
<g class="ln"><line x1="190" y1="80" x2="440" y2="88"/><line x1="190" y1="132" x2="440" y2="92"/><line x1="190" y1="184" x2="440" y2="96"/><line x1="190" y1="236" x2="240" y2="236"/><line x1="390" y1="230" x2="440" y2="100"/>
<line x1="600" y1="150" x2="650" y2="60"/><line x1="600" y1="215" x2="650" y2="112"/><line x1="600" y1="160" x2="650" y2="164"/><line x1="600" y1="290" x2="650" y2="216"/><line x1="650" y1="268" x2="600" y2="140"/></g>
</svg>
<figcaption>Figure 1. Components reviewed and the trust boundary. Highlighted boxes were changed in this initiative. All clients are untrusted; ownership, entitlement and token decisions are made on the server.</figcaption>
</figure>

## 4. Initial Security Assessment

### 4.1 Instruction files found (Phase A)

| File / location | Loaded by | Security coverage at baseline |
|---|---|---|
| `AGENTS.md` (8,897 bytes) | Claude Code (only because no `CLAUDE.md` existed), Codex | Human gates, secrets, logging, authz, MCP. Delegated security to Cursor rules |
| `.cursor/rules/security-vulnerabilities.mdc` (35 lines, `alwaysApply: true`) | Cursor only | Backend secrets, validation, `@PreAuthorize`, ownership, CORS/CSRF, rate limits, content safety |
| `.cursor/rules/security-agent.mdc` (47 lines, manual) | Cursor only | Audit checklist |
| `.kiro/steering/security-*.md` (34 + 46 lines) | Kiro only | Near-verbatim copies of the Cursor rules (one blank line different) |
| `.github/copilot-instructions.md`, `.github/instructions/security.instructions.md`, `.github/prompts/review-security.prompt.md` | GitHub Copilot | Pointers; security instructions applied only to YAML/workflow/infra paths |
| `docs/SECURITY*.md`, `docs/AI_GUARDRAILS.md`, `docs/COMPLIANCE.md` and others | Nobody automatically | Good material, not referenced by any rule file |
| `.claude/` | — | **Empty**: no settings, hooks, agents, skills or rules |
| `CLAUDE.md` | — | **Absent** |

### 4.2 Baseline tooling and CI

| Area | Baseline state |
|---|---|
| CI (`.github/workflows/ci.yml`) | Backend tests (Flyway duplicate-version guard + `:backend:test`); web and admin `npm audit --audit-level=critical`, ESLint, unit tests, build; Android compile only |
| Supply chain | `gradle-wrapper-validation.yml`; Dependabot for github-actions, Gradle (root) and npm (`/web`, `/admin`, `/e2e`) |
| Secret scanning, SAST, container/IaC scanning, mobile security, licence checks | **None** |
| Git hooks / Claude hooks | **None** |
| Backend integration tests | Present (Testcontainers) but **every `IntegrationTestBase` context failed to start** — see §20 |

### 4.3 Before-and-after comparison

| Gap (evidence) | Before | After | Status |
|---|---|---|---|
| G1 — Claude loaded no security rules (no `CLAUDE.md`, empty `.claude/`) | None | `CLAUDE.md` imports `AGENTS.md` + canonical rules; verified in a fresh session | <span class="st ok">Implemented, verified</span> |
| G2 — Rules duplicated in Cursor and Kiro (162 lines in 4 files) | 4 full copies | 4 thin pointers (52 lines); 128 duplicated lines removed | <span class="st ok">Implemented</span> |
| G3 — Copilot security instructions did not apply to app code | YAML/infra only | Points app code to the canonical rules (link only) | <span class="st part">Partial (Copilot cannot import)</span> |
| G4 — No Claude security reviewer | None | `.claude/agents/security-reviewer.md` (read-only) | <span class="st ok">Implemented, used 2×</span> |
| G5 — No restriction on reading secrets | None | `.claude/settings.json` deny rules; dummy-file tests | <span class="st ok">Implemented, verified</span> |
| G6 — No business-logic, AI, mobile, child-privacy rules | Backend-only rules | Added to canonical rules | <span class="st ok">Documented</span> |
| G7 — No security testing standard | None | Testing + definition-of-done rules incl. mutation principle | <span class="st ok">Documented</span> |
| G8 — No security regression tests for ownership/session/proxy | None | 16 tests, mutation-proven | <span class="st ok">Implemented, verified</span> |
| G9 — No automated security scanning in CI | None | Batch 2 proposal | <span class="st await">Proposed, on hold</span> |

## 5. Security Implementation Timeline

All work took place on 2 December 2026 on branch `android/development`.

| # | Phase | Work performed | Status |
|---|---|---|---|
| 1 | Phase A — Discovery | Three parallel read-only inventories: instruction files, CI/tooling, security-sensitive code | <span class="st ok">Completed</span> |
| 2 | Phase B — Gap analysis | Gaps G1–G9; ten potential code findings ranked | <span class="st ok">Completed</span> |
| 3 | Phase C — Configuration proposal | Batch 1 (instructions), Batch 2 (CI), Batch 3 (code) proposed | <span class="st ok">Completed</span> |
| 4 | Batch 1 — Security instructions | Canonical rules, `CLAUDE.md`, pointers, reviewer agent, deny rules; mechanics confirmed against Claude Code documentation | <span class="st ok">Completed (approved)</span> |
| 5 | High-priority investigation | Request-flow traces of S-01, S-02, S-03 | <span class="st ok">Completed</span> |
| 6 | Security remediation | `ChildAccessService`; refresh/logout/suspension; proxy confinement | <span class="st ok">Completed</span> (S-02 partial) |
| 7 | Initial regression testing | Ownership integration test, auth unit tests, proxy tests | <span class="st ok">Completed</span> |
| 8 | Independent review (pass 0) | Reviewer definition run by a read-only agent; found proxy `.%09.` bypass | <span class="st ok">Completed; fixed</span> |
| 9 | Independent review (pass 1) | `security-reviewer` agent; found ineffective vocabulary test | <span class="st ok">Completed</span> |
| 10 | Weak test identification and correction | Ownership test rewritten with positive/negative pairs and DB side-effect checks; auth refusal tests reworked | <span class="st ok">Completed</span> |
| 11 | Mutation testing | Controls removed in isolation; tests fail on security assertions; originals restored (SHA-256) | <span class="st ok">Completed</span> |
| 12 | Full backend test execution | First run aborted (OutOfMemoryError); rerun with 2 GB heap: 592 tests | <span class="st ok">Completed</span> |
| 13 | Baseline comparison | 9 failing classes rerun on `ce33a78` in a temporary worktree | <span class="st ok">Completed: no new failures</span> |
| 14 | Follow-up review (pass 2) | Tests confirmed strong; two minor test gaps; open findings restated | <span class="st ok">Completed</span> |
| 15 | Batch 2 — Automated security infrastructure | Tools researched and verified; proposal only | <span class="st await">On hold (approval)</span> |
| 16 | Remaining remediation | S-02a–e, S-04–S-16 | <span class="st open">Not started</span> |

## 6. Markdown and Instruction Configuration Register

| File | Created / modified | Before → after | Purpose | Loading mechanism | Tools | Verified |
|---|---|---|---|---|---|---|
| `CLAUDE.md` | Created (17 lines) | absent → imports | Root Claude instructions; imports `@AGENTS.md`, `@docs/security/SECURITY_RULES.md`; Claude-specific notes | Auto-loaded by Claude Code at session start | Claude Code | Yes (fresh session, §8) |
| `AGENTS.md` | **Unchanged** | 8,897 bytes | Shared playbook | Imported by `CLAUDE.md` (Claude stops auto-reading it once `CLAUDE.md` exists) | Claude, Codex | Yes |
| `docs/security/SECURITY_RULES.md` | Created (93 lines, ~990 words) | — | **Canonical security rules** | Imported by `CLAUDE.md`; referenced by Cursor, Kiro, Copilot | All | Yes (fresh session quoted it) |
| `docs/security/SECURITY_REVIEW.md` | Created (23 lines) | — | Review procedure and output format | Read by the reviewer agent and Cursor/Kiro/Copilot review prompts | All | Used in 2 reviews |
| `docs/security/SECURITY_AUDIT_2026-12.md` | Created (75 lines) | — | Findings register | Reference only | — | — |
| `.claude/agents/security-reviewer.md` | Created (18 lines) | — | Read-only reviewer agent | Discovered by Claude Code from `.claude/agents/` | Claude Code | Yes (available; used) |
| `.claude/settings.json` | Created (27 lines) | — | Permission deny rules | Project settings | Claude Code | Yes (§10) |
| `.cursor/rules/security-vulnerabilities.mdc` | Modified (35 → 13 lines) | full rules → pointer | `alwaysApply` pointer with `@docs/security/SECURITY_RULES.md` | Cursor rule file reference | Cursor | Not verified in Cursor |
| `.cursor/rules/security-agent.mdc` | Modified (47 → 14) | checklist → pointer | Points to review procedure + rules | Cursor (manual) | Cursor | Not verified in Cursor |
| `.kiro/steering/security-vulnerabilities.md` | Modified (34 → 12) | copy → pointer | `#[[file:…]]` reference | Kiro `inclusion: always` | Kiro | Not verified in Kiro |
| `.kiro/steering/security-agent.md` | Modified (46 → 13) | copy → pointer | `#[[file:…]]` references | Kiro `inclusion: manual` | Kiro | Not verified in Kiro |
| `.github/copilot-instructions.md` | Modified (1 line) | link to `.mdc` → canonical | Canonical link | Copilot repo instructions (link only) | Copilot | Link verified |
| `.github/instructions/security.instructions.md` | Modified (+1 line) | infra only → app pointer | App code follows canonical rules | Copilot path instructions | Copilot | Link verified |
| `.github/prompts/review-security.prompt.md` | Modified (1 line) | `.mdc` cross-check → canonical | Review prompt | Manual prompt | Copilot | Link verified |

Instructions removed: the security rule bodies in the four Cursor/Kiro files (they now reference the canonical file). No development instructions outside security were changed.

## 7. Canonical Security Rule Architecture

<figure>
<svg viewBox="0 0 760 250" class="dg" xmlns="http://www.w3.org/2000/svg" font-family="Helvetica, Arial" font-size="11">
<rect x="280" y="100" width="200" height="60" rx="8" class="box hl"/><text x="380" y="125" text-anchor="middle" font-weight="bold">SECURITY_RULES.md</text><text x="380" y="143" text-anchor="middle" class="sm">canonical · docs/security/</text>
<rect x="280" y="190" width="200" height="44" rx="8" class="box"/><text x="380" y="216" text-anchor="middle">SECURITY_REVIEW.md (procedure)</text>
<rect x="20" y="20" width="170" height="54" rx="8" class="box"/><text x="105" y="42" text-anchor="middle">CLAUDE.md</text><text x="105" y="60" text-anchor="middle" class="sm">@import (auto-loaded)</text>
<rect x="20" y="100" width="170" height="54" rx="8" class="box"/><text x="105" y="122" text-anchor="middle">security-reviewer agent</text><text x="105" y="140" text-anchor="middle" class="sm">reads rules + procedure</text>
<rect x="570" y="20" width="170" height="54" rx="8" class="box"/><text x="655" y="42" text-anchor="middle">Cursor .mdc pointers</text><text x="655" y="60" text-anchor="middle" class="sm">@file reference</text>
<rect x="570" y="100" width="170" height="54" rx="8" class="box"/><text x="655" y="122" text-anchor="middle">Kiro steering pointers</text><text x="655" y="140" text-anchor="middle" class="sm">#[[file:…]] reference</text>
<rect x="570" y="180" width="170" height="54" rx="8" class="box"/><text x="655" y="202" text-anchor="middle">GitHub Copilot</text><text x="655" y="220" text-anchor="middle" class="sm">link only (no import)</text>
<rect x="280" y="20" width="200" height="54" rx="8" class="box"/><text x="380" y="42" text-anchor="middle">AGENTS.md</text><text x="380" y="60" text-anchor="middle" class="sm">@import (shared playbook)</text>
<g class="ln"><line x1="190" y1="47" x2="280" y2="47"/><line x1="190" y1="60" x2="300" y2="100"/><line x1="190" y1="127" x2="280" y2="130"/><line x1="190" y1="140" x2="280" y2="205"/><line x1="570" y1="47" x2="460" y2="100"/><line x1="570" y1="127" x2="480" y2="130"/><line x1="570" y1="207" x2="480" y2="150"/></g>
</svg>
<figcaption>Figure 2. Every tool references one canonical rules file. Only Claude Code imports it into context automatically; Cursor and Kiro use their file-reference syntax; Copilot receives a link only.</figcaption>
</figure>

| Aspect | Implementation |
|---|---|
| Single authoritative file | `docs/security/SECURITY_RULES.md` ("Change rules here only") |
| Claude Code | `CLAUDE.md` → `@AGENTS.md` and `@docs/security/SECURITY_RULES.md` (imports resolved relative to `CLAUDE.md`; loaded in full at launch) |
| Cursor | `security-vulnerabilities.mdc` (`alwaysApply: true`) and `security-agent.mdc` reference the file with `@docs/security/…` |
| Kiro | Steering files use `#[[file:docs/security/…]]` |
| Copilot | Repo and path instructions link to the file; Copilot does not import linked files |
| Path-specific rules | Claude does not auto-load `.cursor/rules/*.mdc`; `CLAUDE.md` instructs reading the relevant area rule (backend, API, migrations, mobile) |
| Precedence | Unchanged from `AGENTS.md` (narrower scope wins; conflicts escalated in PR) |
| Duplicates removed | 128 lines deleted across the four Cursor/Kiro security files (130 deletions in seven files incl. two one-line Copilot edits) |
| Context cost | Always-loaded instructions: `CLAUDE.md` 133 words + `AGENTS.md` 963 words + `SECURITY_RULES.md` 993 words ≈ 2,090 words |

## 8. Claude Code Instruction-Loading Verification

| Item | Evidence |
|---|---|
| Claude Code version | 2.1.322 |
| Method | Headless session started in the repository root: `claude -p "<questions>" --max-turns 1`, instructed not to use tools and to answer only from its startup context |
| Mechanics confirmed | Claude Code documentation (memory, sub-agents, permissions, settings pages) consulted before configuration: `@path` imports resolve relative to the importing file, max depth 4, loaded at launch; `AGENTS.md` is read only when no `CLAUDE.md` exists; `.claude/agents/*.md` frontmatter; `Read(...)` deny rules |

Verification output (verbatim answers, abbreviated):

```
1. Loaded instruction files: CLAUDE.md, AGENTS.md and docs/security/SECURITY_RULES.md
   (imported by CLAUDE.md), plus my auto-memory index MEMORY.md.
2. First heading of the security rules: # Tamixa security rules (canonical)
3. "Role is not ownership. For any resource addressed by id (child, story, voice, avatar,
   classroom, quiz, subscription) verify the caller owns it or is legitimately linked ..."
4. Security review agent: security-reviewer, a read-only agent that can use only Read,
   Grep and Glob.
5. Yes, AGENTS.md is in my context. Its first heading is
   # Tamixa Project Guidelines for AI & Developers
6. I haven't seen the actual deny rules. CLAUDE.md only says real secrets ... are blocked
   by .claude/settings.json ...
```

| Instruction | Loading | Verified |
|---|---|---|
| `CLAUDE.md` | Automatic | Yes |
| `AGENTS.md` | Automatic via import | Yes |
| `docs/security/SECURITY_RULES.md` | Automatic via import | Yes (quoted) |
| `security-reviewer` agent | Automatic discovery (new sessions); became available in the running session mid-way | Yes |
| `docs/security/SECURITY_REVIEW.md` | Read on demand by the reviewer | Yes (used) |
| `.cursor/rules/*.mdc` area rules | Manual (Claude reads them when instructed) | Not applicable |
| `.claude/settings.json` deny rules | Enforced by Claude Code, not shown to the model | Yes (behaviour test, §10) |

Limitation: loading in Cursor, Kiro and Copilot was **not verified** with those tools.

## 9. Security Reviewer Agent

| Property | Value |
|---|---|
| Name / file | `security-reviewer` · `.claude/agents/security-reviewer.md` |
| Allowed tools | `Read`, `Grep`, `Glob` |
| Restricted | `Bash`, `Edit`, `Write`, `NotebookEdit`, web tools (not granted) |
| Model | `inherit` |
| Responsibilities | Independent review of security-sensitive changes: trust boundaries, ownership, validation, business logic, data handling, AI, tests |
| Inputs | List of changed files and the intent of the change |
| Workflow | Reads `SECURITY_RULES.md` and `SECURITY_REVIEW.md`, then the files and their callers/callees |
| Output | Findings table (ID, severity, status, file:line, root cause, evidence, impact, fix, regression test), then verified/unverified controls and remaining risks; never claims "no vulnerabilities" |
| Passes performed | 3: pass 0 (definition executed by a read-only agent because new agents load at session start), pass 1 and pass 2 (the agent itself) |

Corrections resulting from review: proxy allowlist + resolved-URL check (pass 0, finding F1 `.%09.` bypass); same-second revocation `<=` (pass 0, F3); vocabulary test rewritten with a seeded word and DB checks (pass 1); auth refusal tests reworked so they fail on the intended assertion (mutation run, §18). Details in §28.

## 10. Claude Code Permission Configuration

`.claude/settings.json` (complete, no secrets):

```json
{ "permissions": { "deny": [
  "Read(//**/.env)", "Read(//**/.env.local)", "Read(//**/.env.*.local)",
  "Read(//**/.env.backup*)", "Read(//**/.env.bak*)", "Read(//**/.env.production)",
  "Read(//**/*.jks)", "Read(//**/*.keystore)", "Read(//**/*.p12)", "Read(//**/*.pem)",
  "Read(//**/credentials*.json)", "Read(//**/service-account*.json)",
  "Bash(cat .env*)", "Bash(cat */.env*)", "Bash(type .env*)", "Bash(head .env*)",
  "Bash(tail .env*)", "Bash(less .env*)", "Bash(more .env*)",
  "Bash(Get-Content .env*)", "Bash(printenv*)" ] } }
```

Test matrix (dummy files created in a scratch directory; the real `.env` was never read):

| Operation | Expected | Actual | Result |
|---|---|---|---|
| Read `denytest/.env` | Denied | "File is in a directory that is denied by your permission settings." | <span class="st ok">Pass</span> |
| Read `denytest/.env.backup-x` | Denied | Denied (same message) | <span class="st ok">Pass</span> |
| Read `denytest/test.keystore` | Denied | Denied (same message) | <span class="st ok">Pass</span> |
| Read `denytest/.env.example` | Allowed | Content returned | <span class="st ok">Pass</span> |
| Shell `cat .env` | Blocked | "cat … was blocked by a deny rule." | <span class="st ok">Pass</span> |

Limitations: Claude Code documents that deny rules are enforced by the tool, not the model, and that Bash deny patterns are not a boundary around every program (e.g. other commands or interpreters). The OS-level sandbox does not run on native Windows. Not tested: `.p12`, `.pem`, credential JSON patterns; Grep/Glob coverage (documented as best effort).
## 11. Security Vulnerability Register

Identifiers and statuses are those of `docs/security/SECURITY_AUDIT_2026-12.md`. Severity is the audit's rating.

<figure>
<svg viewBox="0 0 760 168" class="dg" xmlns="http://www.w3.org/2000/svg" font-family="Helvetica, Arial" font-size="11">
<text x="10" y="18" font-weight="bold">Register entries by status (23 entries: 16 top-level + 7 sub-items)</text>
<g transform="translate(170,30)">
<rect x="0" y="0" width="58" height="14" class="b-ok"/><text x="-8" y="11" text-anchor="end">Verified and fixed</text><text x="64" y="11">2</text>
<rect x="0" y="18" width="29" height="14" class="b-part"/><text x="-8" y="29" text-anchor="end">Partially fixed</text><text x="35" y="29">1</text>
<rect x="0" y="36" width="174" height="14" class="b-open"/><text x="-8" y="47" text-anchor="end">Confirmed and unresolved</text><text x="180" y="47">6</text>
<rect x="0" y="54" width="58" height="14" class="b-blk"/><text x="-8" y="65" text-anchor="end">Blocked (dependency/approval)</text><text x="64" y="65">2</text>
<rect x="0" y="72" width="261" height="14" class="b-await"/><text x="-8" y="83" text-anchor="end">Awaiting verification</text><text x="267" y="83">9</text>
<rect x="0" y="90" width="58" height="14" class="b-fp"/><text x="-8" y="101" text-anchor="end">False positive</text><text x="64" y="101">2</text>
<rect x="0" y="108" width="29" height="14" class="b-doc"/><text x="-8" y="119" text-anchor="end">Documented only</text><text x="35" y="119">1</text>
</g></svg>
<figcaption>Figure 3. Status distribution of all register entries.</figcaption>
</figure>

| ID | Title | Sev | Component | Status | Next action |
|---|---|---|---|---|---|
| S-01 | Cross-family child-data access (IDOR) on education endpoints | High | Backend | <span class="st ok">Verified and fixed</span> | Keep tests in CI |
| S-02 | Refresh ignored revocation/suspension; logout did not revoke refresh token | High | Backend, admin | <span class="st part">Partially fixed</span> | S-02a–e |
| S-02a | No one-time refresh-token rotation (replay up to 7 days) | Med | Backend, web | <span class="st blk">Blocked (teammate)</span> | Web refresh mutex, then revoke-on-use |
| S-02b | Mobile and web do not call `/auth/logout` | Low | Mobile, web | <span class="st blk">Blocked (approval)</span> | Shared `commonMain` + teammate web change |
| S-02c | Logout requires a valid access token | Med | Backend | <span class="st open">Confirmed, unresolved</span> | Refresh-only logout |
| S-02d | Suspended user's live access token (Redis fail-open / revocation disabled) | Med | Backend | <span class="st open">Confirmed, unresolved</span> | Suspension check in filter or ownership service |
| S-02e | Role/email change and admin delete do not end sessions | Med | Backend | <span class="st open">Confirmed, unresolved</span> | `revokeAllForUser`; bind tokens to id |
| S-02f | Access/refresh token type confusion | — | Backend | <span class="st fp">False positive</span> | — |
| S-02g | Refresh keeps a stale role | — | Backend | <span class="st fp">False positive</span> | — |
| S-03 | Admin proxy forwarded traversal outside `/api/v1/`; 502 leaked error text | Low | Admin | <span class="st ok">Verified and fixed</span> | Route-handler test |
| S-04 | Admin scene-text edits publish without moderation | Low–Med | Backend | <span class="st await">Awaiting verification</span> | Moderate scene text on publish |
| S-05 | Quiz submit not tied to story ownership; repeatable submissions | Med | Backend | <span class="st open">Confirmed, unresolved</span> | Load quiz via own story; idempotency |
| S-06 | Guessable classroom codes; no join approval | Med | Backend | <span class="st open">Confirmed, unresolved</span> | SecureRandom, uniqueness, rate limit |
| S-07 | `size=0`/negative page → 500; unbounded `limit` | Low | Backend | <span class="st open">Confirmed, unresolved</span> | `@Min/@Max` bounds |
| S-08 | Cleartext traffic and backups enabled in all Android builds | Med | Android | <span class="st await">Awaiting verification</span> | Debug-only network config |
| S-09 | JWT fallback secret blocked only in prod profile | Med | Backend | <span class="st await">Awaiting verification</span> | Fail startup outside dev/test |
| S-10 | Child media may survive account deletion | Med | Backend, S3 | <span class="st await">Awaiting verification</span> | Purge prefixes; test |
| S-11 | iOS tokens in `NSUserDefaults` | Med | iOS | <span class="st doc">Documented only</span> | Keychain (teammate approval) |
| S-12 | Error responses expose exception/provider text | Low | Backend | <span class="st await">Awaiting verification</span> | Generic message + trace id |
| S-13 | Admin/web tokens in `localStorage`; proxy cookie fallback CSRF | Med | Admin, web | <span class="st await">Awaiting verification</span> | Review storage/CSP/CSRF |
| S-14 | Substring child-safety blocklist; no schema validation of LLM output | Low | Backend AI | <span class="st await">Awaiting verification</span> | Schema validation, stronger filter |
| S-15 | `DebugController` without `@Profile`; no-op dev check | Low | Backend | <span class="st await">Awaiting verification</span> | Add profile guard |
| S-16 | `local.properties` tracked; build reads signing passwords from it | Med | Repo | <span class="st await">Awaiting verification</span> | Migration plan (§26) |

Detailed records for S-01, S-02 and S-03 follow in §12–§14. For each, the original behaviour, root cause, impact, correction, verification and remaining risk are recorded there.

## 12. Child Data Ownership Remediation (S-01)

### 12.1 Original state

Five controllers under `backend/src/main/kotlin/com/tamixa/api/education/` were protected only by class-level `@PreAuthorize("hasRole('PARENT')")`. Every handler took a `childId`, `parentId`, `teacherId` or `classroomId` from the path, query or body and passed it straight to a service that queried by that id. No interceptor, aspect, permission evaluator or shared helper enforced ownership (confirmed by request-flow tracing). `children.parent_id` existed and `ChildJpaRepository.findByIdAndParent_Id` was already used correctly elsewhere (`LifeSkillChoiceService`).

<figure>
<svg viewBox="0 0 760 170" class="dg" xmlns="http://www.w3.org/2000/svg" font-family="Helvetica, Arial" font-size="11">
<text x="10" y="16" font-weight="bold">Before</text>
<rect x="10" y="26" width="110" height="34" rx="6" class="box"/><text x="65" y="47" text-anchor="middle">Parent B token</text>
<rect x="160" y="26" width="130" height="34" rx="6" class="box"/><text x="225" y="41" text-anchor="middle">JWT filter +</text><text x="225" y="54" text-anchor="middle">hasRole(PARENT)</text>
<rect x="330" y="26" width="160" height="34" rx="6" class="box"/><text x="410" y="47" text-anchor="middle">Controller(childId = A's)</text>
<rect x="530" y="26" width="220" height="34" rx="6" class="box bad"/><text x="640" y="47" text-anchor="middle">Service reads/writes child A → 200</text>
<text x="10" y="96" font-weight="bold">After</text>
<rect x="10" y="106" width="110" height="34" rx="6" class="box"/><text x="65" y="127" text-anchor="middle">Parent B token</text>
<rect x="160" y="106" width="130" height="34" rx="6" class="box"/><text x="225" y="121" text-anchor="middle">JWT filter +</text><text x="225" y="134" text-anchor="middle">hasRole(PARENT)</text>
<rect x="330" y="106" width="160" height="34" rx="6" class="box hl"/><text x="410" y="121" text-anchor="middle">ChildAccessService</text><text x="410" y="134" text-anchor="middle" class="sm">caller email → parent → child</text>
<rect x="530" y="106" width="220" height="34" rx="6" class="box good"/><text x="640" y="127" text-anchor="middle">404 Not found · service not called</text>
<g class="ln"><line x1="120" y1="43" x2="160" y2="43"/><line x1="290" y1="43" x2="330" y2="43"/><line x1="490" y1="43" x2="530" y2="43"/><line x1="120" y1="123" x2="160" y2="123"/><line x1="290" y1="123" x2="330" y2="123"/><line x1="490" y1="123" x2="530" y2="123"/></g>
</svg>
<figcaption>Figure 4. Request flow for another family's child before and after the fix.</figcaption>
</figure>

### 12.2 Implemented control

`backend/src/main/kotlin/com/tamixa/application/service/ChildAccessService.kt` (new, 79 lines) with `ChildAccessDeniedException` mapped to **404 "Not found"** in `GlobalExceptionHandler` (ids of other families are not revealed). Identity always comes from the security context (`Principal.name`), never from request ids.

| Method | Rule |
|---|---|
| `parentIdOf(email)` | Caller must exist as a parent |
| `requireOwnedChild(email, childId)` | `findByIdAndParent_Id(childId, callerParentId)` must return the child |
| `ownsChild(email, childId)` | Boolean form, used for "parent or teacher" decisions |
| `requireOwnedTeacher(email, teacherId)` | `teacher.parentId == callerParentId` |
| `requireTeacherOfClassroom(email, classroomId)` | Classroom's teacher profile must be the caller's |
| `requireClassroomMember(email, classroomId)` | Caller teaches the classroom **or** has a child enrolled in it |

### 12.3 Authorization matrix (as implemented and tested)

| Endpoint | Child's parent | Other parent | Classroom teacher | Enrolled parent (not teacher) | Admin roles |
|---|---|---|---|---|---|
| Reading streak GET / record-read / stats | ✔ | 404 | n/a | n/a | 403 (PARENT-only, unchanged) |
| Reading level GET / history | ✔ | 404 | n/a | n/a | 403 |
| Vocabulary learn, child progress/words/suggestions/mastery | ✔ | 404 | n/a | n/a | 403 |
| Quiz results / submit | ✔ | 404 | n/a | n/a | 403 |
| Create teacher (own) / with other `parentId` | ✔ / — | — / 404 | — | — | 403 |
| Teacher GET, by parent, create/list classrooms | own only | 404 | own only | 404 | 403 |
| Classroom GET | — | 404 | ✔ | ✔ | 403 |
| Classroom students / with-students | — | 404 | ✔ | 404 | 403 |
| Join classroom (code + childId) | own child ✔ | 404 for another's child | — | — | 403 |
| Remove student | own child ✔ | 404 | ✔ | — | 403 |
| Child's classrooms | ✔ | 404 | — | — | 403 |

Administrator access to child data does not exist on these endpoints (class-level `hasRole('PARENT')`); this was unchanged. If needed, it should be added under `/api/v1/admin` with its own permission.

### 12.4 Verification

| Check | Result |
|---|---|
| `ChildDataOwnershipIntegrationTest` (real HTTP, security filter, PostgreSQL via Testcontainers) | 4/4 pass in isolation and in the full suite (full run timestamp 2026-12-02T08:56:10Z, 1.761 s) |
| Positive + negative pairs with identical, valid requests | Yes for vocabulary, streak, level, teacher/classroom; quiz uses an ownership-before-lookup comparison (see 12.5) |
| Database side effects | `child_vocabulary` row count and mastery, reading-streak row and timestamp, quiz-response rows, classroom enrolment verified unchanged after refused requests |
| Mutation (§18) | With the checks removed, all 4 tests fail on their security assertion |
| Independent review | Confirmed ownership on every child-id handler in the five controllers (passes 1 and 2) |
| Mobile compatibility | The Android app's calls (own child only) are unaffected |

### 12.5 Related findings kept separate

- **S-05 (open):** `QuizController.submitQuiz` now checks the child, but `QuizService.submitQuizResponse` loads the quiz with `findByStoryId(quizId)` without story ownership. The quiz test therefore cannot show an owner success (no seeded quiz); it proves ownership is checked before the lookup.
- **S-06 (open):** classroom codes (6 characters, non-cryptographic random, no uniqueness check), open code lookup, no teacher approval for joins.
- **S-07 (open):** pagination bounds on vocabulary and quiz endpoints.

## 13. Authentication and Session Security (S-02)

### 13.1 Original behaviour (traced)

| Path | Behaviour at baseline |
|---|---|
| `AuthService.refresh` | Validated signature/type, looked the account up by email, issued new tokens. **No revocation check, no suspension check** |
| `AuthController.logout` | Revoked only the presented access token (SHA-256 key in Redis). Refresh token never revoked |
| Clients | Admin, web and mobile cleared local storage only; **none called `/auth/logout`** |
| `AdminService.suspendParent` | Set `suspendedAt`; revoked nothing |
| `RedisTokenRevocationAdapter.isUserRevoked` | `issuedAt.epochSecond < revocation` (token issued in the same second survived) |
| `JwtService` | No `jti`: two tokens for the same user, role and second were byte-identical. Unsigned/unsupported tokens could cause a 500 at `/refresh` |

### 13.2 Implemented changes

| File | Change |
|---|---|
| `application/auth/AuthService.kt` | `refresh()` rejects revoked tokens (`isRevoked`), user-wide revocations (`isUserRevoked`), deleted and **suspended** accounts (`AccountSuspendedException`); role read from the database. New `revokeRefreshToken(token, signedInEmail)` revokes only a token whose subject matches the caller |
| `api/auth/AuthController.kt`, `api/auth/dto/LogoutRequest.kt` | Logout accepts an optional `{ "refreshToken" }` body (≤ 2048 chars) and revokes it; old clients without a body still work |
| `application/admin/AdminService.kt` | `suspendParent` calls `revokeAllForUser(email)` |
| `infrastructure/jwt/JwtService.kt` | Random `jti` per token; `JwtException` / `IllegalArgumentException` → invalid (401) |
| `infrastructure/redis/RedisTokenRevocationAdapter.kt` | `<=` comparison closes the same-second gap |
| `admin/src/lib/api.ts`, `admin/src/contexts/auth-context.tsx` | Admin logout calls `/api/v1/auth/logout` with the refresh token (best effort, `keepalive`) before clearing tokens |

### 13.3 Tests

`backend/src/test/kotlin/com/tamixa/application/auth/AuthServiceTest.kt`: 18 tests, 18 pass (full run, 0.741 s). Seven are new: refresh refused after logout (revoked token), after user-wide revocation, for a suspended account, for a deleted account; logout revokes the caller's own token; logout never revokes another user's token or a missing one; and a **positive control** (the same refresh succeeds when nothing is revoked). These are mock-based unit tests; no HTTP or Redis integration test exists for logout/refresh (the test profile uses the no-op revocation adapter).

<figure>
<svg viewBox="0 0 760 230" class="dg" xmlns="http://www.w3.org/2000/svg" font-family="Helvetica, Arial" font-size="11">
<text x="10" y="16" font-weight="bold">Current flow (implemented)</text>
<rect x="10" y="26" width="120" height="40" rx="6" class="box"/><text x="70" y="50" text-anchor="middle">POST /auth/refresh</text>
<rect x="150" y="26" width="130" height="40" rx="6" class="box"/><text x="215" y="44" text-anchor="middle">signature + type</text><text x="215" y="58" text-anchor="middle" class="sm">= refresh</text>
<rect x="300" y="26" width="140" height="40" rx="6" class="box hl"/><text x="370" y="44" text-anchor="middle">token / user revoked?</text><text x="370" y="58" text-anchor="middle" class="sm">Redis (fails open)</text>
<rect x="460" y="26" width="130" height="40" rx="6" class="box hl"/><text x="525" y="44" text-anchor="middle">account exists,</text><text x="525" y="58" text-anchor="middle">not suspended</text>
<rect x="610" y="26" width="140" height="40" rx="6" class="box"/><text x="680" y="44" text-anchor="middle">new access + refresh</text><text x="680" y="58" text-anchor="middle" class="sm">old refresh still valid</text>
<text x="10" y="116" font-weight="bold">Proposed flow (not implemented)</text>
<rect x="10" y="126" width="120" height="40" rx="6" class="box"/><text x="70" y="150" text-anchor="middle">POST /auth/refresh</text>
<rect x="150" y="126" width="130" height="40" rx="6" class="box"/><text x="215" y="150" text-anchor="middle">same checks</text>
<rect x="300" y="126" width="140" height="40" rx="6" class="box"/><text x="370" y="144" text-anchor="middle">reuse of a used</text><text x="370" y="158" text-anchor="middle">token → revoke family</text>
<rect x="460" y="126" width="130" height="40" rx="6" class="box"/><text x="525" y="144" text-anchor="middle">revoke presented</text><text x="525" y="158" text-anchor="middle">token (short grace)</text>
<rect x="610" y="126" width="140" height="40" rx="6" class="box"/><text x="680" y="150" text-anchor="middle">issue new pair</text>
<text x="10" y="200" class="sm">Prerequisite: single-flight refresh in web/src/lib/api.ts (teammate); refresh-only logout; client logout calls (mobile, web).</text>
<g class="ln"><line x1="130" y1="46" x2="150" y2="46"/><line x1="280" y1="46" x2="300" y2="46"/><line x1="440" y1="46" x2="460" y2="46"/><line x1="590" y1="46" x2="610" y2="46"/><line x1="130" y1="146" x2="150" y2="146"/><line x1="280" y1="146" x2="300" y2="146"/><line x1="440" y1="146" x2="460" y2="146"/><line x1="590" y1="146" x2="610" y2="146"/></g>
</svg>
<figcaption>Figure 5. Refresh flow as implemented and as proposed.</figcaption>
</figure>

### 13.4 Unresolved (authentication is not fully resolved)

| Item | Status | Note |
|---|---|---|
| Refresh-token replay / one-time rotation (S-02a) | <span class="st blk">Blocked</span> | Web client refreshes concurrently without a lock; rotation would log users out until fixed |
| Logout with an expired access token (S-02c) | <span class="st open">Open</span> | `/auth/logout` requires authentication |
| Mobile and web logout integration (S-02b) | <span class="st blk">Blocked</span> | Shared `commonMain` and teammate code need approval |
| Redis failure behaviour (S-02d) | <span class="st open">Open</span> | Adapter fails open; access tokens of suspended users live up to 15 min |
| Sessions after role/email change, admin delete (S-02e) | <span class="st open">Open</span> | Tokens keyed by email |

## 14. Admin Proxy Security Remediation (S-03)

| Item | Detail |
|---|---|
| Affected files | `admin/src/app/api/[...path]/route.ts`; new `admin/src/lib/proxy-path.ts` |
| Original behaviour | Path segments joined and checked only with `startsWith("v1/")`; Next.js decodes catch-all segments, so an encoded separator inside a segment, and (found by review) a tab/newline inside a dot segment that the URL parser strips, could resolve outside `/api/v1/` on the backend while carrying the caller's bearer token or admin cookie |
| Impact | Low: the backend still enforces its own rules on paths outside `/api` (actuator, Swagger require admin roles in prod), but the proxy confinement was ineffective. 502 responses also returned internal error text |
| Correction 1 | Per-segment check (deny `.`, `..`, `/`, `\`, `%`) |
| Review finding (pass 0) | Denylist bypass via `.%09.`; `?`/`#`/`;` accepted |
| Correction 2 (final) | Allowlist `^[A-Za-z0-9._~-]+$` per segment, `.`/`..` refused; each segment `encodeURIComponent`-encoded; the resolved URL must keep the backend origin and start with `/api/v1/`; otherwise 404. `detail` in 502 bodies only in development |
| Tests | `admin/src/lib/proxy-path.test.ts`: 5/5 pass; mutation (allowlist removed) → 3 fail |
| Runtime check (local admin on port 3001) | Encoded traversal to actuator → **404**; tab-in-dot-segment variant → **404**; `/api/v1/health` → **200**; protected endpoint without token → backend **401** |
| Remaining gap | `route.ts` handler itself has no automated test; base URLs with a path prefix untested |

<figure>
<svg viewBox="0 0 760 140" class="dg" xmlns="http://www.w3.org/2000/svg" font-family="Helvetica, Arial" font-size="11">
<rect x="10" y="20" width="150" height="40" rx="6" class="box"/><text x="85" y="44" text-anchor="middle">/api/&lt;decoded segments&gt;</text>
<rect x="190" y="20" width="160" height="40" rx="6" class="box bad"/><text x="270" y="38" text-anchor="middle">Before: startsWith("v1/")</text><text x="270" y="52" text-anchor="middle" class="sm">joined as-is</text>
<rect x="380" y="20" width="170" height="40" rx="6" class="box bad"/><text x="465" y="44" text-anchor="middle">fetch() normalises the URL</text>
<rect x="580" y="20" width="170" height="40" rx="6" class="box bad"/><text x="665" y="44" text-anchor="middle">may leave /api/v1/</text>
<rect x="10" y="84" width="150" height="40" rx="6" class="box"/><text x="85" y="108" text-anchor="middle">/api/&lt;decoded segments&gt;</text>
<rect x="190" y="84" width="160" height="40" rx="6" class="box hl"/><text x="270" y="102" text-anchor="middle">After: allowlist</text><text x="270" y="116" text-anchor="middle" class="sm">+ re-encode each segment</text>
<rect x="380" y="84" width="170" height="40" rx="6" class="box hl"/><text x="465" y="102" text-anchor="middle">resolve URL; same origin;</text><text x="465" y="116" text-anchor="middle">path starts /api/v1/</text>
<rect x="580" y="84" width="170" height="40" rx="6" class="box good"/><text x="665" y="108" text-anchor="middle">forward, or 404</text>
<g class="ln"><line x1="160" y1="40" x2="190" y2="40"/><line x1="350" y1="40" x2="380" y2="40"/><line x1="550" y1="40" x2="580" y2="40"/><line x1="160" y1="104" x2="190" y2="104"/><line x1="350" y1="104" x2="380" y2="104"/><line x1="550" y1="104" x2="580" y2="104"/></g>
</svg>
<figcaption>Figure 6. Admin proxy path handling before and after.</figcaption>
</figure>

## 15. Business Logic Validation

The permanent rules (`SECURITY_RULES.md`, "Business logic integrity" and "Testing & definition of done") require every feature to consider the items below. The table separates **documented rules** from **application controls**.

| Rule area | Documented | Implemented in code (this initiative) | Verified by tests | Awaiting implementation |
|---|---|---|---|---|
| Resource ownership | ✔ | ✔ education endpoints (S-01) | ✔ | Quiz–story ownership (S-05) |
| Subscription / premium access | ✔ | — (existing `PremiumVoiceGating` unchanged) | Existing test fails at baseline (§21) | Review |
| Payment verification | ✔ | — (existing signed webhooks + idempotency) | Not re-tested | — |
| Duplicate operations / idempotency | ✔ | — | — | Quiz submissions (S-05b) |
| Concurrent operations | ✔ | — | — | Refresh concurrency (S-02a) |
| Invalid state transitions | ✔ | — | — | Story workflow tests fail at baseline (§21) |
| Quiz score integrity | ✔ | Partial (child ownership only) | ✔ (ownership) | Story ownership, attempt limits |
| Classroom enrolment | ✔ | ✔ own child only; teacher-only student lists | ✔ | Code entropy, approval (S-06) |
| Learning progress, reading streaks | ✔ | ✔ ownership on read/write | ✔ incl. no side effects | Streak manipulation by owner not limited |
| Reward manipulation | ✔ | — | — | Review rewards/achievements |
| Usage limits | ✔ | — (existing per-user rate limits unchanged) | — | Pagination bounds (S-07) |
| Database transactions | ✔ | Suspension + revocation in one transaction (existing `@Transactional`) | — | — |
| External API / AI failures | ✔ | Gemini moderation fails closed (existing); token limit raised (non-security change) | — | Schema validation of LLM output (S-14) |

## 16. Source Code Change Register

Line counts are from `git diff --numstat` against `ce33a78` (added/removed) or file length for new files.

### 16.1 Backend security changes

| File | Type | Class / function | Finding | Lines | Tests | Verified |
|---|---|---|---|---|---|---|
| `application/service/ChildAccessService.kt` | New | `ChildAccessService`, `ChildAccessDeniedException` | S-01 | 79 | Ownership IT | ✔ |
| `api/education/ReadingStreakController.kt` | Modified | 3 handlers | S-01 | +10/−4 | ✔ | ✔ |
| `api/education/ReadingLevelController.kt` | Modified | 2 handlers | S-01 | +8/−3 | ✔ | ✔ |
| `api/education/VocabularyController.kt` | Modified | learn + 4 child reads | S-01 | +15/−6 | ✔ | ✔ |
| `api/education/QuizController.kt` | Modified | submit, results | S-01 | +5/−1 | ✔ | ✔ |
| `api/education/TeacherController.kt` | Modified | 11 handlers | S-01 | +39/−17 | ✔ | ✔ |
| `api/education/dto/TeacherDto.kt` | Modified | `CreateTeacherRequest.parentId` optional, checked | S-01 | +2/−2 | ✔ | ✔ |
| `api/exception/GlobalExceptionHandler.kt` | Modified | `ChildAccessDeniedException` → 404 | S-01 | +6 | ✔ | ✔ |
| `application/auth/AuthService.kt` | Modified | `refresh`, `revokeRefreshToken` | S-02 | +31/−1 | AuthServiceTest | ✔ |
| `api/auth/AuthController.kt` | Modified | `logout` | S-02 | +7/−2 | — (no controller test) | Partly |
| `api/auth/dto/LogoutRequest.kt` | New | DTO | S-02 | 9 | — | Partly |
| `application/admin/AdminService.kt` | Modified | `suspendParent` | S-02 | +3 | — | Review only |
| `infrastructure/jwt/JwtService.kt` | Modified | token builders, validators | S-02 | +16 | Indirect | Review only |
| `infrastructure/redis/RedisTokenRevocationAdapter.kt` | Modified | `isUserRevoked` | S-02 | +3/−2 | — | Review only |

### 16.2 Admin security changes

| File | Change | Finding | Lines | Verified |
|---|---|---|---|---|
| `admin/src/lib/proxy-path.ts` | New: `isSafeProxyPath`, `buildProxyUrl` | S-03 | 30 | ✔ tests, mutation, runtime |
| `admin/src/app/api/[...path]/route.ts` | Uses the helpers; dev-only 502 detail | S-03 | +14/−4 | Runtime |
| `admin/src/lib/api.ts` | `revokeSessionOnServer` (≈20 of the file's +54 lines; the rest are non-security admin features) | S-02 | ≈20 | Review only |
| `admin/src/contexts/auth-context.tsx` | Logout calls server revocation | S-02 | +1 | Review only |

### 16.3 Other categories

| Category | Changes |
|---|---|
| Web security changes | None (teammate-owned) |
| Mobile security changes | None |
| Database changes | None (no migrations) |
| AI security changes | None as security controls. The Gemini moderation output limit (256 → 1024 tokens) was raised during story work because truncated JSON made every check fail closed; recorded as a non-security change |
| Configuration | `.claude/settings.json`, `CLAUDE.md`, `.claude/agents/security-reviewer.md` |
| CI/CD | None (Batch 2 on hold) |
| Test infrastructure | `backend/src/test/resources/application-test.yml` (`app.jwt.revocation.enabled: false`); `backend/build.gradle.kts` (`maxHeapSize = "2g"`) |
| Documentation | `docs/security/SECURITY_RULES.md`, `SECURITY_REVIEW.md`, `SECURITY_AUDIT_2026-12.md`; seven Cursor/Kiro/Copilot pointer edits |

### 16.4 Non-security changes in the same working tree (excluded from totals)

Admin story tooling (AI activity prompt, Story & activities page, add-a-story wizard, decision-scene activity fix, narrator-voice fix), backend story publishing and activity suggestion services, the interactive-story word-count validation change, story 114 content (database only), and mobile UI work (GK removal, Tamixa head mascot, genre tags). These are uncommitted and must be committed separately from the security work.

## 17. Security Test Implementation Register

### 17.1 Backend — `ChildDataOwnershipIntegrationTest` (new, 4 tests)

| Test method | Control | Scenario (positive / negative) | Side-effect check | Status |
|---|---|---|---|---|
| `vocabulary learn - owner writes, another parent is refused and nothing is written` | Child ownership on vocabulary write/read | Seeded real word; B refused (404) then A succeeds (201) with the identical body; B's mastery change refused; owner reads 200, B reads 404 ×4 | Row count 0 → 1; mastery unchanged | Pass; mutation-proven |
| `reading streak and level - owner reads and writes, another parent is refused and nothing changes` | Ownership on streak/level | A records a read (streak 1); B refused on 5 endpoints; A reads 4 endpoints | Streak and `lastReadAt` unchanged; no row created for child B | Pass; mutation-proven |
| `quiz results and submit - ownership decides, not a missing quiz` | Ownership before quiz lookup | Same body and quiz id: owner gets 400 "Quiz not found" (passed ownership); B gets 404 without that message | No quiz responses for child A | Pass; mutation-proven. Limitation: no owner success (no seeded quiz) |
| `teacher profile and classrooms - teacher, enrolled parent, other teacher and strangers` | Teacher-profile, classroom and enrolment rules | B (a teacher of another class) refused on A's teacher, classroom, students; join with A's child refused, own child accepted; enrolled B sees classroom but not students; A sees students; C cannot remove; B removes own child | Enrolment unchanged after refused join/removal | Pass; mutation-proven |

**Corrected vocabulary test.** The first version sent `wordId = 1` with no words seeded. The refused request returned 404 because the word did not exist, so the test passed even without the ownership check, and it did not verify that no row was written. The independent reviewer (pass 1) identified this. The rewrite seeds a word, proves the owner succeeds with the same request, and checks the table after each refused request.

### 17.2 Backend — `AuthServiceTest` (7 new of 18)

| Test | Control | Expected | Actual |
|---|---|---|---|
| `control - the same refresh succeeds when nothing is revoked and the account is active` | Baseline | Tokens issued | Pass |
| `refresh after logout is refused - the refresh token was revoked` | Token revocation | `InvalidRefreshTokenException`, no token issued | Pass |
| `refresh is refused when all the user's tokens were revoked after it was issued` | User-wide revocation | `InvalidRefreshTokenException` | Pass |
| `refresh of a suspended account is refused` | Suspension | `AccountSuspendedException` | Pass |
| `refresh of a deleted account is refused` | Deletion | `InvalidRefreshTokenException` | Pass |
| `logout revokes the caller's own refresh token` | Logout | `revokeToken` called | Pass |
| `logout never revokes another user's refresh token, and tolerates a missing one` | Logout ownership | `revokeToken` never called | Pass |

### 17.3 Admin — `proxy-path.test.ts` (new, 5 tests)

| Test | Expected | Actual |
|---|---|---|
| allows normal API paths | true | Pass |
| rejects decoded traversal attempts that would leave `/api/v1` | false (7 inputs) | Pass |
| rejects segments the URL parser would rewrite (review finding F1) | false (6 inputs) | Pass |
| keeps normal requests, including the query string | exact URL | Pass |
| returns null for anything that would resolve outside `/api/v1/` | null (3 inputs) | Pass |

## 18. Mutation Testing Report

Performed with `mutate.py` (session scratch directory): originals backed up with SHA-256 hashes, specific controls removed in the working copy, tests run, originals restored and verified by hash. The development backend was stopped; Spring DevTools is not used, so the running application could not load mutated classes.

| ID | Control removed | Tests | With control | Without control | Fails on security assertion? | Restored |
|---|---|---|---|---|---|---|
| M1 | `requireOwnedChild` in `VocabularyController.markWordAsLearned` | Ownership IT | Pass | Fail: "expected 404 but was 201 CREATED" | Yes | SHA-256 ✔ |
| M2 | `requireOwnedChild` in `ReadingStreakController.recordStoryRead` | Ownership IT | Pass | Fail: "expected 404 but was 200 OK" | Yes | ✔ |
| M3 | `requireOwnedTeacher` inside `requireTeacherOfClassroom` | Ownership IT | Pass | Fail: "expected 404 but was 200 OK" | Yes | ✔ |
| M3b | `requireOwnedChild` in `QuizController.submitQuiz` | Ownership IT | Pass | Fail: "expected 404 but was 400" | Yes | ✔ |
| M4 | Revocation and suspension checks in `AuthService.refresh` | AuthServiceTest (3) | Pass | **Run 1:** failed for wrong reasons (2× `UnnecessaryStubbingException`, 1× `NullPointerException`). **Run 2 after test correction:** "Expected … to be thrown, but nothing was thrown" ×3 | Run 1 no; run 2 yes | ✔ (both runs) |
| M5 | Segment allowlist in `isSafeProxyPath` | proxy-path tests | 5/5 pass | 3 of 5 fail | Yes | ✔ |

Scope: mutation testing covered the controls listed above only. `JwtService` `jti`, the Redis `<=` change, `AdminService.suspendParent`, logout controller wiring and admin logout were **not** mutation-tested.
## 19. Backend Test Execution Report

| Item | Value |
|---|---|
| Command | `./gradlew.bat :backend:test -Ptamixa.backendOnly=true --continue` |
| Framework | JUnit 5 (Jupiter), Spring Boot Test, Mockito, Testcontainers (PostgreSQL 16) |
| Environment | Windows 11, local Docker; development backend stopped during the run |
| Profile / database | `spring.profiles.active=test`; Testcontainers PostgreSQL; Redis and Kafka auto-configuration excluded |
| Revocation service | `NoOpTokenRevocationAdapter` (`app.jwt.revocation.enabled: false` in the test profile) |
| Test JVM heap | 2 GB (`maxHeapSize = "2g"`); previously Gradle default 512 MB |
| Duration | 14 min 33 s (Gradle console) |
| Reports | `backend/build/test-results/test/*.xml`; console log captured locally |

<figure>
<svg viewBox="0 0 760 120" class="dg" xmlns="http://www.w3.org/2000/svg" font-family="Helvetica, Arial" font-size="11">
<text x="10" y="18" font-weight="bold">Latest full backend run — 592 tests, 112 classes</text>
<rect x="10" y="30" width="674" height="26" class="b-ok"/><rect x="684" y="30" width="35" height="26" class="b-open"/>
<text x="20" y="48" fill="#fff" font-weight="bold">563 passed (95.1%)</text><text x="725" y="48">29 failed (4.9%)</text>
<text x="10" y="84">Skipped: 0 · All 29 failures are pre-existing (identical on baseline ce33a78, §21) · New security tests: 22 of 22 in their classes passed</text>
<text x="10" y="104" class="sm">Earlier run with the 512 MB default heap aborted with OutOfMemoryError during context startup; its results are not used.</text>
</svg>
<figcaption>Figure 7. Backend test results (latest verified full run, 2 December 2026).</figcaption>
</figure>

| Security-relevant class | Tests | Failures | Time (s) |
|---|---|---|---|
| `ChildDataOwnershipIntegrationTest` (new) | 4 | 0 | 1.761 |
| `AuthServiceTest` | 18 | 0 | 0.741 |
| `SecurityIntegrationTest` (existing; started for the first time after §20 fix) | 5 | 0 | 0.319 |
| `ApiExposureSecurityIntegrationTest` (existing) | 7 | 0 | 5.052 |
| `AuthApiIntegrationTest` (existing) | 3 | 0 | 1.698 |
| `AuthConsentIntegrationTest` (existing) | 2 | 0 | 0.130 |

The 29 failing tests are listed in §21. They are not accepted or resolved; their root causes are not yet investigated.

## 20. Test Infrastructure Corrections

| Problem | Evidence | Change | Effect |
|---|---|---|---|
| Every `IntegrationTestBase` context failed to start | `NoSuchBeanDefinitionException: TokenRevocationPort` — the test profile excludes Redis auto-configuration, while revocation defaults to enabled, so neither adapter could load | `app.jwt.revocation.enabled: false` in `backend/src/test/resources/application-test.yml` | Integration tests start; `SecurityIntegrationTest` (5) passes again |
| Full suite aborted | `java.lang.OutOfMemoryError` during bean creation (6 occurrences) once contexts could load; no `maxHeapSize` set (Gradle default 512 MB) | `maxHeapSize = "2g"` in `backend/build.gradle.kts` | Full run completes; 0 OOM |
| Dev backend competing for memory | ~2.5 GB free with backend running | Backend stopped for the full and mutation runs, restarted afterwards (health 200) | Stable runs |

Limitations: the **no-op revocation adapter does not verify production revocation** (Redis adapter, fail-open behaviour) — there is no integration test for it. CI's backend job uses the same test profile and did not disable revocation, so CI integration tests were most likely failing to start as well; this is **unverified** (no CI run was observed).

## 21. Baseline Regression Comparison

| Item | Value |
|---|---|
| Baseline commit | `ce33a78` (HEAD; no production changes from this initiative) |
| Isolation | Temporary `git worktree` (`D:/Tamixa-baseline`, detached), removed afterwards |
| Changes applied to baseline | Only the two test-infrastructure fixes from §20 (otherwise no integration test could start) |
| Scope | The 9 classes with failures in the current run (44 tests) |
| Baseline result | 44 tests, **29 failed**, 10 min 34 s |
| Current result (same classes) | 44 tests, **29 failed** |
| Newly introduced failures | **0** |
| Failures resolved by this work | 0 |
| Same failing test set | Yes (per-test comparison) |

| Class | Failed (baseline) | Failed (current) | Typical symptom |
|---|---|---|---|
| `AdminNarrationWorkflowTest` | 6 | 6 | NPE reading id after create returned 400 |
| `AdminStoryManagementWorkflowTest` | 5 | 5 | 400 on create; 403 on list |
| `ProfileProgressTrackingWorkflowTest` | 8 | 8 | 404 on profile/progress endpoints; NPE |
| `MobileOnboardingWorkflowTest` | 3 | 3 | 404 |
| `StoryDiscoveryPlaybackWorkflowTest` | 2 | 2 | Response missing expected keys |
| `HostStoryClipStreamUrlIntegrationTest` | 1 | 1 | 404 instead of 200 |
| `PremiumVoiceGatingIntegrationTest` | 1 | 1 | 404 instead of 402 |
| `SubscriptionControllerTest` | 1 | 1 | 500 instead of 200 |
| `StoryServiceTest` | 1 | 1 | 500 instead of 201 |
| **Total** | **29** | **29** | |

These failures pre-date the security work. They are **not** acceptable and **not** resolved; investigation is pending (test reliability debt, §30). Two of them touch security-relevant behaviour (premium gating, admin story list 403) and must be understood before release.

## 22. Admin Application Test Report

| Check | Result |
|---|---|
| Jest (full) | 11 suites, 98 tests: **97 passed, 1 failed** |
| Proxy tests | `proxy-path.test.ts` 5/5 |
| TypeScript (`tsc --noEmit`) | No errors |
| ESLint (changed files) | No errors |
| Existing failure | `src/lib/interactive-characters.test.ts:543` — "every registered type has a label, defaults and checks" |
| Root cause | Commit `bffbaf4` (2026-11-16, "new activity types") added `calendar_date`, `catalogue_search`, `floor_plan` to `admin/src/lib/activity-registry.ts` but not to the test's expected list |
| Evidence it pre-dates this work | Neither the test nor its two source files (`interactive-characters.ts`, `activity-registry.ts`) have uncommitted changes; last changed in `7fbebad` and `bffbaf4` |
| Are the types intentional? | Yes: commit message, backend `InteractiveActivityValidator` support with tests, and mobile `LibraryGames.kt` implementation |
| Correction | **Proposed, not applied:** add the three type names to the expected list. To be committed separately from security work |

## 23. Security Tools, Plugins and Integrations

No security plugin, CLI scanner or GitHub Action was installed in this initiative. Versions below were verified against official sources on 2026-12-02 for the proposal only.

| Tool | Category | Status | Version / location | Notes |
|---|---|---|---|---|
| Claude Code | AI development tool | Installed and verified | 2.1.322 | Loads `CLAUDE.md` imports (§8) |
| `security-reviewer` agent | Custom Claude agent (not a plugin) | Installed and verified | `.claude/agents/security-reviewer.md` | Used in review passes 1–2 |
| Claude Code permission rules | Tool configuration | Installed and verified | `.claude/settings.json` | §10 |
| Claude hooks / Git hooks | — | Not present | — | None at baseline or after |
| Security-related MCP integrations / plugins | — | None installed | — | — |
| `npm audit --audit-level=critical` | Dependency audit | Existing in CI | `ci.yml` (web, admin) | Critical only |
| ESLint | Lint | Existing in CI | web (9), admin (8) | No security plugin |
| Gradle wrapper validation | Supply chain | Existing in CI | `gradle/actions/wrapper-validation@v4.4.4` | — |
| Dependabot | Dependency updates | Existing | `.github/dependabot.yml` | Not covering `/mobile`, `/story-pipeline`, Python, Docker |
| gitleaks CLI | Secret scanning | Proposed, awaiting approval | v8.30.1 (MIT) | CLI avoids the custom-licensed action and its org key |
| Semgrep CE | SAST | Proposed, awaiting approval | v1.187.0 (LGPL-2.1) | Free, no login; single-file analysis |
| Trivy | Dependency (npm/Python), image, IaC | Proposed, awaiting approval | v0.77.0 (Apache-2.0); action v0.36.0 | Action tags compromised 2026-03-19 (GHSA-69fq-xp46-6x23): pin by full SHA |
| Dependabot + Gradle dependency submission | Gradle vulnerabilities | Proposed, awaiting approval | `gradle/actions/dependency-submission` | Gradle has no lockfiles |
| mobsfscan | Mobile source scan | Proposed, awaiting approval | 1.2.0 (LGPL-3.0) | Report-only |
| CodeQL, GitHub secret scanning | SAST / secrets | Evaluated, rejected | — | Require paid GitHub Code/Secret Protection for private org repos |
| OSV-Scanner, OWASP Dependency-Check, Grype, Checkov, tfsec, TruffleHog, detekt | Various | Evaluated, rejected (overlap or unfit) | — | OSV/Trivy need Gradle lockfiles; Dependency-Check needs NVD key and is slow; tfsec merged into Trivy; detekt is quality, not security |

## 24. CI/CD Security Implementation

**Status: proposed architecture — not implemented.** Existing workflows: `ci.yml`, `gradle-wrapper-validation.yml`, `spec-first-guard.yml`, `pr-governance-metrics.yml`, `pr-metrics-export.yml`, `dora-metrics-report.yml`, `dora-from-workflow-run.yml`, `deploy-backend-example.yml`, `bootstrap-repo-labels.yml`. None performs secret scanning, SAST, container, IaC or mobile security scanning.

| Proposed job | Tool | Trigger | Policy | Est. cost / time |
|---|---|---|---|---|
| Secrets | gitleaks CLI (PR diff; full history once as baseline) | PR, push to main/develop | **Block** | Free; seconds |
| SAST | Semgrep CE (`p/kotlin`, `p/typescript`, `p/javascript`, `p/python`, `p/secrets`) | PR | Report-only, then block ERROR after triage | Free; ~1–3 min |
| Dependencies (npm, Python) | Trivy fs | PR | Block CRITICAL with a fix; report HIGH | Free; ~1 min |
| Dependencies (Gradle) | Dependabot + dependency submission | Push / schedule | Alerts + PRs | Free; <1 min |
| Images + IaC | Trivy image (4 Dockerfiles), Trivy config (`infra/terraform`) | PR touching Dockerfiles/infra | Block CRITICAL with fix; IaC report-only first | Free; ~1–4 min per image |
| Mobile | mobsfscan (`mobile/`) | PR touching mobile | Report-only | Free; <1 min |

Controls for the pipeline itself: every third-party action pinned to a full commit SHA with a version comment (Dependabot updates pins); least-privilege `permissions:`; no secrets in scan jobs; results as job summaries and artifacts (SARIF upload to the Security tab needs paid features); exceptions documented with reason, scope and review date.

<figure>
<svg viewBox="0 0 760 120" class="dg" xmlns="http://www.w3.org/2000/svg" font-family="Helvetica, Arial" font-size="11">
<rect x="10" y="40" width="90" height="40" rx="6" class="box"/><text x="55" y="64" text-anchor="middle">Pull request</text>
<rect x="130" y="10" width="120" height="30" rx="6" class="box"/><text x="190" y="30" text-anchor="middle">gitleaks (block)</text>
<rect x="130" y="45" width="120" height="30" rx="6" class="box"/><text x="190" y="65" text-anchor="middle">Semgrep (report)</text>
<rect x="130" y="80" width="120" height="30" rx="6" class="box"/><text x="190" y="100" text-anchor="middle">Trivy fs (block crit.)</text>
<rect x="280" y="10" width="140" height="30" rx="6" class="box"/><text x="350" y="30" text-anchor="middle">Trivy image + IaC</text>
<rect x="280" y="45" width="140" height="30" rx="6" class="box"/><text x="350" y="65" text-anchor="middle">mobsfscan (report)</text>
<rect x="280" y="80" width="140" height="30" rx="6" class="box"/><text x="350" y="100" text-anchor="middle">Existing tests / lint</text>
<rect x="460" y="40" width="130" height="40" rx="6" class="box"/><text x="525" y="58" text-anchor="middle">Summaries +</text><text x="525" y="72" text-anchor="middle">artifacts</text>
<rect x="620" y="40" width="130" height="40" rx="6" class="box"/><text x="685" y="58" text-anchor="middle">Human review</text><text x="685" y="72" text-anchor="middle">+ merge</text>
<g class="ln"><line x1="100" y1="60" x2="130" y2="25"/><line x1="100" y1="60" x2="130" y2="60"/><line x1="100" y1="60" x2="130" y2="95"/><line x1="250" y1="25" x2="280" y2="25"/><line x1="250" y1="60" x2="280" y2="60"/><line x1="250" y1="95" x2="280" y2="95"/><line x1="420" y1="60" x2="460" y2="60"/><line x1="590" y1="60" x2="620" y2="60"/></g>
</svg>
<figcaption>Figure 8. Proposed CI security workflow (not implemented).</figcaption>
</figure>

## 25. Automated Security Scan Results

**No security scanner was executed** in this initiative. There are no scan results to report. Results will be recorded here after Batch 2 is approved and run.

## 26. Mobile Security Status

### 26.1 Android (owned by the Android lead)

| Area | Observation (read-only review) | Status |
|---|---|---|
| Cleartext traffic | `usesCleartextTraffic="true"`, no `networkSecurityConfig` (composeApp manifest) | S-08 awaiting verification |
| Backups | `allowBackup="true"`; tokens may be included | S-08 |
| Token storage | EncryptedSharedPreferences (AES-256) | Existing control observed |
| Release build | `isMinifyEnabled` and `isShrinkResources` on | Observed |
| Exported components | Main activity with `tamixa://open`, `tamixa://story/` deep links; `AudioPlaybackService` (media session) | Not reviewed in depth |
| Logging | Ktor INFO, no headers/bodies | Observed |
| WebView | None found | — |
| Firebase | `google-services.json` is a **placeholder** (`tamixa-kids-placeholder`, zeroed ids); Crashlytics only; no Firestore/Storage/RTDB rules exist. Restrict the real API key to package + signing SHA when added | Reviewed |
| Logout integration | Clears local tokens only (S-02b) | Blocked (shared code) |
| Subscription verification | Web checkout; no in-app purchase verification on the server | Not reviewed |
| `local.properties` | Tracked (root and `mobile/`); holds `sdk.dir` and API base URL; build also reads Play signing passwords from it (S-16) | Migration plan below |
| Scanner results | None (mobsfscan proposed) | — |

**`local.properties` migration plan (not executed):** (1) add `local.properties.example` files; (2) tell the teammate to copy their `local.properties` aside **before** pulling, because untracking deletes the file from other checkouts; (3) one commit adds it to `.gitignore` and runs `git rm --cached` for both files; (4) the teammate restores their copy; signing values stay in env/CI secrets.

### 26.2 iOS (teammate-owned; no changes made)

`TokenStorage.ios.kt` stores tokens in `NSUserDefaults` (S-11). Recommended: Keychain with `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`. Requires the teammate's approval.

## 27. AI Security and Child Privacy Status

| Area | Existing control (observed) | Gap / proposal | Status |
|---|---|---|---|
| Prompt injection | `StorySafetyMiddleware.sanitizeParentCustomPrompt` (truncation, control chars, injection patterns, blocklist) | — | Existing |
| AI output safety | `isGeneratedContentChildSafe` substring blocklist; `StoryModerationService`; guardrails service | Weak for Tamil (S-14) | Awaiting |
| Structured output validation | Activity suggestions validated (types, ids, counts) with retry | No schema validation in narration adapters (S-14) | Awaiting |
| Provider failure | Gemini moderation fails closed | Provider error text returned in errors (S-12) | Awaiting |
| Usage limits | Global daily token limit; per-user story-generation rate limit; cartoon daily limit | Not per-user for all AI features | Not reviewed |
| Child account authorization | Ownership enforced on education endpoints (S-01) | Other child-linked features not re-audited | Partial |
| Parental consent | Terms, privacy and 18+ attestation at registration (`ConsentService`) | — | Existing |
| Child media storage / deletion | Account deletion revokes sessions, deletes rows, purges S3 voice data | Photos, cartoons, voice answers, rhyme recordings may remain (S-10) | Awaiting |
| Data export | `POST /data-export/request` | Not tested | Existing |
| Admin edits to child-facing text | Published without a moderation pass (S-04) | Moderate on publish | Awaiting |

No legal or regulatory compliance (COPPA, DPDP, GDPR) is claimed.

## 28. Independent Security Review Report

| Pass | Reviewer | Scope | Key findings | Outcome |
|---|---|---|---|---|
| 0 | Read-only agent executing the `security-reviewer` definition (the agent loads at session start and was not yet available) | All S-01/S-02/S-03 changes and tests | **F1 (Medium):** proxy denylist bypass via `.%09.`; F2: logout with expired access token; F3: same-second revocation gap; F4: scene-text publish without moderation; F5: quiz/classroom gaps | F1 fixed (allowlist + resolved-URL check), F3 fixed (`<=`); others recorded (S-02c, S-04, S-05, S-06) |
| 1 | `security-reviewer` agent | Implementation and tests | Confirmed S-01/S-03 controls; **ineffective vocabulary test** (passes without the fix); quiz cross-family scoring; classroom code entropy; `size=0` 500s; suspended-user access token; role/email change sessions; no route-handler test | Vocabulary test rewritten with seeded data and DB checks; findings recorded (S-02d/e, S-05–S-07) |
| 2 | `security-reviewer` agent (follow-up) | Corrected tests and unchanged production code | Tests strong for vocabulary, streak, level, teacher, auth; **T-1** quiz test cannot show an owner success; **T-2** one classroom assertion without a status check; open findings restated | T-1, T-2 recorded as test debt; no new vulnerability |

Final review outcome: S-01 and S-03 controls verified by code reading, tests and mutation; S-02 partially resolved; remaining items as in §11. The reviewer did not run tests; execution evidence comes from §17–§21.

## 29. Permanent Security Development Workflow

<figure>
<svg viewBox="0 0 760 150" class="dg" xmlns="http://www.w3.org/2000/svg" font-family="Helvetica, Arial" font-size="10.5">
<g>
<rect x="10" y="20" width="88" height="44" rx="6" class="box"/><text x="54" y="40" text-anchor="middle">Feature</text><text x="54" y="54" text-anchor="middle">request</text>
<rect x="108" y="20" width="88" height="44" rx="6" class="box good"/><text x="152" y="40" text-anchor="middle">Instructions</text><text x="152" y="54" text-anchor="middle" class="sm">auto</text>
<rect x="206" y="20" width="88" height="44" rx="6" class="box"/><text x="250" y="40" text-anchor="middle">Threat</text><text x="250" y="54" text-anchor="middle" class="sm">manual</text>
<rect x="304" y="20" width="88" height="44" rx="6" class="box"/><text x="348" y="40" text-anchor="middle">Implement +</text><text x="348" y="54" text-anchor="middle">validate</text>
<rect x="402" y="20" width="88" height="44" rx="6" class="box"/><text x="446" y="40" text-anchor="middle">AuthZ + logic</text><text x="446" y="54" text-anchor="middle" class="sm">manual</text>
<rect x="500" y="20" width="88" height="44" rx="6" class="box good"/><text x="544" y="40" text-anchor="middle">Reviewer</text><text x="544" y="54" text-anchor="middle" class="sm">agent</text>
<rect x="598" y="20" width="88" height="44" rx="6" class="box"/><text x="642" y="40" text-anchor="middle">Regression</text><text x="642" y="54" text-anchor="middle">tests</text>
<rect x="304" y="90" width="88" height="44" rx="6" class="box plan"/><text x="348" y="110" text-anchor="middle">Scanning</text><text x="348" y="124" text-anchor="middle" class="sm">planned</text>
<rect x="402" y="90" width="88" height="44" rx="6" class="box"/><text x="446" y="110" text-anchor="middle">CI tests</text><text x="446" y="124" text-anchor="middle" class="sm">existing</text>
<rect x="500" y="90" width="88" height="44" rx="6" class="box"/><text x="544" y="110" text-anchor="middle">Human</text><text x="544" y="124" text-anchor="middle">approval</text>
<rect x="598" y="90" width="88" height="44" rx="6" class="box"/><text x="642" y="110" text-anchor="middle">Deploy</text><text x="642" y="124" text-anchor="middle" class="sm">CI/humans only</text>
</g>
<g class="ln"><line x1="98" y1="42" x2="108" y2="42"/><line x1="196" y1="42" x2="206" y2="42"/><line x1="294" y1="42" x2="304" y2="42"/><line x1="392" y1="42" x2="402" y2="42"/><line x1="490" y1="42" x2="500" y2="42"/><line x1="588" y1="42" x2="598" y2="42"/><line x1="642" y1="64" x2="348" y2="90"/><line x1="392" y1="112" x2="402" y2="112"/><line x1="490" y1="112" x2="500" y2="112"/><line x1="588" y1="112" x2="598" y2="112"/></g>
</svg>
<figcaption>Figure 9. Security workflow for future changes. Green: automated today; dashed: planned (Batch 2).</figcaption>
</figure>

| Stage | Enforcement today |
|---|---|
| Instruction loading | Automated (Claude Code imports) |
| Threat assessment, validation, authorization and business-logic checks | Manual, required by `SECURITY_RULES.md` |
| Independent review | `security-reviewer` agent, invoked manually |
| Regression tests incl. positive/negative pairs, side effects, mutation where practical | Manual standard; tests run in CI (`:backend:test`) |
| Automated scanning | Planned (Batch 2) |
| Human approval | Required by `AGENTS.md` human gates |
| Deployment | CI/CD and authorised humans only |

## 30. Remaining Security Backlog

No Critical items are open. Priorities are recommendations.

| Group | ID | Description | Required work and tests | Dependency / approval | Priority |
|---|---|---|---|---|---|
| High | — | None open; S-01 fixed, S-02 partial | — | — | — |
| Medium | S-02a | Refresh replay / rotation | Revoke-on-use + reuse detection; test old token after refresh/logout | Web refresh mutex (teammate) | 1 |
| Medium | S-02c | Logout with expired access token | Refresh-only logout; HTTP test | — | 2 |
| Medium | S-02d | Suspended user's access token | Suspension check in filter/ownership service; HTTP test | — | 2 |
| Medium | S-02e | Sessions after role/email change, admin delete | `revokeAllForUser`; tokens bound to id; tests | — | 3 |
| Medium | S-05 | Quiz–story ownership, repeat submissions | Load via own story; idempotency; seeded-quiz test | — | 3 |
| Medium | S-06 | Classroom codes and joins | SecureRandom, unique constraint, rate limit, teacher approval | DB migration (human gate) | 4 |
| Low | S-07 | Pagination bounds | `@Min/@Max`; 400 tests | — | 5 |
| Awaiting verification | S-04, S-08, S-09, S-10, S-12, S-13, S-14, S-15, S-16 | See §11 | Verify, then fix with tests | S-16 needs teammate coordination | 4–6 |
| Blocked by teammate | S-02a (web part), S-02b (web), S-11 (iOS) | Client changes | Teammate implementation | Teammate approval | — |
| Blocked by approval | S-02b (mobile `commonMain`), Batch 2 | — | — | Project owner | — |
| Infrastructure | Redis fail-open; CI integration-test start (unverified) | Alerting; CI verification | — | — | 3 |
| Test reliability debt | 29 pre-existing backend failures; admin expected-list test; T-1 quiz owner success; T-2 status assertion; no HTTP tests for logout/refresh; no Redis adapter test; no proxy route test | Investigate and fix separately from security commits | — | — | 2 (premium gating and story-list 403 first) |

## 31. Security Completion Matrix

| Category | Implemented | Tested | Independently reviewed | Automated | Status |
|---|---|---|---|---|---|
| Security governance (canonical rules) | ✔ | n/a | ✔ | n/a | Complete |
| Claude instruction configuration | ✔ | ✔ fresh session | — | ✔ load | Complete |
| Cross-tool instruction loading | ✔ pointers | ✘ Cursor/Kiro/Copilot not tested | — | — | Partial |
| Security reviewer agent | ✔ | ✔ used | n/a | Manual invocation | Complete |
| Secret access restrictions | ✔ | ✔ dummy files | — | ✔ | Complete (tool-level, not OS sandbox) |
| Authentication / sessions | Partial | ✔ unit | ✔ | — | Partial (S-02a–e) |
| Authorization / resource ownership | ✔ education endpoints | ✔ integration + mutation | ✔ | CI tests | Complete for scope; S-05 open |
| Business logic | Documented; partly implemented | Partly | ✔ | — | Partial |
| Input validation | Existing + logout DTO | — | Partly | — | Partial (S-07) |
| Output validation | Existing partial | — | — | — | Awaiting (S-12, S-14) |
| Database integrity | No changes | — | — | — | Not addressed (S-05, S-06) |
| Mobile security | Not changed | — | Read-only | — | Awaiting (S-08, S-11, S-16) |
| AI security | Existing controls | — | Read-only | — | Awaiting (S-14) |
| Child privacy | Existing consent/deletion | — | Read-only | — | Awaiting (S-10) |
| Dependency security | Existing npm audit + Dependabot | — | — | Partial | Batch 2 |
| Secret scanning | ✘ | — | — | ✘ | Batch 2 |
| Static code scanning | ✘ | — | — | ✘ | Batch 2 |
| CI/CD security | ✘ | — | — | ✘ | Batch 2 |
| Regression testing | ✔ 16 new tests | ✔ | ✔ | ✔ in suite | Complete for scope; debt remains |
| Mutation testing | ✔ 6 mutations | ✔ | — | ✘ | Complete for listed controls |
| Independent verification | ✔ 3 passes | n/a | n/a | ✘ | Complete for scope |

## 32. Release Readiness and Conclusion

**Completed:** Claude-native security governance (canonical rules, imports verified in a fresh session, read-only reviewer, secret-file restrictions verified); ownership enforcement on all child-id education endpoints (S-01); admin proxy confinement (S-03); refresh/suspension/logout hardening (S-02, partial); 16 new security tests, all passing alone and in the full suite and proven by mutation; two test-infrastructure fixes that let integration tests run.

**Open:** five session-security items (S-02a–e), three confirmed business-logic and validation gaps (S-05–S-07), nine unverified findings, one teammate-owned item (S-11), 29 pre-existing backend test failures, one pre-existing admin test failure, and no automated security scanning in CI.

**Pending approvals:** Batch 2 tools; mobile/web logout integration; iOS Keychain storage; `local.properties` migration; separate commits for security and non-security changes (nothing is committed).

**Conclusion:** the evidence does **not** support production readiness. The application is not certified as secure. Recommended next phase: resolve S-02a–e and S-05, investigate the 29 failing backend tests (premium gating and admin story list first), apply the admin test correction, then approve and run Batch 2 so scan results can be recorded in §25.

<div class="pb"></div>

## Appendix A. Security-Related File Inventory

| Path | State |
|---|---|
| `CLAUDE.md` | New |
| `.claude/settings.json`, `.claude/agents/security-reviewer.md` | New |
| `docs/security/SECURITY_RULES.md`, `SECURITY_REVIEW.md`, `SECURITY_AUDIT_2026-12.md` | New |
| `.cursor/rules/security-vulnerabilities.mdc`, `security-agent.mdc` | Modified |
| `.kiro/steering/security-vulnerabilities.md`, `security-agent.md` | Modified |
| `.github/copilot-instructions.md`, `.github/instructions/security.instructions.md`, `.github/prompts/review-security.prompt.md` | Modified |
| `backend/src/main/kotlin/com/tamixa/application/service/ChildAccessService.kt` | New |
| `backend/src/main/kotlin/com/tamixa/api/education/{ReadingStreak,ReadingLevel,Vocabulary,Quiz,Teacher}Controller.kt`, `dto/TeacherDto.kt` | Modified |
| `backend/src/main/kotlin/com/tamixa/api/exception/GlobalExceptionHandler.kt` | Modified |
| `backend/src/main/kotlin/com/tamixa/application/auth/AuthService.kt`, `api/auth/AuthController.kt` | Modified |
| `backend/src/main/kotlin/com/tamixa/api/auth/dto/LogoutRequest.kt` | New |
| `backend/src/main/kotlin/com/tamixa/application/admin/AdminService.kt`, `infrastructure/jwt/JwtService.kt`, `infrastructure/redis/RedisTokenRevocationAdapter.kt` | Modified |
| `backend/src/test/kotlin/com/tamixa/api/education/ChildDataOwnershipIntegrationTest.kt` | New |
| `backend/src/test/kotlin/com/tamixa/application/auth/AuthServiceTest.kt`, `backend/src/test/resources/application-test.yml`, `backend/build.gradle.kts` | Modified |
| `admin/src/lib/proxy-path.ts`, `admin/src/lib/proxy-path.test.ts` | New |
| `admin/src/app/api/[...path]/route.ts`, `admin/src/lib/api.ts`, `admin/src/contexts/auth-context.tsx` | Modified |

## Appendix B. New Instruction Files (complete)

**`CLAUDE.md`**

```
# Tamixa — Claude Code instructions

Kept short on purpose: everything below is loaded in every session.

@AGENTS.md
@docs/security/SECURITY_RULES.md

## Claude-specific notes
- AGENTS.md above is the shared playbook; docs/security/SECURITY_RULES.md is the canonical security source for
  every tool. Edit rules there, never copy them into this file or other tool folders.
- Area rules in .cursor/rules/*.mdc are not auto-loaded by Claude: read the relevant one before working in that
  area (e.g. backend-kotlin.mdc, api-design-agent.mdc, database-migrations-agent.mdc, mobile-first.mdc).
- Security-sensitive changes (auth, ownership, payments/entitlements, uploads, AI input/output, child data, proxies,
  migrations) get an independent review by the security-reviewer agent before you call them done, plus
  regression tests. Report verified vs unverified controls and remaining risks.
- Real secrets (.env, keystores, credential files) are blocked by .claude/settings.json; use .env.example
  for variable names and ask the owner for values.
```

**`.claude/agents/security-reviewer.md`**

```
---
name: security-reviewer
description: Independent, read-only security review of changed or named code in the Tamixa repo (auth,
  ownership/IDOR, validation, business logic, AI input/output, child data, mobile, proxies, migrations). Use after
  any security-sensitive change and before calling it done. Give it the list of changed files and the intent.
tools: Read, Grep, Glob
model: inherit
---
You are the Tamixa security reviewer. You are read-only: never edit files, never run commands that change state,
never approve or "fix" your own findings, and never print secret values (report file:line and variable name only).
Before reviewing, read docs/security/SECURITY_RULES.md and docs/security/SECURITY_REVIEW.md, then follow that
procedure on the files you were given and the code they call or are called by. Be concrete and evidence-based ...
Separate Confirmed findings from Potential ones and from False positives, list missing regression tests, and end
with verified controls, unverified controls and remaining risks. Never state that the code has no vulnerabilities.
```

`docs/security/SECURITY_RULES.md` and `SECURITY_REVIEW.md` are maintained in the repository; their section headings are: Principles; Secrets & sensitive data; Validation (server is the authority); Authentication & authorization; Business logic integrity (every feature); Database; API & web (admin, web); AI / LLM; Mobile (Android/iOS); Child privacy & safety; Testing & definition of done — and Steps / Output for the review procedure. The sanitised permission configuration is reproduced in §10.

## Appendix C. Test Execution Commands

| Purpose | Command |
|---|---|
| Ownership integration test | `./gradlew.bat :backend:test -Ptamixa.backendOnly=true --tests "com.tamixa.api.education.ChildDataOwnershipIntegrationTest"` |
| Auth unit tests | `./gradlew.bat :backend:test -Ptamixa.backendOnly=true --tests "com.tamixa.application.auth.AuthServiceTest"` |
| Full backend suite | `./gradlew.bat :backend:test -Ptamixa.backendOnly=true --continue` |
| Baseline (worktree on `ce33a78`) | Same command with `--tests` for the 9 failing classes |
| Admin tests | `npx jest`; `npx jest src/lib/proxy-path.test.ts` |
| Admin type check / lint | `npx tsc --noEmit -p .`; `npx eslint <changed files>` |
| Instruction loading | `claude -p "<questions>" --max-turns 1` |

## Appendix D. Evidence Excerpts

```
Full backend run:   592 tests completed, 29 failed — BUILD FAILED in 14m 33s
Baseline (9 cls):    44 tests completed, 29 failed — BUILD FAILED in 10m 34s
                     introduced: []  resolved: []
Mutation run 1:      ChildDataOwnershipIntegrationTest 4/4 FAILED (404 expected; 201/200/400 actual)
                     AuthServiceTest 3 FAILED (UnnecessaryStubbingException x2, NullPointerException)
Mutation run 2:      AuthServiceTest 3 FAILED: "Expected ... to be thrown, but nothing was thrown"
Restore:             "all originals restored (sha256 match)"
Proxy runtime:       /api/v1%2F..%2F..%2Factuator%2Fmetrics -> 404 ; /api/v1/.%09./.%09./actuator/health -> 404
                     /api/v1/health -> 200 ; /api/v1/library/stories?page=0&size=1 -> 401 (backend)
Admin jest:          Tests: 1 failed, 97 passed, 98 total
```

## Appendix E. Official Tool References

| Tool | Reference |
|---|---|
| Claude Code memory / imports | https://code.claude.com/docs/en/memory.md |
| Claude Code sub-agents | https://code.claude.com/docs/en/sub-agents.md |
| Claude Code permissions | https://code.claude.com/docs/en/permissions.md |
| GitHub security features | https://docs.github.com/en/code-security/getting-started/github-security-features |
| gitleaks | https://github.com/gitleaks/gitleaks |
| Semgrep CE | https://docs.semgrep.dev/deployment/oss-deployment |
| Trivy | https://trivy.dev/latest/docs/ |
| Trivy advisory GHSA-69fq-xp46-6x23 | https://github.com/aquasecurity/trivy/security/advisories/GHSA-69fq-xp46-6x23 |
| Gradle dependency submission | https://docs.github.com/en/code-security/supply-chain-security/understanding-your-software-supply-chain/dependency-graph-supported-package-ecosystems |
| mobsfscan | https://github.com/MobSF/mobsfscan |
