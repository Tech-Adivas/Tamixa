import { ACTIVITY_TYPES, activityType, mazeProblems } from "./activity-registry";
import {
  changeActivityType,
  completionSegmentIdFor,
  emptyStoryActivity,
  readStoryActivity,
  retrySegmentIdFor,
  setStoryActivity,
  storyActivityProblems,
  type StoryActivityEdit,
  activityProblems,
  activitySegmentIdFor,
  nextFieldId,
  praiseSegmentIdFor,
  readActivity,
  readFormat,
  setActivity,
  setFormat,
  STORY_FORMAT_LEARN_WITH_TAMIXA,
  STORY_FORMAT_POV,
  type TeachActivity,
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
      expect(companions[0]).toMatchObject({
        id: "tamixa",
        name: "Tamixa",
        playable: false,
        // New stories get Tamixa's standard 2D pictures without typing URLs.
        imageUrl: "/api/v1/covers/interactive_images/tamixa/2d/avatar.png",
        popImageUrl: "/api/v1/covers/interactive_images/tamixa/2d/pop_waving.png",
      });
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

  describe("teaching activity (child fills grandpa's bank form)", () => {
    /** Monkey: scene 1 (grandpa at the bank, Tamixa's doubt) → continues to scene 2 (ending). */
    function bank() {
      const m = monkeyStory();
      let json = updateScene(m.json, m.s1, { question: "", choices: [] });
      json = removeScene(setSceneNext(json, m.s1, m.s2), m.s3);
      json = addCompanion(setDoubt(json, m.s1, { question: "How do we fill this form?", explanation: "Name, date and amount." }));
      return { ...m, json };
    }
    const form: TeachActivity = {
      handoff: "Now I understand! Can you teach grandpa?",
      title: "Withdrawal slip",
      fields: [
        { id: "f1", label: "Name", answer: "Ramasamy", hint: "Grandpa's name!" },
        { id: "f2", label: "Amount", answer: "₹500", hint: "" },
      ],
      distractors: ["₹5000", ""],
      praise: "You taught grandpa!",
    };

    it("stores the form as cards the app can check and reads it back as written", () => {
      const { json, s1 } = bank();
      const g = graphOf(setActivity(json, s1, form));
      const seg = (g.segments as Record<string, Record<string, unknown>>)[activitySegmentIdFor(s1)];
      expect(seg).toMatchObject({ kind: "activity", text: form.handoff, characterId: "monkey" });
      expect(seg.activity).toMatchObject({
        type: "fill_form",
        fields: [
          { id: "f1", label: "Name", answer: "card_f1", hint: "Grandpa's name!" },
          { id: "f2", label: "Amount", answer: "card_f2" },
        ],
        cards: [
          { id: "card_f1", label: "Ramasamy" },
          { id: "card_f2", label: "₹500" },
          { id: "wrong_1", label: "₹5000" },
        ],
        doneSegmentId: praiseSegmentIdFor(s1),
      });
      expect(readActivity(g, s1)).toEqual({ ...form, distractors: ["₹5000"] });
      expect(readScenes(g, "monkey").find((s) => s.id === s1)!.activitySegmentId).toBe(activitySegmentIdFor(s1));
      expect(characterProblems(g, readCharacters(g)[0])).toEqual([]);
      expect(hasLearningQuestions(g)).toBe(true); // the stars message applies
    });

    it("Tamixa speaks the handoff and the praise; the narrator keeps the explanation", () => {
      const { json, s1 } = bank();
      const g = graphOf(setActivity(json, s1, form));
      expect(companionSpokenSegmentIds(g).sort()).toEqual(
        [doubtSegmentIdFor(s1), activitySegmentIdFor(s1), praiseSegmentIdFor(s1)].sort()
      );
    });

    it("editing the doubt keeps the activity; changed handoff text clears its old audio", () => {
      const { json, s1 } = bank();
      const withAudio = graphOf(setActivity(json, s1, form));
      (withAudio.segments as Record<string, Record<string, unknown>>)[activitySegmentIdFor(s1)].audioUrl = "/a.mp3";
      let next = setDoubt(JSON.stringify(withAudio), s1, { question: "Changed?", explanation: "Yes." });
      expect(readActivity(graphOf(next), s1)?.fields).toHaveLength(2);
      next = setActivity(next, s1, { ...form });
      expect(readHelper(graphOf(next), activitySegmentIdFor(s1)).audioUrl).toBe("/a.mp3");
      next = setActivity(next, s1, { ...form, handoff: "Shall we teach grandpa?" });
      expect(readHelper(graphOf(next), activitySegmentIdFor(s1)).audioUrl).toBe("");
    });

    it("reports a box without a label or right card, and repeated card text", () => {
      const { json, s1 } = bank();
      const g = graphOf(
        setActivity(json, s1, { ...form, fields: [{ id: "f1", label: "", answer: "₹500", hint: "" }], distractors: ["₹500"] })
      );
      expect(characterProblems(g, readCharacters(g)[0])).toEqual(
        expect.arrayContaining([`${s1}: form box 1 needs a label`, `${s1}: two cards have the same text`])
      );
      expect(activityProblems(s1, { ...form, handoff: "", fields: [] })).toEqual([
        `${s1}: write Tamixa's "can you teach …?" line`,
        `${s1}: the activity needs at least one form box`,
      ]);
      expect(nextFieldId(form.fields)).toBe("f3");
    });

    it("removing the activity removes its segments; an ending keeps its activity (played before the stars)", () => {
      const { json, s1 } = bank();
      const withForm = setActivity(json, s1, form);
      const removed = setActivity(withForm, s1, null);
      const keys = Object.keys(graphOf(removed).segments as object);
      expect(keys).not.toContain(activitySegmentIdFor(s1));
      expect(keys).not.toContain(praiseSegmentIdFor(s1));
      expect(readActivity(graphOf(removed), s1)).toBeUndefined();
      expect(readActivity(graphOf(setSceneNext(withForm, s1, "")), s1)?.fields).toHaveLength(2);
    });
  });

  describe("story activities of any game type (activity registry)", () => {
    function story() {
      const m = monkeyStory();
      let json = updateScene(m.json, m.s1, { question: "", choices: [] });
      json = addCompanion(removeScene(setSceneNext(json, m.s1, m.s2), m.s3));
      return { ...m, json };
    }
    const hidden = (): StoryActivityEdit => ({
      ...emptyStoryActivity("hidden_object"),
      title: "Golden key",
      intro: "Can you find the golden key?",
      success: "You found it!",
      retry: "Not there, look again!",
      completion: "Now Alice can open the door.",
      imageUrl: "/img/room.jpg",
      config: { targets: [{ id: "key", label: "Key", x: 0.6, y: 0.7, r: 0.07 }], findAll: true },
    });

    it("stores the type, its settings and Tamixa's lines, and reads them back", () => {
      const { json, s1 } = story();
      const g = graphOf(setStoryActivity(json, s1, hidden()));
      const seg = (g.segments as Record<string, Record<string, unknown>>)[activitySegmentIdFor(s1)];
      expect(seg.activity).toMatchObject({ type: "hidden_object", imageUrl: "/img/room.jpg", config: { findAll: true } });
      expect(readStoryActivity(g, s1)).toMatchObject({ type: "hidden_object", intro: "Can you find the golden key?", retry: "Not there, look again!", completion: "Now Alice can open the door." });
      expect(characterProblems(g, readCharacters(g)[0])).toEqual([]);
      // Praise, retry and closing lines are spoken by Tamixa.
      expect(companionSpokenSegmentIds(g)).toEqual(expect.arrayContaining([retrySegmentIdFor(s1), completionSegmentIdFor(s1)]));
    });

    it("changing the type keeps Tamixa's lines, resets the settings and reports what is missing", () => {
      const { json, s1 } = story();
      const asMemory = changeActivityType(hidden(), "memory_game");
      expect(asMemory).toMatchObject({ type: "memory_game", intro: "Can you find the golden key?", config: { pairs: [] } });
      const g = graphOf(setStoryActivity(json, s1, asMemory));
      expect(characterProblems(g, readCharacters(g)[0])).toContain(`${s1}: use 2 to 8 pairs`);
      const ready = { ...asMemory, config: { pairs: [{ id: "hat", emoji: "🎩" }, { id: "cup", emoji: "☕" }] } };
      const g2 = graphOf(setStoryActivity(json, s1, ready));
      expect(characterProblems(g2, readCharacters(g2)[0])).toEqual([]);
      expect(readStoryActivity(g2, s1)?.type).toBe("memory_game");
    });

    it("every registered type has a label, defaults and checks", () => {
      expect(ACTIVITY_TYPES.map((t) => t.type).sort()).toEqual(
        ["calendar_date", "catalogue_search", "choice", "color_matching", "counting", "drag_and_drop", "fill_form", "floor_plan", "hidden_object", "jigsaw_puzzle", "logic_puzzle", "maze", "memory_game", "object_matching", "path_building", "shape_matching"],
      );
      expect(mazeProblems(["#####", "#S#G#", "#####"])).toEqual(["the goal can't be reached from the start"]);
      expect(mazeProblems(["#####", "#S.G#", "#####"])).toEqual([]);
      expect(activityType("color_matching")!.validate({ targetColor: "#E53935", palette: ["#FFFFFF", "#000000"], items: [{ id: "r" }] }, "")).toContain(
        "the colours to choose from must include the right colour",
      );
      expect(storyActivityProblems("s", { ...emptyStoryActivity("some_future_game") })).toEqual(['s: unknown activity type "some_future_game"']);
    });
  });

  it("story format: point of view by default, Learn with Tamixa when chosen", () => {
    const { json } = monkeyStory();
    expect(readFormat(graphOf(json))).toBe(STORY_FORMAT_POV);
    const learn = setFormat(json, STORY_FORMAT_LEARN_WITH_TAMIXA);
    expect(graphOf(learn).format).toBe("learn_with_tamixa");
    expect(readFormat(graphOf(learn))).toBe(STORY_FORMAT_LEARN_WITH_TAMIXA);
    // Back to point of view removes the field (older stories have none).
    expect(graphOf(setFormat(learn, STORY_FORMAT_POV)).format).toBeUndefined();
  });

  it("invalid JSON is reported and never overwritten", () => {
    expect(parseGraph("{ nope").ok).toBe(false);
    expect(setSummary("{ nope", "x")).toBe("{ nope");
  });
});
