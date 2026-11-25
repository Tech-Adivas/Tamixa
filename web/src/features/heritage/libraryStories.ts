/**
 * Library stories for the signed-in library page, loaded once and shared by its rows
 * (Story Arena and Moral Stories). `null` while loading; an empty list when none are
 * published or the request fails (each row then shows its own fallback).
 */
import { useEffect, useState } from "react";
import { getLibraryStories, type LibraryStory } from "../../lib/api";
import { isInteractivePracticeLibraryStory } from "../../lib/storyListenerUi";

export function useLibraryStories(language = "ta"): LibraryStory[] | null {
  const [stories, setStories] = useState<LibraryStory[] | null>(null);

  useEffect(() => {
    let alive = true;
    getLibraryStories(language)
      .then((list) => {
        if (alive) setStories(list);
      })
      .catch((err: unknown) => {
        // The rows keep their fallbacks; the library is optional on this page.
        console.warn("Library page: library stories unavailable", err);
        if (alive) setStories([]);
      });
    return () => {
      alive = false;
    };
  }, [language]);

  return stories;
}

/** Mirrors the mobile Home "நீதிக் கதைகள்" row: plain (non-interactive) library stories, newest first. */
export function moralStories(stories: LibraryStory[]): LibraryStory[] {
  return stories.filter((s) => !isInteractivePracticeLibraryStory(s)).sort((a, b) => b.id - a.id);
}

/** The part of `Intl.Segmenter` used here (not in this project's TypeScript lib yet). */
type GraphemeSegmenter = { segment(text: string): Iterable<{ segment: string }> };
type SegmenterCtor = new (locale: string | undefined, options: { granularity: "grapheme" }) => GraphemeSegmenter;

/** Splits a title into words of letters (Tamil letters stay whole), so lines only break between words. */
export function titleWords(title: string): string[][] {
  const Segmenter = (Intl as unknown as { Segmenter?: SegmenterCtor }).Segmenter;
  const seg = Segmenter ? new Segmenter(undefined, { granularity: "grapheme" }) : null;
  return title
    .split(/\s+/)
    .filter(Boolean)
    .map((w) => (seg ? Array.from(seg.segment(w), (x) => x.segment) : Array.from(w)));
}
