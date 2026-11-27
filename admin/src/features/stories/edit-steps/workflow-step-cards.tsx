"use client";

import Link from "next/link";
import { ExternalLink } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { StoryNarrationStepPanel, StoryReviewStepPanel } from "@/components/story-workflow-contextual-panels";

/** Label of the footer's "Next" button for each edit-workflow step. */
export function nextStepLabel(step: number): string {
  return ["All languages", "Cover", "Submit", "Review"][step] ?? "Next step";
}

/** Step 4: how Save draft and Submit for review work (the buttons are in the right column). */
export function SubmitStepCard() {
  return (
    <Card>
      <CardHeader className="pb-3">
        <CardTitle className="text-base font-semibold">Save &amp; submit for review</CardTitle>
        <p className="text-sm text-muted-foreground">
          When content, languages, and cover are ready, save a draft or send the story to the review queue. Use the
          actions in the right column.
        </p>
      </CardHeader>
      <CardContent className="space-y-3 text-sm text-muted-foreground">
        <ul className="list-disc space-y-1 pl-5">
          <li>
            <strong>Save draft</strong> keeps the story in your library without sending it to review.
          </li>
          <li>
            <strong>Submit for review</strong> moves it to <strong>Story for review</strong> for an approver.
          </li>
          <li>Wait for any running pipeline to finish before submitting (or use Refresh content first).</li>
        </ul>
      </CardContent>
    </Card>
  );
}

type StepPanelProps = {
  storyId: number | null;
  onGoToStep: () => void;
  onStoryRefresh: () => void;
};

const hasStory = (id: number | null): id is number => id != null && !Number.isNaN(id);

/** Step 5: review this story here, or open the full Review tab. */
export function ReviewStepCard({ storyId, onGoToStep, onStoryRefresh }: StepPanelProps) {
  return (
    <Card>
      <CardHeader className="pb-3">
        <CardTitle className="text-base font-semibold">Story for review</CardTitle>
        <p className="text-sm text-muted-foreground">
          Review this story here, or use the <strong>Story for review</strong> tab when you are working through many
          titles at once.
        </p>
      </CardHeader>
      <CardContent className="space-y-4">
        {hasStory(storyId) ? (
          <StoryReviewStepPanel storyId={storyId} onGoToSubmitStep={onGoToStep} onStoryRefresh={onStoryRefresh} />
        ) : null}
        <div className="flex flex-wrap gap-2 border-t border-border pt-4">
          <Button variant="outline" size="sm" asChild>
            <Link href="/dashboard/stories/approve">
              Open full Review tab <ExternalLink className="h-3.5 w-3.5 ml-1 opacity-70" />
            </Link>
          </Button>
        </div>
        <p className="text-xs text-muted-foreground">
          After approval, use the <strong>Narration</strong> step or the Narration tab → <strong>Generate audio</strong>{" "}
          unless your backend has <code className="text-xs">AUTO_TTS_ON_APPROVE=true</code>.
        </p>
      </CardContent>
    </Card>
  );
}

/** Step 6: generate or watch this story's narration, or open the full Narration tab. */
export function NarrationStepCard({ storyId, onGoToStep, onStoryRefresh }: StepPanelProps) {
  return (
    <Card>
      <CardHeader className="pb-3">
        <CardTitle className="text-base font-semibold">Narration (audio)</CardTitle>
        <p className="text-sm text-muted-foreground">
          Generate or monitor TTS for <strong>this story</strong> below, or open the <strong>Narration</strong> tab for
          the full approved queue.
        </p>
      </CardHeader>
      <CardContent className="space-y-4">
        {hasStory(storyId) ? (
          <StoryNarrationStepPanel storyId={storyId} onGoToReviewStep={onGoToStep} onStoryRefresh={onStoryRefresh} />
        ) : null}
        <div className="flex flex-wrap gap-2 border-t border-border pt-4">
          <Button variant="outline" size="sm" asChild>
            <Link href="/dashboard/stories/to-speech">
              Open full Narration tab <ExternalLink className="h-3.5 w-3.5 ml-1 opacity-70" />
            </Link>
          </Button>
        </div>
      </CardContent>
    </Card>
  );
}

/** Right-column shortcut to a whole queue (Review or Narration) when working on many stories. */
export function BulkQueueCard({ href, label, note }: { href: string; label: string; note: string }) {
  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-sm font-semibold">Bulk queue</CardTitle>
      </CardHeader>
      <CardContent className="space-y-2">
        <Button variant="outline" className="w-full" size="sm" asChild>
          <Link href={href}>
            {label} <ExternalLink className="h-3.5 w-3.5 ml-1 opacity-70" />
          </Link>
        </Button>
        <p className="text-xs text-muted-foreground">{note}</p>
      </CardContent>
    </Card>
  );
}
