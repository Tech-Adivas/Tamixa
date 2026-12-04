/**
 * Plays a worked example: one bead move per step, automatically or step by step — port of mobile `DemoPage`.
 * Callers give it a `key` per example so a new example starts again from the first move.
 */
import { useEffect, useState } from "react";
import { AbacusStrings as S } from "../strings";
import { Sorobans, type AbacusStep } from "../logic/engine";
import type { AbacusSettings } from "../logic/progress";
import { SorobanBoard } from "./Soroban";
import { GhostButton, PipCard, Readout } from "./AbacusUi";
import { AbacusColors, abacusSfx, useAbacusAnimate } from "./theme";

export function DemoPage({ title, steps, settings, autoPlay, height = 230 }: { title: string; steps: AbacusStep[]; settings: AbacusSettings; autoPlay: boolean; height?: number }) {
  const animate = useAbacusAnimate(settings);
  const [index, setIndex] = useState(0);
  const [playing, setPlaying] = useState(autoPlay);
  const last = steps.length - 1;

  useEffect(() => {
    if (!playing) return;
    if (index >= last) {
      setPlaying(false);
      return;
    }
    const id = window.setTimeout(
      () => {
        const next = index + 1;
        setIndex(next);
        if (steps[next].rod >= 0) abacusSfx(settings, "bead");
      },
      steps[index].rod >= 0 ? 1500 : 2300,
    );
    return () => window.clearTimeout(id);
  }, [playing, index, last, steps, settings]);

  const step = steps[Math.min(index, last)];
  return (
    <>
      <PipCard title={title} text={step.caption} mood="teaching" animate={animate} />
      <SorobanBoard
        state={step.soroban}
        onChange={null}
        animate={animate}
        height={height}
        showDigits
        highlightRods={step.rod >= 0 ? [step.rod] : []}
        highlightPart={step.part}
      />
      <div className="ab-row ab-row--tight">
        <span className="ab-grow ab-soft ab-bold ab-small">{S.moveOf(index + 1, steps.length)}</span>
        {step.tally != null ? <span className="ab-chip-note">{S.quotientSoFar(step.tally)}</span> : null}
        <Readout value={Sorobans.value(step.soroban)} compact />
      </div>
      <div className="ab-row ab-row--tight">
        <GhostButton
          className="ab-grow"
          color={AbacusColors.sky}
          disabled={index <= 0}
          label={S.previous()}
          onClick={() => {
            setPlaying(false);
            setIndex((i) => Math.max(0, i - 1));
          }}
        >
          ◀
        </GhostButton>
        <GhostButton
          className="ab-grow"
          color={AbacusColors.sky}
          onClick={() => {
            if (playing) setPlaying(false);
            else {
              if (index >= last) setIndex(0);
              setPlaying(true);
            }
          }}
        >
          {playing ? S.pause() : index >= last ? S.replay() : S.play()}
        </GhostButton>
        <GhostButton
          className="ab-grow"
          color={AbacusColors.sky}
          disabled={index >= last}
          label={S.next()}
          onClick={() => {
            setPlaying(false);
            const next = Math.min(last, index + 1);
            setIndex(next);
            if (steps[next].rod >= 0) abacusSfx(settings, "bead");
          }}
        >
          ▶
        </GhostButton>
      </div>
    </>
  );
}
