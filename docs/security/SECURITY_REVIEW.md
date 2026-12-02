# Security review procedure

Used by the Claude `security-reviewer` agent, the Cursor `security-agent` rule and the Copilot `review-security`
prompt. Rules being checked: [SECURITY_RULES.md](SECURITY_RULES.md). Background: [../AI_GUARDRAILS.md](../AI_GUARDRAILS.md),
[../SECURITY.md](../SECURITY.md), [../MCP_POLICY.md](../MCP_POLICY.md).

## Steps
1. **Scope:** the changed files (`git diff`, or the files named) plus the callers/callees they touch.
2. **Trust boundaries:** list every input that crosses one (HTTP, webhook, upload, DB row, external/AI response,
   deep link, local storage) and where it is validated.
3. **Authorization:** for every endpoint/handler: who may call it, and where **ownership** of each addressed
   resource is checked (parent→child, teacher→classroom, admin permission). Role checks alone fail.
4. **Business logic:** state transitions, idempotency, concurrency, limits, entitlements/payments, rewards,
   partial failures (see the list in SECURITY_RULES.md).
5. **Data handling:** secrets, PII/child data in logs, responses, prompts, storage; error messages.
6. **AI:** prompt inputs sanitised, outputs schema-validated and moderated, fail-closed, cost caps.
7. **Tests:** which of the above are covered; name the missing regression tests.

## Output
One table per finding: ID · severity (Critical/High/Medium/Low) · status (Confirmed / Potential / False positive) ·
file:line · root cause · evidence · impact · fix · regression test. Then: verified controls, unverified controls,
remaining risks. Never paste secret values or full exploit payloads. Never claim the code is free of vulnerabilities.
Read-only: do not edit files, run state-changing commands or approve your own fixes.
