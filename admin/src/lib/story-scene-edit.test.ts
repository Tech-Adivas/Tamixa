import { addSceneAfter, deleteScene, scenesInOrder, setSceneText } from "./story-scene-edit";

const graph = JSON.stringify({
  format: "learn_with_tamixa",
  startSegmentId: "k_scene_1",
  characters: [{ id: "kavin", startSegmentId: "k_scene_1" }],
  segments: {
    k_scene_3: { characterId: "kavin", text: "three", choices: [], ending: "done" },
    k_scene_1: { characterId: "kavin", text: "one", audioUrl: "a1.mp3", choices: [], nextSegmentId: "k_scene_2", activitySegmentId: "k_scene_1__activity" },
    "k_scene_1__activity": { kind: "activity", text: "play!", choices: [] },
    "k_scene_1__praise": { kind: "praise", text: "super", choices: [] },
    k_scene_2: { characterId: "kavin", text: "two", choices: [], nextSegmentId: "k_scene_3" },
  },
});

const segs = (raw: string) => JSON.parse(raw).segments as Record<string, Record<string, unknown>>;

describe("story scene edits", () => {
  it("lists scenes in playing order, skipping helper lines", () => {
    expect(scenesInOrder(graph)).toEqual(["k_scene_1", "k_scene_2", "k_scene_3"]);
  });

  it("drops the recording when the text changes, keeps it otherwise", () => {
    expect(segs(setSceneText(graph, "k_scene_1", "one")).k_scene_1.audioUrl).toBe("a1.mp3");
    const changed = segs(setSceneText(graph, "k_scene_1", "ONE"));
    expect(changed.k_scene_1.text).toBe("ONE");
    expect(changed.k_scene_1.audioUrl).toBeUndefined();
  });

  it("adds a scene in the chain and moves the ending to it", () => {
    const mid = addSceneAfter(graph, "k_scene_1", "new");
    expect(mid.id).toBe("k_scene_4");
    expect(scenesInOrder(mid.json)).toEqual(["k_scene_1", "k_scene_4", "k_scene_2", "k_scene_3"]);
    expect(segs(mid.json).k_scene_4.characterId).toBe("kavin");

    const last = addSceneAfter(graph, "k_scene_3", "after the end");
    const s = segs(last.json);
    expect(s.k_scene_3.ending).toBeUndefined();
    expect(s.k_scene_3.nextSegmentId).toBe(last.id);
    expect(s[last.id].ending).toBe("done");
  });

  it("deletes a scene, relinks the story and removes its activity lines", () => {
    const first = deleteScene(graph, "k_scene_1");
    const g = JSON.parse(first);
    expect(g.startSegmentId).toBe("k_scene_2");
    expect(g.characters[0].startSegmentId).toBe("k_scene_2");
    expect(Object.keys(g.segments)).toEqual(["k_scene_3", "k_scene_2"]);

    const lastOne = deleteScene(graph, "k_scene_3");
    expect(segs(lastOne).k_scene_2.nextSegmentId).toBeUndefined();
    expect(segs(lastOne).k_scene_2.ending).toBe("done");
  });

  it("never deletes the only scene", () => {
    const one = JSON.stringify({ segments: { a: { text: "x", choices: [] } } });
    expect(deleteScene(one, "a")).toBe(one);
  });
});
