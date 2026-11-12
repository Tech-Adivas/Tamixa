/** Lesson titles and details (mobile `tutorialTitle` / `tutorialDetail` in AbacusScreens.kt). */
import { AbacusStrings as S } from "../strings";
import { AbacusTutorials } from "../logic/progress";
import { OpInfo } from "../logic/questions";

export function tutorialTitle(id: string): string {
  if (id === AbacusTutorials.BASICS) return S.tutorialBasicsTitle();
  const op = OpInfo.byKey(id);
  return op ? S.tutorialOpTitle(OpInfo.title(op)) : id;
}

export function tutorialDetail(id: string): string {
  switch (id) {
    case AbacusTutorials.BASICS:
      return S.tutorialBasicsDetail();
    case "add":
      return S.tutorialAddDetail();
    case "sub":
      return S.tutorialSubDetail();
    case "mul":
      return S.tutorialMulDetail();
    case "div":
      return S.tutorialDivDetail();
    default:
      return "";
  }
}
