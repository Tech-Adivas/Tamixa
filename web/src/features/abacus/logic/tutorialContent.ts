/** The lessons — 1:1 port of mobile `game/abacus/AbacusTutorialContent.kt`. Built on demand in the app language. */
import { AbacusStrings as S } from "../strings";
import { AbacusMethod, Sorobans, type AbacusStep, type BeadPart, type Soroban } from "./engine";
import { AbacusMath, type AbacusOp } from "./questions";

export type TutorialPage =
  /** Pip explains while the board shows [soroban]. */
  | { kind: "explain"; title: string; text: string; soroban: Soroban; rods: number[]; part: BeadPart }
  /** A worked example, played bead move by bead move. */
  | { kind: "demo"; title: string; steps: AbacusStep[] }
  /** "Make this number": done when the board shows [target]. */
  | { kind: "try"; title: string; text: string; target: number }
  /** Guided practice with the worked method one tap away. */
  | { kind: "practice"; title: string; op: AbacusOp; a: number; b: number }
  /** Free play with the number shown. */
  | { kind: "free"; title: string; text: string };

const explain = (title: string, text: string, soroban: Soroban = Sorobans.empty(), rods: number[] = [], part: BeadPart = "none"): TutorialPage => ({
  kind: "explain",
  title,
  text,
  soroban,
  rods,
  part,
});
const demo = (title: string, steps: AbacusStep[]): TutorialPage => ({ kind: "demo", title, steps });
const tryPage = (title: string, text: string, target: number): TutorialPage => ({ kind: "try", title, text, target });
const practice = (title: string, op: AbacusOp, a: number, b: number): TutorialPage => ({ kind: "practice", title, op, a, b });

export function practiceAnswer(p: { op: AbacusOp; a: number; b: number }): number {
  const answer = AbacusMath.answer(p.op, p.a, p.b);
  if (answer == null) throw new Error("practice question has no answer");
  return answer;
}

const ALL = [0, 1, 2, 3, 4];
const of = Sorobans.of;

export const AbacusTutorialContent = {
  pages(id: string): TutorialPage[] {
    switch (id) {
      case "add":
        return AbacusTutorialContent.addition();
      case "sub":
        return AbacusTutorialContent.subtraction();
      case "mul":
        return AbacusTutorialContent.multiplication();
      case "div":
        return AbacusTutorialContent.division();
      default:
        return AbacusTutorialContent.basics();
    }
  },

  basics: (): TutorialPage[] => [
    explain(S.basicsMeetTitle(), S.basicsMeetText()),
    explain(S.basicsBeamTitle(), S.basicsBeamText(), Sorobans.empty(), ALL),
    explain(S.basicsHeavenTitle(), S.basicsHeavenText(), Sorobans.empty(), [0], "heaven"),
    explain(S.basicsHeavenDownTitle(), S.basicsHeavenDownText(), of(5), [0], "heaven"),
    explain(S.basicsEarthTitle(), S.basicsEarthText(), of(0), [0], "earth"),
    explain(S.basicsOneEarthTitle(), S.basicsOneEarthText(), of(1), [0], "earth"),
    explain(S.basicsThreeEarthTitle(), S.basicsThreeEarthText(), of(3), [0], "earth"),
    explain("7 = 5 + 2", S.basicsSevenText(), of(7), [0], "both"),
    explain("9 = 5 + 4", S.basicsNineText(), of(9), [0], "both"),
    explain(S.basicsRodsTitle(), S.basicsRodsText(), of(0), ALL),
    explain(S.basicsShowing25Title(), S.basicsShowing25Text(), of(25), [0, 1], "both"),
    explain(S.basicsShowing138Title(), S.basicsShowing138Text(), of(138), [0, 1, 2], "both"),
    explain(S.basicsClearingTitle(), S.basicsClearingText(), of(0), ALL),
    tryPage(S.basicsTry3Title(), S.basicsTry3Text(), 3),
    tryPage(S.basicsTry7Title(), S.basicsTry7Text(), 7),
    tryPage(S.basicsTry25Title(), S.basicsTry25Text(), 25),
    tryPage(S.basicsTry138Title(), S.basicsTry138Text(), 138),
    { kind: "free", title: S.basicsFreePlayTitle(), text: S.basicsFreePlayText() },
  ],

  addition: (): TutorialPage[] => [
    explain(S.addIntroTitle(), S.addIntroText()),
    explain(S.addFriendsOf5Title(), S.addFriendsOf5Text(), of(3), [0], "both"),
    demo("3 + 2 = 5", AbacusMethod.addition(3, 2)),
    explain(S.addFriendsOf10Title(), S.addFriendsOf10Text(), of(8), [0, 1], "both"),
    demo("8 + 4 = 12", AbacusMethod.addition(8, 4)),
    demo("25 + 13 = 38", AbacusMethod.addition(25, 13)),
    explain(S.addResetTitle(), S.addResetText()),
    practice(S.practiceN(1), "add", 4, 5),
    practice(S.practiceN(2), "add", 7, 6),
    practice(S.practiceN(3), "add", 32, 16),
  ],

  subtraction: (): TutorialPage[] => [
    explain(S.subIntroTitle(), S.subIntroText()),
    demo("8 − 3 = 5", AbacusMethod.subtraction(8, 3)),
    explain(S.subBorrowTitle(), S.subBorrowText(), of(12), [0, 1], "both"),
    demo("12 − 5 = 7", AbacusMethod.subtraction(12, 5)),
    explain(S.subFriendsOf5Title(), S.subFriendsOf5Text(), of(6), [0], "both"),
    demo("52 − 28 = 24", AbacusMethod.subtraction(52, 28)),
    practice(S.practiceN(1), "sub", 9, 6),
    practice(S.practiceN(2), "sub", 13, 6),
    practice(S.practiceN(3), "sub", 45, 27),
  ],

  multiplication: (): TutorialPage[] => [
    explain(S.mulGroupsTitle(), S.mulGroupsText()),
    demo("4 × 3 = 12", AbacusMethod.repeatedAddition(4, 3)),
    explain(S.mulPartialTitle(), S.mulPartialText()),
    demo("12 × 3 = 36", AbacusMethod.multiplication(12, 3)),
    demo("12 × 13 = 156", AbacusMethod.multiplication(12, 13)),
    practice(S.practiceN(1), "mul", 6, 3),
    practice(S.practiceN(2), "mul", 14, 2),
    practice(S.practiceN(3), "mul", 11, 12),
  ],

  division: (): TutorialPage[] => [
    explain(S.divGroupsTitle(), S.divGroupsText()),
    demo("12 ÷ 3 = 4", AbacusMethod.division(12, 3)),
    demo("48 ÷ 6 = 8", AbacusMethod.division(48, 6)),
    explain(S.divBiggerTitle(), S.divBiggerText()),
    demo("144 ÷ 12 = 12", AbacusMethod.division(144, 12)),
    explain(S.divExactTitle(), S.divExactText()),
    practice(S.practiceN(1), "div", 15, 3),
    practice(S.practiceN(2), "div", 56, 7),
    practice(S.practiceN(3), "div", 132, 11),
  ],
};
