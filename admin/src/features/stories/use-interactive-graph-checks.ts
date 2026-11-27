import { useMemo } from "react";
import { lintInteractiveGraphJson, type InteractiveGraphLintResult } from "@/lib/interactive-graph-lint";
import { outlineInteractiveGraphJson } from "@/lib/interactive-graph-outline";
import { validateInteractiveSegmentUrls } from "@/lib/interactive-segment-audio-url";
import { parseInteractiveSegments } from "@/lib/library-story-segment-studio";
import { validateInteractiveStoryCategory } from "@/lib/story-interactive-conventions";
import { isSimulatorTheme, requiredGraphError, segmentsMissingAudio } from "./story-form-helpers";

const NO_GRAPH: InteractiveGraphLintResult = { ok: true, errors: [] };

/**
 * Everything the story create and edit pages derive from the interactive graph and theme: lint result, category hint,
 * outline, scene list, URL errors, missing audio and whether that blocks submit. Each value is memoised on the same
 * inputs the pages used before, so effects that depend on them (e.g. the scene list) run exactly as often as before.
 */
export function useInteractiveGraphChecks(graph: string | null | undefined, theme: string | null | undefined) {
  const lint = useMemo<InteractiveGraphLintResult>(() => {
    const ig = graph?.trim();
    return ig ? lintInteractiveGraphJson(ig) : NO_GRAPH;
  }, [graph]);

  const categoryHint = useMemo(() => {
    const ig = graph?.trim();
    return ig && lint.ok ? validateInteractiveStoryCategory(theme, ig) : null;
  }, [theme, graph, lint.ok]);

  const outline = useMemo(() => {
    const ig = graph?.trim();
    return ig && lint.ok ? outlineInteractiveGraphJson(ig) : null;
  }, [graph, lint.ok]);

  const simulatorSelected = useMemo(() => isSimulatorTheme(theme), [theme]);

  const requiredError = useMemo(() => requiredGraphError(simulatorSelected, graph), [simulatorSelected, graph]);

  const segmentUrlErrors = useMemo(() => {
    const ig = graph?.trim();
    return ig && lint.ok ? validateInteractiveSegmentUrls(ig) : [];
  }, [graph, lint.ok]);

  const segments = useMemo(() => parseInteractiveSegments(graph), [graph]);

  const missingAudio = useMemo(() => segmentsMissingAudio(segments), [segments]);

  const submitBlockedByAudio = simulatorSelected && segments.length > 0 && missingAudio.length > 0;

  return {
    lint,
    categoryHint,
    outline,
    simulatorSelected,
    requiredError,
    segmentUrlErrors,
    segments,
    missingAudio,
    submitBlockedByAudio,
  };
}
