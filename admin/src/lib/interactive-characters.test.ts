import {
  addCharacter,
  addCompanion,
  addScene,
  companionSpokenSegmentIds,
  doubtSegmentIdFor,
  hintSegmentIdFor,
  readCompanion,
  setDoubt,
  setHint,
  setSceneNext,
  characterProblems,
  hasLearningQuestions,
  isLearningQuestion,
  learnSegmentIdFor,
  nextChoiceId,
  parseGraph,
  readCharacters,
  readHelper,
  readRewardMessage,
  readScenes,
  readSummary,
  removeCharacter,
  removeScene,
  replySegmentIdFor,
  setChoiceCorrect,
  setChoiceReply,
  setLearn,
  setRewardMessage,
  setSummary,
  updateCharacter,
  updateScene,
} from "./interactive-characters";

const graphOf = (json: string) => {
  const p = parseGraph(json);
  if (!p.ok) throw new Error(p.error);
  return p.graph;
};

/** Monkey: scene 1 asks a question → scene 2 or scene 3 (both endings). */
function monkeyStory(): { json: string; s1: string; s2: string; s3: string } {
  const created = addCharacter("", "Monkey");
  const characterId = created.characterId;
  let json = created.json;
  const s1 = readScenes(graphOf(json), characterId)[0].id;
  const a = addScene(json, characterId);
  const b = addScene(a.json, characterId);
  json = b.json;
  json = updateScene(json, s1, {
    text: "You are a little monkey.",
    question: "The crocodile offers a ride. What do you do?",
    choices: [
      { id: "c1", label: "Climb on", nextSegmentId: a.sceneId },
      { id: "c2", label: "Think first", nextSegmentId: b.sceneId },
    ],
  });
  json = updateScene(json, a.sceneId, { text: "Oh no! You remember the trick." });
  json = updateScene(json, b.sceneId, { text: "You stay safe on the tree." });
  return { json, s1, s2: a.sceneId, s3: b.sceneId };
}

describe("interactive characters", () => {
  it("adds a character with its own starting scene and makes it the default start", () => {
    const { json, characterId } = addCharacter("", "Little Monkey");
    const g = graphOf(json);
    const [c] = readCharacters(g);
    expect(characterId).toBe("little_monkey");
    expect(c).toMatchObject({ id: "little_monkey", name: "Little Monkey", startSegmentId: "little_monkey_scene_1" });
    expect(g.startSegmentId).toBe("little_monkey_scene_1");
    expect(readScenes(g, "little_monkey")).toHaveLength(1);
  });

  it("gives Tamil-named characters unique ids", () => {
    const first = addCharacter("", "குரங்கு");
    const second = addCharacter(first.json, "முதலை");
    expect(readCharacters(graphOf(second.json)).map((c) => c.id)).toEqual(["character_1", "character_2"]);
  });

  it("keeps each character's scenes separate and the first character as default start", () => {
    const m = monkeyStory();
    const { json, characterId: croc } = addCharacter(m.json, "Crocodile");
    const g = graphOf(json);
    expect(readScenes(g, "monkey")).toHaveLength(3);
    expect(readScenes(g, croc)).toHaveLength(1);
    expect(g.startSegmentId).toBe(m.s1);
  });

  it("keeps segments of older stories (no characterId) untouched", () => {
    const old = JSON.stringify({ startSegmentId: "hook", segments: { hook: { audioUrl: "a.mp3", text: "Hi", choices: [] } } });
    const { json } = addCharacter(old, "Monkey");
    const g = graphOf(json);
    expect(g.startSegmentId).toBe("hook");
    expect((g.segments as Record<string, unknown>).hook).toEqual({ audioUrl: "a.mp3", text: "Hi", choices: [] });
  });

  it("a complete character story has no problems", () => {
    const m = monkeyStory();
    const g = graphOf(m.json);
    expect(characterProblems(g, readCharacters(g)[0])).toEqual([]);
  });

  it("reports missing question, a single choice, empty narration and unreachable scenes", () => {
    const m = monkeyStory();
    let json = updateScene(m.json, m.s1, { question: "", choices: [{ id: "c1", label: "Climb on", nextSegmentId: m.s2 }] });
    json = updateScene(json, m.s2, { text: "" });
    const g = graphOf(json);
    const problems = characterProblems(g, readCharacters(g)[0]);
    expect(problems).toEqual(
      expect.arrayContaining([
        `${m.s1}: add the question the child answers`,
        `${m.s1}: a question needs at least 2 choices`,
        `${m.s2}: narration is empty`,
        `${m.s3}: no choice leads to this scene`,
      ])
    );
  });

  it("reports a story with no ending and loops that never end", () => {
    const m = monkeyStory();
    // Scene 2 now loops back to scene 1, scene 3 still ends: the loop path can still end, so only ask for an ending
    // when nothing ends.
    let json = updateScene(m.json, m.s2, { choices: [{ id: "c1", label: "Again", nextSegmentId: m.s1 }, { id: "c2", label: "Again 2", nextSegmentId: m.s1 }] });
    json = updateScene(json, m.s3, { choices: [{ id: "c1", label: "Back", nextSegmentId: m.s1 }, { id: "c2", label: "Back 2", nextSegmentId: m.s2 }] });
    json = updateScene(json, m.s1, { question: "Q?" });
    const g = graphOf(json);
    expect(characterProblems(g, readCharacters(g)[0])).toContain("Monkey: the story needs at least one ending (a scene with no choices)");
  });

  it("changing narration clears its audio, other edits keep it", () => {
    const m = monkeyStory();
    const withAudio = JSON.stringify({
      ...graphOf(m.json),
      segments: { ...(graphOf(m.json).segments as object), [m.s2]: { ...(graphOf(m.json).segments as Record<string, object>)[m.s2], audioUrl: "x.mp3", imageUrl: "pic.png" } },
    });
    const sameText = updateScene(withAudio, m.s2, { question: "" });
    expect((graphOf(sameText).segments as Record<string, Record<string, unknown>>)[m.s2]).toMatchObject({ audioUrl: "x.mp3", imageUrl: "pic.png" });
    const newText = updateScene(withAudio, m.s2, { text: "A different line." });
    expect((graphOf(newText).segments as Record<string, Record<string, unknown>>)[m.s2]).toMatchObject({ audioUrl: "", imageUrl: "pic.png" });
  });

  it("removing a scene drops choices leading to it and moves the start when needed", () => {
    const m = monkeyStory();
    let g = graphOf(removeScene(m.json, m.s2));
    expect(readScenes(g, "monkey").find((s) => s.id === m.s1)!.choices.map((c) => c.nextSegmentId)).toEqual([m.s3]);
    g = graphOf(removeScene(m.json, m.s1));
    expect(readCharacters(g)[0].startSegmentId).toBe(m.s2);
    expect(g.startSegmentId).toBe(m.s2);
  });

  it("removing a character removes its scenes and moves the default start to the next character", () => {
    const m = monkeyStory();
    const croc = addCharacter(m.json, "Crocodile");
    const g = graphOf(removeCharacter(croc.json, "monkey"));
    expect(readCharacters(g).map((c) => c.id)).toEqual(["crocodile"]);
    expect(Object.keys(g.segments as object)).toEqual(["crocodile_scene_1"]);
    expect(g.startSegmentId).toBe("crocodile_scene_1");
  });

  it("summary and character details round-trip", () => {
    const m = monkeyStory();
    let json = setSummary(m.json, "Friends by the river.");
    json = updateCharacter(json, "monkey", { name: "குரங்கு", about: "Clever monkey", imageUrl: "/img/m.png" });
    const g = graphOf(json);
    expect(readSummary(g)).toBe("Friends by the river.");
    expect(readCharacters(g)[0]).toMatchObject({ name: "குரங்கு", about: "Clever monkey", imageUrl: "/img/m.png" });
    expect(readSummary(graphOf(setSummary(json, "  ")))).toBe("");
  });

  it("choice ids are unique within a scene", () => {
    expect(nextChoiceId([{ id: "c1", label: "", nextSegmentId: "" }, { id: "c3", label: "", nextSegmentId: "" }])).toBe("c2");
  });

  describe("learning questions (alien asks, child answers)", () => {
    /** Scene 1 asks "What is a traffic signal?" with A (right) → scene 2 and B (wrong). */
    function learningStory() {
      const m = monkeyStory();
      let json = updateScene(m.json, m.s1, {
        question: "What is a traffic signal?",
        choices: [
          { id: "c1", label: "Lights that tell cars to stop", nextSegmentId: m.s2 },
          { id: "c2", label: "A street lamp", nextSegmentId: "" },
        ],
      });
      json = removeScene(json, m.s3);
      json = setChoiceCorrect(json, m.s1, "c1", true);
      return { ...m, json };
    }

    it("marking the right answer makes the others wrong and the scene a learning question", () => {
      const { json, s1 } = learningStory();
      const scene = readScenes(graphOf(json), "monkey").find((s) => s.id === s1)!;
      expect(scene.choices.map((c) => c.correct)).toEqual([true, false]);
      expect(isLearningQuestion(scene)).toBe(true);
      expect(hasLearningQuestions(graphOf(json))).toBe(true);
      // Unmarking the only right answer turns it back into an ordinary story choice.
      const plain = readScenes(graphOf(setChoiceCorrect(json, s1, "c1", false)), "monkey").find((s) => s.id === s1)!;
      expect(plain.choices.map((c) => c.correct)).toEqual([undefined, undefined]);
    });

    it("explanation and replies are helper segments, not scenes, and get audio like scenes", () => {
      const story = learningStory();
      const s1 = story.s1;
      let json = story.json;
      json = setLearn(json, s1, { text: "Red means stop.", imageUrl: "/img/signal.png", answerPrompt: "Tell the alien!" });
      json = setChoiceReply(json, s1, "c1", "Wow, now I know!");
      json = setChoiceReply(json, s1, "c2", "Not quite — red means stop.");
      const g = graphOf(json);
      const segs = g.segments as Record<string, Record<string, unknown>>;
      expect(segs[learnSegmentIdFor(s1)]).toMatchObject({ kind: "learn", characterId: "monkey", text: "Red means stop.", imageUrl: "/img/signal.png", audioUrl: "" });
      expect(segs[replySegmentIdFor(s1, "c2")]).toMatchObject({ kind: "reply", text: "Not quite — red means stop." });
      const scene = readScenes(g, "monkey").find((s) => s.id === s1)!;
      expect(scene.learnSegmentId).toBe(learnSegmentIdFor(s1));
      expect(scene.answerPrompt).toBe("Tell the alien!");
      expect(scene.choices[1].replySegmentId).toBe(replySegmentIdFor(s1, "c2"));
      expect(readScenes(g, "monkey").map((s) => s.id)).not.toContain(learnSegmentIdFor(s1)); // not a scene
      expect(readHelper(g, scene.learnSegmentId).text).toBe("Red means stop.");
    });

    it("a complete learning question has no problems; wrong answers need no next scene but need a reply", () => {
      const story = learningStory();
      const s1 = story.s1;
      let json = story.json;
      let g = graphOf(json);
      expect(characterProblems(g, readCharacters(g)[0])).toEqual([
        `${s1}: write the character's reply to answer 1`,
        `${s1}: write the character's reply to answer 2`,
      ]);
      json = setChoiceReply(json, s1, "c1", "Yes!");
      json = setChoiceReply(json, s1, "c2", "Not quite.");
      g = graphOf(json);
      expect(characterProblems(g, readCharacters(g)[0])).toEqual([]);
    });

    it("the right answer must still lead to a scene", () => {
      const story = learningStory();
      const s1 = story.s1;
      let json = story.json;
      json = setChoiceReply(setChoiceReply(json, s1, "c1", "Yes!"), s1, "c2", "No.");
      const scene = readScenes(graphOf(json), "monkey").find((s) => s.id === s1)!;
      json = updateScene(json, s1, { choices: scene.choices.map((c) => (c.id === "c1" ? { ...c, nextSegmentId: "" } : c)) });
      const g = graphOf(json);
      expect(characterProblems(g, readCharacters(g)[0])).toContain(`${s1}: choice 1 must lead to a scene`);
    });

    it("changing the explanation clears its audio; removing an answer or the scene removes its helpers", () => {
      const story = learningStory();
      const s1 = story.s1;
      let json = story.json;
      json = setLearn(json, s1, { text: "Red means stop.", imageUrl: "", answerPrompt: "" });
      json = setChoiceReply(json, s1, "c2", "Not quite.");
      const withAudio = graphOf(json);
      (withAudio.segments as Record<string, Record<string, unknown>>)[learnSegmentIdFor(s1)].audioUrl = "learn.mp3";
      json = JSON.stringify(withAudio);
      expect(readHelper(graphOf(setLearn(json, s1, { text: "Red means stop.", imageUrl: "", answerPrompt: "Go!" })), learnSegmentIdFor(s1)).audioUrl).toBe("learn.mp3");
      expect(readHelper(graphOf(setLearn(json, s1, { text: "Green means go.", imageUrl: "", answerPrompt: "" })), learnSegmentIdFor(s1)).audioUrl).toBe("");

      const scene = readScenes(graphOf(json), "monkey").find((s) => s.id === s1)!;
      const withoutB = updateScene(json, s1, { choices: scene.choices.filter((c) => c.id !== "c2") });
      expect(Object.keys(graphOf(withoutB).segments as object)).not.toContain(replySegmentIdFor(s1, "c2"));
      const withoutScene = removeScene(json, s1);
      expect(Object.keys(graphOf(withoutScene).segments as object).some((k) => k.startsWith(`${s1}__`))).toBe(false);
    });

    it("reward message round-trips and empty removes it", () => {
      const { json } = learningStory();
      const withReward = setRewardMessage(json, "You taught the alien {count} things!");
      expect(readRewardMessage(graphOf(withReward))).toBe("You taught the alien {count} things!");
      expect(graphOf(setRewardMessage(withReward, " ")).reward).toBeUndefined();
    });
  });

  describe("a character the child talks to (alien asks the questions)", () => {
    function withAlien() {
      const m = monkeyStory();
      const alien = addCharacter(m.json, "Alien");
      let json = updateCharacter(alien.json, alien.characterId, { name: "ஏலியன்", playable: false });
      json = updateScene(json, m.s1, { askedBy: alien.characterId });
      return { ...m, json, alienId: alien.characterId };
    }

    it("is stored as not playable, asks scene questions, and is never the default start", () => {
      const { json, s1, alienId } = withAlien();
      const g = graphOf(json);
      const alien = readCharacters(g).find((c) => c.id === alienId)!;
      expect(alien.playable).toBe(false);
      expect((g.characters as Record<string, unknown>[]).find((c) => c.id === alienId)).toMatchObject({ playable: false });
      expect((g.characters as Record<string, unknown>[]).find((c) => c.id === "monkey")).not.toHaveProperty("playable");
      expect(readScenes(g, "monkey").find((s) => s.id === s1)!.askedBy).toBe(alienId);
      expect(g.startSegmentId).toBe(s1); // the monkey, not the alien
      expect(characterProblems(g, alien)).toEqual([]); // needs no story of its own
    });

    it("removing the alien clears 'asked by' on its questions", () => {
      const { json, s1, alienId } = withAlien();
      const g = graphOf(removeCharacter(json, alienId));
      expect(readScenes(g, "monkey").find((s) => s.id === s1)!.askedBy).toBe("");
    });
  });

  describe("Tamixa companion, scenes that continue, doubts, hints and danger scenes", () => {
    /** Monkey: scene 1 (narration) → continues to scene 2 (question) → scene 3 (ending). */
    function flow() {
      const m = monkeyStory();
      let json = updateScene(m.json, m.s1, { question: "", choices: [] });
      json = setSceneNext(json, m.s1, m.s2);
      json = updateScene(json, m.s2, {
        question: "Shall we press the link?",
        choices: [
          { id: "c1", label: "Press it", nextSegmentId: "" },
          { id: "c2", label: "Ask Dad", nextSegmentId: m.s3 },
          { id: "c3", label: "Call the number", nextSegmentId: "" },
        ],
      });
      json = setChoiceCorrect(json, m.s2, "c2", true);
      json = setChoiceReply(json, m.s2, "c1", "Oh no! The money is gone.", "/img/danger.png");
      json = setChoiceReply(json, m.s2, "c2", "Well done!");
      json = setChoiceReply(json, m.s2, "c3", "Oh no! It was a trick.");
      return { ...m, json };
    }

    it("adds Tamixa once, as a companion who is never played and has no scenes", () => {
      const json = addCompanion(addCompanion(flow().json));
      const g = graphOf(json);
      const companions = readCharacters(g).filter((c) => c.companion);
      expect(companions).toHaveLength(1);
      expect(companions[0]).toMatchObject({ id: "tamixa", name: "Tamixa", playable: false });
      expect(readCompanion(g)?.id).toBe("tamixa");
      expect(readScenes(g, "tamixa")).toEqual([]);
      const tamixaVoice = graphOf(updateCharacter(json, "tamixa", { voiceProfile: "neural:ta-IN-child" }));
      expect(readCompanion(tamixaVoice)?.voiceProfile).toBe("neural:ta-IN-child");
    });

    it("a scene without choices continues by itself and the story is complete", () => {
      const { json, s1, s2 } = flow();
      const g = graphOf(json);
      expect(readScenes(g, "monkey").find((s) => s.id === s1)!.nextSegmentId).toBe(s2);
      expect(characterProblems(g, readCharacters(g)[0])).toEqual([]);
    });

    it("Tamixa's doubt needs her line, the narrator's explanation and Tamixa herself", () => {
      const { json, s1 } = flow();
      let withDoubt = setDoubt(json, s1, { question: "What is TANGEDCO?", explanation: "" });
      let g = graphOf(withDoubt);
      expect(characterProblems(g, readCharacters(g)[0])).toEqual(
        expect.arrayContaining([
          `${s1}: write the narrator's explanation of Tamixa's doubt`,
          `${s1}: add Tamixa (companion) so she can ask her doubt`,
        ])
      );
      withDoubt = addCompanion(setDoubt(withDoubt, s1, { question: "What is TANGEDCO?", explanation: "It is the electricity board." }));
      g = graphOf(withDoubt);
      expect(characterProblems(g, readCharacters(g)[0])).toEqual([]);
      const scene = readScenes(g, "monkey").find((s) => s.id === s1)!;
      expect(readHelper(g, scene.doubtSegmentId)).toMatchObject({ text: "What is TANGEDCO?" });
      expect(readHelper(g, scene.explainSegmentId)).toMatchObject({ text: "It is the electricity board." });
      // Tamixa's lines are voiced with her voice; the explanation with the narrator's.
      expect(companionSpokenSegmentIds(g)).toEqual([doubtSegmentIdFor(s1)]);
      // Clearing both parts removes the doubt; making the scene an ending removes it too.
      expect(readScenes(graphOf(setDoubt(withDoubt, s1, { question: "", explanation: "" })), "monkey").find((s) => s.id === s1)!.doubtSegmentId).toBeUndefined();
      const ended = graphOf(setSceneNext(withDoubt, s1, ""));
      expect(Object.keys(ended.segments as object)).not.toContain(doubtSegmentIdFor(s1));
    });

    it("danger scene has a picture, the hint is spoken by Tamixa, only one answer may be correct", () => {
      const { json, s2 } = flow();
      let g = graphOf(setHint(json, s2, "What if we ask Dad?"));
      const scene = readScenes(g, "monkey").find((s) => s.id === s2)!;
      expect(readHelper(g, scene.choices[0].replySegmentId)).toMatchObject({ text: "Oh no! The money is gone.", imageUrl: "/img/danger.png" });
      expect(readHelper(g, scene.hintSegmentId).text).toBe("What if we ask Dad?");
      expect(companionSpokenSegmentIds(g)).toEqual([hintSegmentIdFor(s2)]);
      g = graphOf(setChoiceCorrect(json, s2, "c1", true));
      expect(characterProblems(g, readCharacters(g)[0])).toContain(`${s2}: mark only one answer as correct`);
    });

    it("removing the next scene makes the scene an ending", () => {
      const { json, s1, s2 } = flow();
      const g = graphOf(removeScene(json, s2));
      expect(readScenes(g, "monkey").find((s) => s.id === s1)!.nextSegmentId).toBe("");
    });
  });

  it("invalid JSON is reported and never overwritten", () => {
    expect(parseGraph("{ nope").ok).toBe(false);
    expect(setSummary("{ nope", "x")).toBe("{ nope");
  });
});
