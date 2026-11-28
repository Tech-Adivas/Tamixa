import { createRef } from "react";
import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import StoryAudioPlayer, { type StoryAudioPlayerProps } from "./StoryAudioPlayer";

function renderPlayer(overrides: Partial<StoryAudioPlayerProps> = {}) {
  const props: StoryAudioPlayerProps = {
    audioRef: createRef<HTMLAudioElement>(),
    isPlaying: true,
    isLoading: false,
    title: "Arun and the Thirsty Sparrow",
    subtitle: "Moral Stories",
    coverUrl: "/covers/arun.png",
    storyKey: 86,
    currentTime: 29,
    duration: 347,
    onPlayPause: vi.fn(),
    onClose: vi.fn(),
    onTimeUpdate: vi.fn(),
    onDurationChange: vi.fn(),
    onSeek: vi.fn(),
    ...overrides,
  };
  render(<StoryAudioPlayer {...props} />);
  return props;
}

describe("StoryAudioPlayer", () => {
  it("opens as a pop-up with the title, cover, times and pause button", () => {
    renderPlayer();
    const dialog = screen.getByRole("dialog", { name: /Now playing: Arun and the Thirsty Sparrow/ });
    expect(dialog).toBeInTheDocument();
    expect(dialog.querySelector('img[src="/covers/arun.png"]')).not.toBeNull();
    expect(screen.getByText("0:29")).toBeInTheDocument();
    expect(screen.getByText("5:47")).toBeInTheDocument();
    expect(screen.getAllByRole("button", { name: "Pause" })).toHaveLength(1);
  });

  it("minimizes to the mini bar and opens again", async () => {
    renderPlayer();
    await userEvent.click(screen.getByRole("button", { name: "Minimize player" }));
    expect(screen.getByRole("region", { name: "Story playback" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).toBeNull();
    await userEvent.click(screen.getByRole("button", { name: "Open full player" }));
    expect(screen.getByRole("dialog")).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Story playback" })).toBeNull();
  });

  it("calls onPlayPause, onSeek for the 10 s skips, and onClose", async () => {
    const props = renderPlayer();
    await userEvent.click(screen.getByRole("button", { name: "Pause" }));
    expect(props.onPlayPause).toHaveBeenCalledTimes(1);
    await userEvent.click(screen.getByRole("button", { name: "Forward 10 seconds" }));
    expect(props.onSeek).toHaveBeenLastCalledWith(39);
    await userEvent.click(screen.getByRole("button", { name: "Back 10 seconds" }));
    expect(props.onSeek).toHaveBeenLastCalledWith(19);
    await userEvent.click(screen.getByRole("button", { name: "Close player" }));
    expect(props.onClose).toHaveBeenCalledTimes(1);
  });

  it("shows nothing when no story is playing or loading", () => {
    renderPlayer({ title: null, isLoading: false });
    expect(screen.queryByRole("dialog")).toBeNull();
    expect(screen.queryByRole("region", { name: "Story playback" })).toBeNull();
  });
});
