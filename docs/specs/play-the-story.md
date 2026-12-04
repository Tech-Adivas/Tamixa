# Spec: Play the Story (multi-character, Rashomon-style)

Status: **Draft — awaiting approval** · Owner: Naveen V · Created: 2026-11-05

## 1. Goal

A new Categories tile, **Play the Story**. The child opens a story, sees 2–3 characters, taps one and
"becomes" that character. The narrator tells the story from that character's point of view, and at key
points the child decides what the character does. Decisions are **remembered**: they change later scenes
and the ending, and they **cross over** into other characters' stories. The same **key moments** (e.g.
"the broken pot") are seen differently by each character, as in the Rashomon effect.

There is no Tamixa companion in this format.

**Decisions are made inside the picture, like in a game.** The narration stops on a scene picture (for
example, three doors). There is no question, no answer buttons, no hint and no voice prompt. The child
understands the situation from the story and taps an object in the picture. The narration then continues
from the scene behind that object. If the child doesn't tap, nothing happens: the picture waits, with no
idle cue (decided 2026-11-05).

## 2. Scope decisions (from the product owner, 2026-11-05)

| Topic | Decision |
|-------|----------|
| Choices | Remembered facts that change later scenes and endings |
| Rashomon | Shared key moments, and choices that cross over between characters |
| Tile name | "Play the story" (Tamil label to confirm, see §9) |
| Authoring | AI-generated draft, then reviewed and edited in Admin |

## 3. Design: a new graph `format`, built on the POV engine

The feature reuses what already exists: `InteractiveStoryGraph`, the character picker (`StoryIntroScreen`),
`forCharacter`, the admin character editor, segment TTS, images and the publish checks. It is stored as
`format: "play_the_story"` in `library_stories.interactive_graph`. **No change to the story schema.**

### 3.1 Graph additions (all optional, so older graphs still parse)

```jsonc
{
  "format": "play_the_story",
  "facts":   [{ "id": "raja_hid_key", "label": "Raja hid the key" }],
  "moments": [{ "id": "broken_pot", "title": "The broken pot" }],
  "endings": [{ "id": "friends", "title": "Friends again" }],
  "characters": [{ "id": "raja", "name": "Raja", "startSegmentId": "raja_1",
                   "transformText": "You are Raja now…", "transformAudioUrl": "…" }],
  "segments": {
    "raja_3": {
      "characterId": "raja", "moment": "broken_pot", "text": "…",
      // Decision picture: shown when the narration stops. No question text is shown.
      "imageUrl": "/api/v1/covers/interactive_images/…/three_doors.jpg",
      "choices": [{ "id": "red_door", "label": "Red door",          // label is only for screen readers
                    "area": { "x": 0.08, "y": 0.30, "w": 0.22, "h": 0.55 },  // fractions of the picture
                    "nextSegmentId": "raja_4", "sets": { "raja_hid_key": true } }]
    },
    "priya_5": {
      "characterId": "priya", "moment": "broken_pot", "text": "…",
      // Scene that continues by itself: the first branch whose facts match wins; otherwise nextSegmentId.
      "branches": [{ "when": { "raja_hid_key": true }, "nextSegmentId": "priya_6_no_key" }],
      "nextSegmentId": "priya_6_key"
    },
    "priya_9": { "characterId": "priya", "ending": "friends", "text": "…" }
  }
}
```

- `choice.area`: where the object is in the decision picture, as fractions 0..1 of the picture's
  width and height. Tapping inside the area chooses it. The picture is drawn uncropped (fit), so the
  areas line up on every screen size.
- `choice.sets`: facts that become true or false when the choice is tapped.
- `choice.requires` (optional): the choice is shown only when these facts match.
- `segment.branches`: for scenes that continue by themselves, the next scene depends on the facts.
- `segment.moment`: marks a scene as one character's view of a shared moment.
- `segment.ending`: marks an ending scene.
- **Facts belong to the whole story, per child.** A fact set while playing Raja is seen when playing
  Priya. If the child plays Priya first, Raja's facts are not set yet and the default path plays.

## 4. Mobile (KMP / Compose)

1. **Tile.** `StoryCategory.PlayTheStory` is a full-width featured tile above the 3×2 grid, with a
   story count. Tapping it opens a filtered list (`format == play_the_story`).
2. **Intro and transformation.** Uses the existing character picker. After a tap, a transformation
   screen plays: a glow and morph into the character's picture, with the narrator saying `transformText`.
   Reduce-motion users get a crossfade instead. The character cards show endings already found.
3. **Player.** The existing interactive player plus:
   - a `PlayState` holding facts, current scene per character, endings found and moments seen;
   - choice filtering by `requires`, branch resolution, and applying `sets`;
   - **decision picture**: when the narration ends on a scene with choices, the player shows the picture
     full screen. Above it, a **thought bubble** with the character's picture shows their inner question in
     their own words (segment `thought`, e.g. "மழைமணியைத் தேடிச் செல்லலாமா?"; falls back to `question`).
     Each option gets a soft, pulsing glowing outline over its object, with its **label in words** inside
     (e.g. "குதிரையில் ஏறிப் பயணம் தொடங்கு"). Steady outline with reduce motion. Decided 2026-11-05,
     replacing the earlier "no words" idea: children need to know what each option is.
     **Option cards (preferred, 2026-11-05):** when every choice has its own `imageUrl`, the options are
     shown as cover-style picture cards (picture + label, softly glowing) under the thought bubble instead
     of tap areas. Admin generates them with `generate-images` `{"choiceImages": true}`; character
     portraits with `{"characterImages": true}`. The bubble shows the character's portrait.
     **Pause layout (2026-11-05):** the paused story stays visible behind a dim veil; the character appears
     in a thinking pose (`poses.thinking`, generated with `{"characterImages": true, "characterPose":
     "thinking"}`; falls back to the portrait) under a thought cloud, and the option cards pop out of them.
     A tap
     gives a short press ripple at the touch point, then plays the chosen scene;
   - the companion is never shown.
4. **Moments recap.** Nothing is shown during play. At the end of a run, a recap lists each shared
   moment with the characters' versions (seen / not seen yet). Tapping one plays that character.
5. **Ending card.** Shows the ending title, "Endings found 2/5" and buttons to play as another character
   or replay.
6. **Strings** in ta and en. Accessibility: content descriptions and 48dp touch targets.

### 4.1 "Play as me" (2026-11-05)

After a character is picked, the intro offers **"Play as <name>"** or **"📷 Play as me"**. "Play as me" means:
1. a grown-up check (multiplication), then a one-time consent (consent type `play_as_me_picture`, recorded
   with the upload or through `/consent`);
2. the system photo picker; any picture works (child, parent, pet, drawing);
3. `POST /api/v1/play-the-story/stories/{id}/characters/{characterId}/cartoon` (PARENT role, multipart
   `picture`, ≤ 8 MB, JPEG / PNG / WEBP / HEIC checked by magic bytes), about 30–60 s. Gemini draws the
   character's portrait and thinking pose to look like the picture, using `generateStoryScene` with
   reference images. The response is `{ portrait, thinking }` as data URLs.
   **Nothing is stored on the server**: not the picture, not the cartoons. No new table. Limited to
   10 per family per day (in memory).
4. a preview ("Now you are <name>!"), then Play. The transformation, the thought bubble and the thinking
   moment show the cartoon. Option and scene pictures stay as drawn.

The cartoons stay on the phone in memory (`PlayAsMeStore`), so they're gone after an app restart.
**Before release:** review the consent text and update the privacy policy, because the picture is sent
to Google's image AI.

### 4.2 Picture consistency (2026-11-05)

- Each character can have an `appearance` field: an English description of their look, such as age,
  hair, clothes or crown. Portraits are drawn from it; the short `about` is the fallback.
- **Generate portraits first.** Every later picture of a "Play the story" story (thinking poses, decision
  scenes, option cards) is sent to Gemini with the characters' stored portraits as **reference images**
  (`generateStoryScene`, up to 3, reduced to 512 px). The prompt says to draw each character exactly
  like their reference.
- Option prompts say to draw exactly what the option names (e.g. a horse, not another animal).
- Pictures are stored as **JPEG**, at most 1024 px (about 70–200 KB), instead of 1–1.5 MB PNGs:
  `interactive_images/{id}/{name}.jpg`. "Play as me" cartoons are returned as JPEG too.

## 5. Backend (Spring Boot)

1. **Saved play state.** New table, added in a migration, so nothing existing changes:
   `story_play_state(id, parent_id, child_id NULL, story_id, facts JSONB, character_progress JSONB,
   endings_found JSONB, moments_seen JSONB, updated_at)` with a unique key on (parent, child, story).
   ⚠️ Schema change: needs human approval.
2. **API.**
   - `GET /api/v1/play-state/{storyId}`
   - `PUT /api/v1/play-state/{storyId}`, with authorization limited to the parent's own children
   - `DELETE …` to start over
3. **Validation** (`PlayTheStoryGraphValidator`, run on save as a warning and at publish as a block):
   - 2–3 playable characters and no companion;
   - every scene and branch target exists;
   - every character's path can reach an `ending`;
   - every fact used in `sets`, `when` or `requires` is defined;
   - each moment appears for at least 2 characters;
   - language check (existing `interactiveGraphLanguageProblem`).
   The existing theme rule ("Learn · Simulator") is relaxed for this format.
4. **AI draft:** `POST /api/v1/admin/stories/{id}/play-the-story/generate`
   - Input: a premise (one or two lines), number of characters (2–3), age band, language.
   - Step 1, **plan** (strict JSON): characters, moments, facts, endings, and each character's scene
     outline with choices (`sets`) and branches. The validator runs after this step, with one retry.
   - Each decision point is written as **objects in the scene** (e.g. "three doors: red, blue, wooden"),
     not as a question. The narration before it must make the situation clear without asking anything.
     The image prompt for that scene asks for those objects, clearly separated, so the editor can
     place the tap areas.
   - Step 2, **narration**: reuse `writeSegmentNarrations`, giving each scene its character's point of view.
   - Step 3, **safety**: all generated text goes through `StorySafetyMiddleware.isGeneratedContentChildSafe`
     and story moderation (the current interactive flow has no moderation check). Unsafe drafts are
     rejected with a reason.
   - The endpoint returns the draft graph and does not save it. The editor reviews it and saves.
   - It uses the existing `NarrationLLMPort`, so no provider or model changes. It logs metrics
     (`ApplicationMetrics`) without logging prompt content.
   - Cost: about 1 plan call plus about 15–25 scene calls per story.

## 6. Admin (Next.js)

**Built 2026-11-05** (`components/play-the-story-editor.tsx`, `lib/play-the-story.ts`, shown under the Characters
editor when the format is "Play the story"):
- **AI draft from an idea:** `POST /api/v1/admin/stories/{id}/play-the-story/draft` with
  `{ idea, characterCount 2-3, decisionsPerCharacter 1-3, age, language }`, handled by `PlayTheStoryDraftService`.
  It writes a strict-JSON plan with one corrective retry, then each scene's narration (4 at a time). Everything
  goes through story moderation and the child-safety blocklist. The draft is returned unsaved for review.
- Per character: appearance (English), transformation line, portrait and thinking previews.
- Facts, shared moments and endings lists. Removing one also removes every place it's used.
- Per scene: the moment and ending selects. Per decision: the thought bubble, a small preview of the app's
  decision screen, and per option its picture plus "remembers" / "only if" for each fact.
- Picture buttons: 1. portraits, 2. thinking poses, 3. decision scenes, 4. option pictures, plus per decision.
  They draw from the **saved** story, and only the new picture URLs are merged into the editor.
- A "Still to do" list (problems), so the editor knows when the story is ready.
- The existing Characters editor now keeps fields it doesn't know (appearance, poses, option pictures, facts)
  when it saves.

Original plan:

- "Show in the app under" gets a third option, **Play the story**.
- **Generate draft** form: premise, characters, age band. It fills the editor and the editor still saves.
- The editor gains:
  - Facts, Moments and Endings lists;
  - per choice: "Remembers…" (fact toggles) and an optional "Only if…";
  - per scene: a Moment dropdown, an Ending dropdown and a branches editor;
  - **tap-area tool**: on a decision scene's picture, the editor drags a box over each object and links
    it to a choice. A problem badge appears while a choice has no area;
  - per character: the transformation line.
- A **Moments view** shows each moment's scenes side by side, one column per character, so the editor
  can check that the versions differ.
- Validator problems are shown as badges, like `characterProblems` today.
- Audio and images use the existing "Generate all segment audio" and image buttons. Transformation lines
  are added to the narrator batch.

## 7. Delivery in phases (one PR each)

| # | Phase | Contents | Gate |
|---|-------|----------|------|
| 1 | Mobile playback | Graph model, `PlayState` kept in memory, tile and list, transformation, facts and branches, moment chip, ending card. Tested with a hand-written sample story saved through Admin JSON. | Review in the emulator |
| 2 | Saved progress | Migration, play-state API and tests; mobile saves and resumes per character | **Schema approval** |
| 3 | Admin editor | Format option, facts, moments, endings and branches editing, Moments view, validator | Review |
| 4 | AI draft | Generate endpoint, prompts, validator retry, safety checks, admin form | **Prompt and cost review** |

## 8. Tests

- Mobile unit tests (`androidUnitTest`):
  - branch resolution, `requires` filtering, `sets`;
  - facts crossing between characters;
  - endings found;
  - parsing older graphs without the new fields.
- Backend:
  - validator cases;
  - play-state service and controller tests (including authorization: another parent's child gets 403/404);
  - generator tests with a fake `NarrationLLMPort`.
- Admin: pure-function tests next to `interactive-characters.test.ts`.

## 9. Open questions

0. ~~Idle behavior at a decision picture~~. Decided: nothing happens.

1. Tamil tile label. "கதையோடு விளையாடு" is already used for the POV list. Proposed: **"கதையாக மாறு"**.
2. When a child replays a character, keep the facts or reset them? Proposed: keep them, with a "Start
   fresh" button on the intro.
3. Can a child switch character in the middle of a moment, or only between runs? Proposed: only between
   runs, which keeps it simple for young children.

## 10. Rollback

- Mobile: the tile is hidden behind a feature flag in `InteractiveFeatures`.
- Backend: the new table and endpoints are additive. Stories using this format can be unpublished.
- No existing data changes.
