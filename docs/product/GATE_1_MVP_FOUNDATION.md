# Gate 1 MVP Foundation

**Status:** implementation baseline for review. This is a repository-derived foundation, not a substitute for the Tamixa Gate 1 MVP Charter or MVP Risk Register. Those Drive documents were not available through the connected tools in this session; reconcile this baseline with their approved wording and owners before declaring Gate 1 complete.

## Gate 1 objective

Deliver a reviewable, child-safe foundation for a single age 6–8 cinematic Living Tamil Village slice. Keep the existing Tamixa product paths working. This gate establishes product boundaries, fictional-data defaults, risk ownership, regression checks, and a staged implementation path; it does not claim visual, device, or child-user approval.

## MVP boundary

The vertical slice is a short, curated Tamil village visit with a clear beginning and ending. Children can move continuously between a small set of connected places and tap a visible in-world object to trigger a safe, authored response. Narration remains optional and can be paused or replayed. Progress is local to the session and resettable. Parent-facing controls explain the experience and provide an exit.

The slice does not add user-generated stories, open chat, social sharing, location sensing, child voice/photo collection, voice cloning, purchases, advertising, or child-targeted behavioral analytics. This is a scope restriction for the slice; existing unrelated Tamixa features are not disabled by this document.

## Safe defaults

- Fixtures and demos use invented characters, names, stories, and village places; do not copy production child or parent records into development or tests.
- The slice requires no child name, date of birth, contact detail, precise location, photo, or voice recording. Age band selection is parent controlled and optional for demonstration.
- Instrument only coarse, aggregate operational events needed to understand reliability. Do not attach child identifiers, free text, audio, or precise location.
- Third-party model, analytics, storage, and media calls are out of scope for the local demo. Any later integration requires an explicit privacy review and data-flow update.
- Interactive content is curated and validated before release. No runtime-generated dialogue or unmoderated external links are part of this slice.

## Existing implementation evidence

At source HEAD `a1be054445837f094705c1c7134937d50278e7de` (`feature/tamixa-enhancements`, fetched 2026-11-11):

- Mobile is Kotlin Multiplatform with Compose (`mobile/composeApp`), with shared interactive story graphs, timelines, overlays, narration playback and common tests. Existing rendering is Compose UI, artwork, and media surfaces; repository searches did not identify an integrated real-time 3D engine or world scene runtime.
- Backend is Kotlin/Spring with PostgreSQL, Redis and S3 adapters. It has curated story and interactive graph APIs, content validation/moderation, TTS/narration, parent voice-consent flows, and analytics endpoints.
- Web is React/Vite parent-facing UI. Admin is Next.js content, narration, voice and analytics tooling. `story-pipeline` is a TypeScript prompt/validation pipeline.
- Existing safeguards include story/narration safety validation, consent gates for parent voice features, account deletion paths, and security/privacy tests. These controls are not evidence that a new child experience has passed privacy or usability review.
- No V13–V16 standalone prototype integration was found in the app trees. The V13–V16 references found are database migration names or feature documentation; do not treat them as proof that prior prototypes are integrated.
- Existing narration/audio includes TTS providers, stored/streamed narration, playback UI and tests. Assess latency, offline behavior, licensing and device performance before choosing any additional media stack.

## Traceability

The machine-readable policy lives in [`gate1-controls.json`](gate1-controls.json). Each risk has an owner role, control, evidence path, and release check. `.github/workflows/ci.yml` validates this policy on pull requests to the enhancements branch as well as the existing default targets.

## Gate exit checks

1. Approved Charter and Risk Register have been reconciled with this baseline and named owners accept residual risks.
2. Fictional-only fixtures and the feature boundary are covered by CI checks.
3. Curated story and object-interaction paths pass automated tests for safe content, reachable endings, pause/exit behavior, and resettable progress.
4. A device matrix and performance budget are agreed; supported target devices pass hands-on review with recorded evidence.
5. Parent privacy notice, consent language, retention/deletion behavior, and analytics data flow are reviewed before any real child data is introduced.

Passing repository checks alone does not satisfy checks 4 or 5.
