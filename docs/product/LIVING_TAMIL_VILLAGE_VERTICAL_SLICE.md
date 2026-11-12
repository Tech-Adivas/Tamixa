# Living Tamil Village: Age 6–8 Vertical Slice

## Proposed scope (pending Gate 1 approval)

One 8–12-minute age 6–8 episode follows Village → Pottery → Bridge → Riverbank. It has three story-integrated learning activities and a continuous, guided journey. The workbook’s Decision Log marks the age band, release target, world/story scope, and narration strategy as under review or open; this is a planning baseline, not signed product scope. Keep internal fictional-data demonstration, supervised child pilot, and public child-facing release as separate milestones.

Development of mitigations for R01–R05 is approved by the user. This starts implementation work; it does not mark any of those release risks or controls as resolved.

## Experience architecture

Reuse the current mobile app shell, auth/session boundary, Compose navigation and audio playback where they fit. Add a dedicated exploration module behind an explicit parent-controlled entry point. Keep world content in a versioned, curated asset bundle so the first slice needs no child profile data or online generation.

Represent each place as a node with authored visual assets, Tamil-first reviewed narration cues, and a small set of interactive objects. An object interaction is a typed action mapped to an authored response (short animation, sound, narration, or a new reachable place); never execute arbitrary content from the asset bundle. Integrate three educator-reviewed activities into the story. Maintain position and visited-object state in ephemeral session memory, with a single reset action. Preserve a clear always-available pause and exit affordance.

### Rendering decision

The inspected app uses Compose UI, illustrations, animation/drawing primitives, and native media surfaces. Existing audio/narration is substantially more mature than any 3D scene capability. No integrated real-time 3D engine was identified at the audited source revision. The workbook calls for a same-scene Babylon.js vs Unity comparator only if native is a priority, plus actual M4/Android/iOS device evidence and a signed ADR. Inventory the V16 scene, GLB, route, audio, and existing app capabilities first. Begin with the lowest-risk prototype compatible with the signed release target; measure actual device performance and interaction quality. Compare engine options only against agreed requirements, and record licensing, binary-size, accessibility, offline, performance, and maintenance trade-offs in an ADR before any engine change. Static/Blender output does not prove live GPU quality.

## Incremental backlog

| Step | Deliverable | Acceptance evidence | Gate / dependency |
|---|---|---|---|
| 0. Product alignment | MD confirms age band, 8–12-minute route, browser/native target, budget cap, fictional/offline default, and accountable owners | Signed charter decisions, named owners, risk dispositions | Workbook currently marks these decisions/owners pending; no full-build spend before G2/G3 |
| 1. V16 and dependency inventory | Inspect real route/GLB/assets/audio, SDKs, permissions, network calls, local storage, and existing 3D/audio capability | Versioned inventory and data-flow / third-party register | Verify what is integrated; do not infer integration from standalone V13–V16 artifacts |
| 2. Content and interaction schema | Versioned place/object/response model for Village → Pottery → Bridge → Riverbank; three in-story learning activities; invented characters and Tamil-first copy | Schema validation; graph reachability; safety tests; educator-reviewed objectives | Works without backend or personal data |
| 3. Art, language, and audio | Ten-shot art bible; reviewed Tamil script/subtitles; approved human narration or reviewed Tamil TTS with fallback | Signed reference criteria; two fluent Tamil reviewers; reviewed audio ledger and rights | No English fallback; no TTS availability treated as content approval |
| 4. Continuous exploration and safety | Continuous guided travel, collision-safe bridge, tap-to-interact objects, parent entry/exit, reset, captions, replay, reduced motion, touch alternatives | Navigation/session tests, 10/10 safe route traversals, accessibility review | Internal Android devDebug graybox now exercises route progress and authored interaction state; it is not production navigation or evidence of collision/usability approval. No open chat/UGC/stranger contact/uploads/location/purchases/ads |
| 5. Device and engine benchmark | Agree minimum M4/Android/iPhone matrix; profile same scene and decide whether native comparison is needed | Actual-device FPS/frame-time, memory, load, thermal evidence; signed ADR | No engine migration absent benchmark; mobile initial target 30 FPS is provisional |
| 6. Privacy, security, and operations | Counsel review, permissions/SDK audit, threat model/SBOM, data map, incident and rollback playbook | Written legal/safeguarding review, scans, negative tests, recovery drill | Before any child data or supervised pilot |
| 7. Pilot and release readiness | Separate supervised pilot and public-release decisions; collect only approved, de-identified study observations | Signed discipline evidence, learning/usability report, residual-risk acceptance and MD go/no-go | Current workbook posture is NO-GO; no claim of child approval without actual study |

## Backlog exclusions

Do not add real child identifiers, child audio/video capture, microphone/camera access, real-world map/location data, third-party tracking, generated live dialogue, open chat, UGC, stranger contact, ads, purchases, social features, or an engine dependency until separate approved scope, privacy/safety assessment, and architecture decision exist.
