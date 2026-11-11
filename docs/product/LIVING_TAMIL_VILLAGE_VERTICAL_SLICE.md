# Living Tamil Village: Age 6–8 Vertical Slice

## Experience architecture

Reuse the current mobile app shell, auth/session boundary, Compose navigation and audio playback where they fit. Add a dedicated exploration module behind an explicit parent-controlled entry point. Keep world content in a versioned, curated asset bundle so the first slice needs no child profile data or online generation.

Represent each place as a node with authored visual assets, safe narration cues, and a small set of interactive objects. An object interaction is a typed action mapped to an authored response (short animation, sound, narration, or a new reachable place); never execute arbitrary content from the asset bundle. Maintain position and visited-object state in ephemeral session memory, with a single reset action. Preserve a clear always-available pause and exit affordance.

### Rendering decision

The inspected app uses Compose UI, illustrations, animation/drawing primitives, and native media surfaces. Existing audio/narration is substantially more mature than any 3D scene capability. No integrated real-time 3D engine was identified at the audited source revision. Begin with a low-risk 2.5D scene prototype using existing Compose and authored layered assets. Measure device performance and interaction quality first. Compare a native scene/runtime option only if the prototype cannot meet the agreed camera, object interaction, or performance requirements; record licensing, binary-size, accessibility, and offline trade-offs in an ADR before adding an engine.

## Incremental backlog

| Step | Deliverable | Acceptance evidence | Gate / dependency |
|---|---|---|---|
| 0. Product alignment | Reconcile this baseline with the Drive Charter and Risk Register; confirm owner and data-flow decisions | Reviewed change log, owners, risk dispositions | Before scope is treated as approved |
| 1. Content and interaction schema | Versioned place/object/response model; sample village with invented characters and Tamil-first copy | Schema validation; graph reachability and content safety tests | Can run without backend or personal data |
| 2. Exploration prototype | Continuous movement across connected places, camera/viewport behavior, visible tappable objects | Android/iOS interaction tests plus hands-on device captures | Use Compose layered scene prototype first |
| 3. Narration and sound | Optional narration, pause/resume/replay, safe audio fallback and local asset loading | Playback state tests, asset/licence inventory, offline test | Reuse existing audio abstractions after fit check |
| 4. Safety and parent boundary | Parent entry/exit, session reset, no uploads/chat/location/purchase routes | Navigation tests and data-flow review | No child identifier in slice analytics |
| 5. Performance and accessibility | Target-device frame time, memory, startup, reduced-motion, captions and touch-target results | Recorded device matrix and accessibility review | Agree budgets before implementation |
| 6. Release readiness | Curated content review, privacy/retention review, support/rollback plan | Signed review evidence and residual-risk acceptance | No claim of child approval without actual study |

## Backlog exclusions

Do not add free-roam networking, generated live dialogue, child voice or image capture, real-world map/location data, ads, purchases, social features, or an engine dependency until a separate approved scope, safety assessment, and architecture decision exist.
