/**
 * Tutorial player state (mobile `TutorialState`). The child sets the pace: only [iDidIt] moves forward. Media events
 * and replays never change the step — there is deliberately no timer-driven advance.
 */
export interface TutorialState {
  stepCount: number;
  currentStep: number;
  /** Bumped by "Show Me Again" to restart the animation from the beginning. */
  replayToken: number;
  paused: boolean;
  finished: boolean;
}

export const Tutorial = {
  create(stepCount: number, currentStep = 0): TutorialState {
    if (stepCount <= 0) throw new Error("An activity needs at least one step");
    return { stepCount, currentStep, replayToken: 0, paused: false, finished: false };
  },
  resume(stepCount: number, savedStep: number): TutorialState {
    return Tutorial.create(stepCount, Math.min(Math.max(savedStep, 0), stepCount - 1));
  },
  stepNumber: (s: TutorialState) => s.currentStep + 1,
  isFirst: (s: TutorialState) => s.currentStep === 0,
  isLast: (s: TutorialState) => s.currentStep === s.stepCount - 1,
  /** Progress bar fill: the step on screen counts as reached. */
  progress: (s: TutorialState) => (s.currentStep + 1) / s.stepCount,

  /** "I Did It!": next step, or finished after the last one. */
  iDidIt(s: TutorialState): TutorialState {
    if (s.finished) return s;
    if (Tutorial.isLast(s)) return { ...s, finished: true, paused: false };
    return { ...s, currentStep: s.currentStep + 1, paused: false, replayToken: 0 };
  },
  previous(s: TutorialState): TutorialState {
    if (Tutorial.isFirst(s) || s.finished) return s;
    return { ...s, currentStep: s.currentStep - 1, paused: false, replayToken: 0 };
  },
  replay: (s: TutorialState): TutorialState => ({ ...s, replayToken: s.replayToken + 1, paused: false }),
  togglePause: (s: TutorialState): TutorialState => ({ ...s, paused: !s.paused }),
  /** A clip/animation loop ended. Clips loop; the step stays until the child taps "I Did It!". */
  onClipLoopFinished: (s: TutorialState): TutorialState => s,
};
