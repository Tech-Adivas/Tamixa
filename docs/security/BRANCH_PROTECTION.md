# Branch protection (owner action in GitHub settings)

Settings an admin applies in **GitHub → Settings → Branches / Rulesets** for `main` and `dev`. Agents cannot apply
them (repo admin rights). Re-check after renaming a workflow job, because required checks are matched by job name.

## Rules for `main` (and `dev`)
| Setting | Value | Why |
|---|---|---|
| Require a pull request before merging | On, 1 approval; dismiss stale approvals on new commits | Human gate (AGENTS.md) |
| Require review from Code Owners | On once `CODEOWNERS` exists | Security files reviewed by the owner |
| Require status checks to pass | On; branch must be up to date | See the list below |
| Require conversation resolution | On | Review comments are not lost |
| Block force pushes and deletions | On | History and audit trail |
| Restrict who can push | Admins and CI only for `main` | Only CI/CD and authorised people deploy |
| Allow bypass | Nobody (admins included), except emergency with a written reason | Fail securely |

## Required status checks (`security-scan` workflow)
| Check (job name) | Required? | Blocks on |
|---|---|---|
| `Secrets (gitleaks 8.30.1)` | **Yes** | Any secret in the pushed or PR commits |
| `Dependencies + IaC (Trivy 0.77.0)` | **Yes** | CRITICAL dependency vulnerability that has a fix (HIGH and IaC are report-only steps) |
| `SAST (Semgrep CE 1.187.0)` | No (report-only) | Make required after its findings are triaged and ERROR-level ones are fixed |
| `Mobile source (mobsfscan 1.2.0)` | No (report-only) | — |
| `Gradle dependency graph` | No | Feeds Dependabot alerts |
| Existing build/test jobs (backend, admin, web) | Yes, once they are green on `dev` | Backend has 29 pre-existing failures to fix first |

## Also turn on (Settings → Code security)
Dependabot alerts and security updates; secret scanning with push protection; private vulnerability reporting.

## If a blocking check fails
Secret: remove it from the commit **and rotate it** (removing is not enough once pushed). Dependency: upgrade to the
fixed version; if none is safe yet, record a time-limited exception in `SECURITY_AUDIT_*.md` with an owner and date.
