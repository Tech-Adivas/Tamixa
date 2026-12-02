/**
 * Story sleep timer — web counterpart of the mobile player's sleep timer (5 / 10 / 15 / 30 minutes,
 * `TamixaConstants.SLEEP_TIMER_*`). When the time runs out and the story is still playing, it pauses.
 */
import { useEffect, useRef, useState } from "react";

export const SLEEP_TIMER_MINUTES = [5, 10, 15, 30] as const;

function formatLeft(ms: number): string {
  const total = Math.max(0, Math.ceil(ms / 1000));
  return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, "0")}`;
}

export default function SleepTimer({ isPlaying, onPause }: { isPlaying: boolean; onPause: () => void }) {
  const [endsAt, setEndsAt] = useState<number | null>(null);
  const [chosen, setChosen] = useState(0);
  const [now, setNow] = useState(() => Date.now());
  // Latest values for the interval without restarting it.
  const playingRef = useRef(isPlaying);
  playingRef.current = isPlaying;
  const pauseRef = useRef(onPause);
  pauseRef.current = onPause;

  useEffect(() => {
    if (endsAt == null) return;
    const id = window.setInterval(() => {
      const t = Date.now();
      setNow(t);
      if (t >= endsAt) {
        // Stop the timer before pausing: the player's control toggles, so a second call would resume the story.
        window.clearInterval(id);
        if (playingRef.current) pauseRef.current();
        setEndsAt(null);
        setChosen(0);
      }
    }, 1000);
    return () => window.clearInterval(id);
  }, [endsAt]);

  const choose = (value: string) => {
    const minutes = Number(value);
    const t = Date.now();
    setNow(t);
    setChosen(minutes);
    setEndsAt(minutes > 0 ? t + minutes * 60_000 : null);
  };

  return (
    <div className="story-sleep-timer">
      <label htmlFor="story-sleep-timer-select">🌙 Sleep timer</label>
      <select id="story-sleep-timer-select" value={String(chosen)} onChange={(e) => choose(e.target.value)}>
        <option value="0">Off</option>
        {SLEEP_TIMER_MINUTES.map((m) => (
          <option key={m} value={m}>
            {m} min
          </option>
        ))}
      </select>
      {endsAt != null && (
        <span className="story-sleep-timer-left" role="status" aria-live="off">
          Pauses in {formatLeft(endsAt - now)}
        </span>
      )}
    </div>
  );
}
