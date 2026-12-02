# Tamixa — Claude Code instructions

Kept short on purpose: everything below is loaded in every session.

@AGENTS.md
@docs/security/SECURITY_RULES.md

## Claude-specific notes
- `AGENTS.md` above is the shared playbook; `docs/security/SECURITY_RULES.md` is the canonical security source for
  every tool. Edit rules there, never copy them into this file or other tool folders.
- Area rules in `.cursor/rules/*.mdc` are not auto-loaded by Claude: read the relevant one before working in that
  area (e.g. `backend-kotlin.mdc`, `api-design-agent.mdc`, `database-migrations-agent.mdc`, `mobile-first.mdc`).
- Security-sensitive changes (auth, ownership, payments/entitlements, uploads, AI input/output, child data, proxies,
  migrations) get an independent review by the `security-reviewer` agent before you call them done, plus
  regression tests. Report verified vs unverified controls and remaining risks.
- Real secrets (`.env`, keystores, credential files) are blocked by `.claude/settings.json`; use `.env.example`
  for variable names and ask the owner for values.
