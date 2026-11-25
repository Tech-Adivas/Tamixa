import { describe, expect, it, vi, afterEach } from "vitest";
import { act, fireEvent, render, screen } from "@testing-library/react";
import SleepTimer from "./SleepTimer";

afterEach(() => vi.useRealTimers());

describe("SleepTimer", () => {
  it("pauses a playing story when the chosen time runs out, then switches itself off", () => {
    vi.useFakeTimers();
    const onPause = vi.fn();
    render(<SleepTimer isPlaying onPause={onPause} />);
    fireEvent.change(screen.getByLabelText(/Sleep timer/), { target: { value: "5" } });
    expect(screen.getByRole("status")).toHaveTextContent("Pauses in 5:00");
    act(() => {
      vi.advanceTimersByTime(4 * 60_000);
    });
    expect(onPause).not.toHaveBeenCalled();
    act(() => {
      vi.advanceTimersByTime(61_000);
    });
    expect(onPause).toHaveBeenCalledTimes(1);
    expect((screen.getByLabelText(/Sleep timer/) as HTMLSelectElement).value).toBe("0");
  });

  it("does not pause anything when the story is already paused", () => {
    vi.useFakeTimers();
    const onPause = vi.fn();
    render(<SleepTimer isPlaying={false} onPause={onPause} />);
    fireEvent.change(screen.getByLabelText(/Sleep timer/), { target: { value: "5" } });
    act(() => {
      vi.advanceTimersByTime(6 * 60_000);
    });
    expect(onPause).not.toHaveBeenCalled();
  });
});
