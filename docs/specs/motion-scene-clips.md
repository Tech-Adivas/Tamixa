# Motion scene clips (pilot)

**Status:** Pilot — story 78 (Keechu path) · **Owner:** Naveen · **Date:** 2026-11-14

## Goal

Story narration shows moving pictures instead of only stills: each picture-book picture of a scene can carry a short
AI video clip made **from that picture** (image-to-video), so characters and art stay exactly as approved.

## Design

| Part | Change |
|------|--------|
| Graph data | `segments.{id}.pictures[n].videoUrl` (optional) next to `imageUrl` / `at`. |
| Generation | `POST /api/v1/admin/stories/{id}/interactive-segments/generate-clips` `{segmentIds, maxClips, overwrite}` → for each picture without a clip: read the stored picture, Veo image-to-video (8 s, 720p, no audio), store MP4 as `interactive_images/{storyId}/{segment}__pic_{n}_clip_{random}.mp4`, write `videoUrl`. One clip at a time (Vertex 429s on parallel calls). |
| Provider | Existing `VeoLiteCoverVideoClient`, now also Vertex (`api-url-style: vertex`) and a second port `SceneClipGenerationPort`. |
| Framing | Square pictures are placed (not cropped) in the middle of a 16:9 frame over a blurred copy; the app's square player crops the video back to the square, so the whole picture stays visible. |
| App | Picture with `videoUrl` plays the clip (looping, muted) over its still picture; stills keep the crossfade. Reduced motion → still only. |
| Switches | `app.scene-clips.enabled` (`SCENE_CLIPS_ENABLED`) turns clips on. **Cover animation stays off** unless `COVER_ANIMATION_VEO_ENABLED=true` — enabling clips never starts paid Veo cover videos. |

## Cost / limits

- Veo is billed per second of generated video: one 8 s clip per picture. Pilot = 3–4 clips.
- Synchronous request (~1–3 min per clip); `maxClips` caps one request (default 4, max 8).

## Rollout / rollback

- Pilot on story 78 only; the user judges clips in the app before wider use.
- Rollback: remove `videoUrl` from pictures (the app falls back to stills) or set `SCENE_CLIPS_ENABLED=false`.

## Open questions

- Clip shorter than the picture's narration → loops. If the loop seam is visible, try "end on the first pose" prompting or a freeze on the last frame.
- Async job + admin UI button after the pilot.
