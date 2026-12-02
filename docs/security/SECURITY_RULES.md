# Tamixa security rules (canonical)

The single source of security rules for every AI tool and developer (Claude, Cursor, Kiro, Copilot point here).
Change rules **here only**. Owner: Android/backend lead. Review: quarterly (next 2027-03).
Audit procedure for reviews: [SECURITY_REVIEW.md](SECURITY_REVIEW.md).

## Principles (always)
Secure by default; least privilege; deny by default; defence in depth; fail securely. Never trust client input,
client-side validation, data from storage/other services, or AI output. Never disable or bypass a security control
to make a feature work, never swallow security errors, and never call code secure because it compiles or passes
functional tests.

## Secrets & sensitive data
- Secrets only from env/config (`.env` is gitignored; `.env.example` holds placeholders). Never hardcode, log, echo
  in terminal output, or paste secrets into reports, tests, prompts or commits. Do not open real `.env`/keystores.
- Never log tokens, passwords, OTPs, API keys or child/parent PII (names, email, phone, photos, voice). Mask `***last4`.
- Error responses: generic message + trace id; no stack traces, SQL, internal paths or provider error bodies.

## Validation (server is the authority)
- Validate every external input at the trusted boundary: DTOs use `@Valid` + constraints (`@NotBlank`, `@Size`,
  `@Min/@Max`, `@Pattern`); allowlists for enums (themes, languages, statuses, roles); cap sizes (body, lists,
  strings, files, JSON depth); reject unknown/malformed fields where it matters.
- Treat DB rows, webhooks, external APIs, local storage, uploaded files and AI responses as untrusted input too.
- Keep validation, normalisation, sanitisation, authorization and business rules separate; client checks are UX only.
- Parameterised queries only; no user input in SQL, shell commands, file paths or URLs (SSRF/path traversal).

## Authentication & authorization
- Every non-public endpoint requires auth; admin endpoints `@PreAuthorize("@adminAuth.hasPermission(...)")`.
- **Role is not ownership.** For any resource addressed by id (child, story, voice, avatar, classroom, quiz,
  subscription) verify the caller owns it or is legitimately linked (parent→own children, teacher→own classroom,
  admin by permission). Take identity from the security context, never from path/body ids.
- Tokens: access vs refresh types enforced; refresh must check revocation, suspension and deletion; logout,
  password change and suspension invalidate sessions. Role/permission changes must not wait for token expiry when risky.
- `/dev/**`, `/debug/**`, seed endpoints: `@Profile("dev")` **and** URL rules; never enabled in production.

## Business logic integrity (every feature)
Model critical flows as state machines and check: invalid/skipped state transitions; cross-account access;
duplicate and repeated one-time operations (idempotency keys, unique constraints); concurrent requests (transactions,
optimistic locks); negative/overflow quantities; subscription, entitlement and premium-gate manipulation; payment
verification (server-side, signed webhooks, never trust the client); reward/achievement/streak manipulation;
usage-limit and time-window bypass; partial failures leaving inconsistent data; external API and AI failures
(timeouts, fallbacks, no half-saved state). Enforce these on the server, never only in mobile/web.

## Database
Migrations are reviewed (human gate), backward-compatible, with constraints (NOT NULL, FK, UNIQUE) that encode the
business rules. No destructive operations without explicit approval and a backup. Least-privilege DB users.

## API & web (admin, web)
CORS restricted (no `*` with credentials); rate limits on auth, OTP, AI and upload endpoints; CSRF considered for
any cookie-authenticated route. Proxies must only forward to the backend API prefix (no `..`, encoded separators or
arbitrary hosts). Never render untrusted HTML (`dangerouslySetInnerHTML`) without sanitising; tokens in
`localStorage` are XSS-exposed, so keep CSP and dependency hygiene tight.

## AI / LLM
- All LLM output is untrusted: parse with schema validation, enforce types/lengths/allowed values, retry or fail
  closed; never execute it or let it change auth, permissions, tools or prices.
- User/admin text going into prompts is sanitised (`StorySafetyMiddleware`), never contains secrets or child PII
  beyond what the feature needs; guard against prompt injection (instructions inside user text, documents, pages).
- Child-facing content passes moderation and child-safety checks before saving or publishing; checks fail closed.
- Cap tokens, cost and usage per user/day; tools and MCP follow [MCP_POLICY](../MCP_POLICY.md) (least privilege,
  human approval for Act-mode).

## Mobile (Android/iOS)
Assume the app can be decompiled and modified: no secrets or authorization decisions in the client; entitlements
verified on the server. Tokens in encrypted storage (Android EncryptedSharedPreferences, iOS Keychain). Release
builds: no cleartext traffic (debug-only exceptions), no debug logs of PII/tokens, minify on, `debuggable` off,
backups exclude tokens. Deep links and exported components validate input and never skip auth.

## Child privacy & safety
Collect the minimum about children; parental consent before collection; child data visible only to its parent
(and linked teacher/admin by permission); photos, voice and recordings stored privately and purged on account
deletion; no child data to third parties beyond the documented processors; no open child-to-stranger communication.
Do not claim legal compliance (COPPA, DPDP, GDPR) without evidence.

## Testing & definition of done
A security-relevant change is done only when applicable checks pass: input validation, output validation,
authentication, authorization **and ownership** (other parent/child/teacher denied, admin per permission),
business-logic invariants, error handling, no sensitive data exposure, dependency risk reviewed, and **regression
tests** for each fixed vulnerability (never weaken a test to make it pass). Security-sensitive changes get an
independent review by the security reviewer (Claude agent `security-reviewer`).

Security tests must prove the control, not just a failed request:
- Assert the intended control (e.g. ownership), not merely a non-2xx status; the request must otherwise be valid
  (real ids, valid body) so it cannot fail for an unrelated reason (validation, missing data, auth).
- Every authorization test has both sides: the authorized caller succeeds with the same request the unauthorized
  caller is refused.
- Refused operations must leave no side effects: check the database/state after the attempt.
- Where practical, prove it by mutation: with the control removed the test must fail on its security assertion.
- Tell infrastructure failures (context startup, OOM, containers, mocks) apart from assertion failures; a test that
  never reached its assertion has verified nothing.
- Security tests must pass alone and in the full suite. Never report an unverified control as verified. Report verified controls,
unverified controls, open vulnerabilities and remaining risks separately; never claim "no vulnerabilities".
Never test against production; no commits, pushes or deploys without the owner's approval.
