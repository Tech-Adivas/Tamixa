# Gate 1 MVP Foundation

**Status:** repository implementation baseline aligned to the supplied `TAMIXA — MVP Risk Register and Release Gates.xlsx` (prepared 2026-11-11). It is not an approval record: the workbook marks the release NO-GO, the Gate 1 charter draft-only, and decisions/owners/signoffs pending. The Managing Director and discipline owners must make and record those decisions before Gate 1 is complete.

## Gate 1 objective

Deliver a reviewable, child-safe foundation for one proposed 8–12-minute, age 6–8 cinematic Living Tamil Village → Pottery → Bridge → Riverbank episode. Keep the existing Tamixa product paths working. This gate establishes product boundaries, fictional-data defaults, risk/control traceability, regression checks, and a staged implementation path; it does not claim visual, device, legal, learning, or child-user approval. Scope and release target remain proposed until the accountable owners sign them.

## MVP boundary

The proposed vertical slice is a curated Tamil village visit with a clear beginning and ending. Children can move continuously between Village, Pottery, Bridge, and Riverbank and tap a visible in-world object to trigger a safe, authored response. The story should integrate three educator-reviewed learning activities; detached quizzes are not a substitute. Narration remains optional and can be paused or replayed. Progress is local to the session and resettable. Parent-facing controls explain the experience and provide an exit.

For this slice, do not add real child identifiers, child audio/video capture, microphone/camera access, precise location, third-party tracking/analytics, user-generated content, open AI dialogue, stranger contact, social sharing, targeted advertising, or purchases. Use fictional/offline profiles until privacy and legal review. Any collected real child data requires an approved data map, counsel review, consent/notice/retention/deletion design, and applicable signoffs before pilot; a supervised child pilot and public child-facing release are separate milestones. These are proposed restrictions for this slice; this document does not disable unrelated existing Tamixa features.

## Safe defaults

- Fixtures and demos use invented characters, names, stories, and village places; do not copy production child or parent records into development or tests.
- The slice requires no child name, date of birth, contact detail, precise location, photo, or voice recording. Age band selection is parent controlled and optional for demonstration.
- Do not instrument child-facing analytics or enable third-party tracking in development. Any future operational telemetry requires a documented need, data-flow review, minimization, and approval; never attach child identifiers, free text, audio, video, or precise location.
- Third-party model, analytics, storage, and media calls are out of scope for the fictional/offline prototype. Any later integration requires an explicit privacy/security review and data-flow update.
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

The workbook `MVP Gate`, `Risk Register`, `MVP Controls`, `Evidence Log`, `Decision Log`, and `Gate 1 Owners` sheets are the source for the proposed boundary and gate/control traceability. The machine-readable mirror lives in [`gate1-controls.json`](gate1-controls.json): it tracks all 18 workbook risks (R01–R18), all 26 P0 controls (C01–C26), accountable roles, gates, source status, and reciprocal risk/control mappings. CI checks that required source IDs, mappings, and restrictions remain present; passing that check does not approve any control. `.github/workflows/ci.yml` runs these checks for pull requests to the enhancements branch and existing default targets.

The user explicitly approved proceeding with development for R01–R05 on 2026-11-12. This is recorded as development authorization only. Control evidence, specialist signoff, residual-risk acceptance, and release approval remain separate and pending.

## Gate exit checks

1. The Managing Director approves the Charter decisions and scope; named accountable people accept ownership. The workbook currently records a draft Charter, proposed role coverage, pending approvals, and NO-GO.
2. Fictional-only fixtures and the feature boundary are covered by CI checks.
3. Curated story and object-interaction paths pass automated tests for safe content, reachable endings, pause/exit behavior, and resettable progress.
4. A device matrix and performance budget are agreed; supported target devices pass hands-on review with recorded live-GPU evidence. No actual M4/Android/iOS GPU approval is recorded in the workbook.
5. Parent privacy notice, consent language, retention/deletion behavior, and data flows are reviewed before any real child data or supervised child pilot is introduced.
6. All release-blocking risks and P0 controls have approved evidence and specialist signoffs; the MD records the formal go/no-go decision. The workbook currently marks 14 release-blocking risks and 26 P0 controls as not approved.

Passing repository checks alone does not satisfy these evidence and approval gates. An internal adult-only demo with fictional/offline profiles, a supervised child pilot, and a public child-facing MVP are separate release boundaries.
