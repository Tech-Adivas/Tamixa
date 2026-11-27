# Interactive stories: activities (games) and the Tamixa companion

Status: implemented (2026-11). Owners: mobile + admin + backend. Review: when a new activity type is added.

## Model

An interactive story is ordinary library-story data: the story's **scene map** (`library_stories.interactive_graph`,
JSON) holds narration segments ("scenes") linked in order or by answers. There is no story-specific code — Alice,
the bank story and every future story are just data played by the same engine.

```
scene (narration + audio + timed pictures)
  └─ activitySegmentId → activity segment (kind "activity")
        text / audioUrl = Tamixa's introduction (her voice)
        activity = { type, config, title, instructions, startLabel, required, maxTries, imageUrl, showTamixa,
                     doneSegmentId (praise), retrySegmentId (encouragement), completionSegmentId (closing line) }
```

Player flow for every activity: the scene's narration ends → (optional Tamixa doubt + narrator explanation) → the
narration pauses → Tamixa introduces the challenge → the child starts the game → wrong tries bring Tamixa's
encouragement (optional activities show *skip* after `maxTries`) → solved → praise (+ closing line) → the next scene
plays. An activity may also follow the **last** scene; it runs before the stars.

Progress (`story_playback_position`, V103): the scene to resume at, finished activities and completion are saved on
every scene change, answer, finished activity and at the end. Reopening resumes at the saved scene and does not
replay finished activities; a finished story starts over.

## Activity types

| type | settings (`config`) | picture |
|---|---|---|
| `fill_form` | `fields` / `cards` on the activity itself (boxes ↔ right cards) | – |
| `hidden_object` | `targets[{id,label,x,y,r}]` (fractions of the picture), `findAll`, `imageAspect` | required |
| `drag_and_drop`, `path_building`, `shape_matching`, `logic_puzzle`, `object_matching` | `pieces[{id,label,emoji,shape,color,imageUrl}]`, `slots[{id,label,emoji,shape,accepts[],given,x,y}]`, `columns`, `reusablePieces` | path/shape: optional |
| `maze` | `rows` (`#` wall, `.` path, `S` start, `G` goal), `player`, `goal` | – |
| `color_matching` | `targetColor`, `palette[]`, `items[{id,shape,x,y,size}]`, `startColor` | optional |
| `jigsaw_puzzle` | `rows`, `cols` (2–5), `imageAspect` | required |
| `memory_game` | `pairs[{id,emoji,label,imageUrl}]` (2–8) | – |
| `choice` | `question`, `options[{id,label,emoji,imageUrl,correct}]` | optional |
| `counting` | `emoji`, `count` (1–20), `question`, `options[]` | – |
| `catalogue_search` | `question`, `placeholder`, `suggestions[]`, `records[{id,title,author,callNumber,shelf,status,keywords[],correct}]`, `emptyText`, `noMatchText`, `hint` — a working search box: every typed word (2+ letters) must appear in a record's title/author/number/shelf/keywords | – |
| `floor_plan` | `question`, `zones[{id,label,emoji,x,y,w,h,color}]` (fractions 0–1), `answerId`, `walkerEmoji`, `startX`, `startY`, `aspect`, `hint` — tap the right area; the walker moves there | – |
| `calendar_date` | `question`, `year`, `month`, `monthLabel`, `markedDay`, `markedEmoji`, `answerDay`, `explanation`, `weekdays[7]` (from Sunday), `hint` — the story's fixed dates, never the phone's | – |

`catalogue_search`, `floor_plan` and `calendar_date` show their `hint` after 2 wrong tries (first used by story 79, "நூலகத்தில் ஒரு சாகசம்").

Shapes the games draw: star, moon, heart, circle, square, triangle, diamond, rose.

An activity whose settings are incomplete is **skipped by the app**, **flagged in Admin**, and **blocks publishing**
(backend `InteractiveActivityValidator`).

## Authoring (Admin, no code)

Story editor → *Characters (point of view)* → a scene without a question → **Activity after this scene**:
choose the game type, write Tamixa's lines, set required / tries before skip, the picture, and the game settings.
Changing the type keeps Tamixa's lines and starts the settings from the new type's defaults; the checks list what is
missing. **Save as template / Use a template** (Activity Library, `activity_templates`) reuses an activity in any story.
Generate the lines' audio in the segment studio (Tamixa's lines use her voice when the companion has one).

## Adding a new game type (developers)

1. **App** — implement `ActivityGame` (`mobile/.../ui/edu/activity/`): `type`, `isPlayable(activity)` (settings check),
   `defaultInstruction()`, `Play(activity, apiBaseUrl, callbacks)` calling `callbacks.onWrongTry()` per wrong try and
   `callbacks.onSolved(null)` once. Keep its rules in a plain state class with unit tests. Register it in
   `ActivityRegistry`. The story player needs no change.
2. **Admin** — add one entry to `admin/src/lib/activity-registry.ts` (label, fields, defaults, `validate`). The editor's
   form is generated from it.
3. **Backend** — add the type and its checks to `InteractiveActivityValidator` (publish check).

Older app versions skip types they don't know, so a story using a new type still plays (without that game).
