"use client";

import { useState } from "react";
import Image from "next/image";
import Link from "next/link";
import { ImagePlus } from "lucide-react";
import { api } from "@/lib/api";
import { useActionResult } from "@/contexts/action-result-context";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { CoverImageWithFallback } from "../cover-image-with-fallback";
import { resolveCoverSrc } from "../story-form-helpers";

const MAX_COVER_PROMPT = 8000;

export type GeneratedCover = { coverImageUrl?: string | null; coverVideoUrl?: string | null } | null | undefined;

type Props = {
  storyId: number | null;
  title: string | null | undefined;
  content: string | null | undefined;
  coverImageUrl: string | null | undefined;
  coverVideoUrl: string | null | undefined;
  /** Kept by the page: the post-create flow fills it in. */
  customPrompt: string;
  onCustomPromptChange: (value: string) => void;
  onCoverImageUrlChange: (value: string | null) => void;
  onCoverGenerated: (updated: GeneratedCover) => void;
};

/** Step 3 of the edit workflow: paste a cover URL or generate one (with optional extra instructions) and preview it. */
export function CoverStep({
  storyId,
  title,
  content,
  coverImageUrl,
  coverVideoUrl,
  customPrompt,
  onCustomPromptChange,
  onCoverImageUrlChange,
  onCoverGenerated,
}: Props) {
  const { showSuccess, showError } = useActionResult();
  const [generating, setGenerating] = useState(false);
  /** Changes after each generation so the browser reloads the new picture. */
  const [refreshKey, setRefreshKey] = useState(0);

  const generate = async () => {
    if (!storyId) return;
    setGenerating(true);
    try {
      const hasCover = !!(coverImageUrl?.trim() || coverVideoUrl?.trim());
      const updated = await api.admin.regenerateLibraryStoryCover(storyId, hasCover, customPrompt.trim() || null, {
        title,
        content,
      });
      onCoverGenerated(updated);
      setRefreshKey(Date.now());
      showSuccess("Generate cover", hasCover ? "New cover generated." : "Cover generated.");
    } catch (e) {
      showError("Failed", e instanceof Error ? e.message : "Generate cover failed");
    } finally {
      setGenerating(false);
    }
  };

  return (
    <Card>
      <CardHeader className="pb-3">
        <CardTitle className="text-base font-semibold">Cover</CardTitle>
        <p className="text-sm text-muted-foreground">
          After scripts are synced on the previous step, add the poster. AI-generated or paste a URL — same controls as
          before, moved here so cover comes <strong>after</strong> language sync.
        </p>
      </CardHeader>
      <CardContent className="space-y-3">
        <Input
          value={coverImageUrl ?? ""}
          onChange={(e) => onCoverImageUrlChange(e.target.value || null)}
          placeholder="URL or generate below"
          className="rounded-lg h-9 text-sm"
        />
        <div className="space-y-1.5">
          <Label htmlFor="cover-custom-prompt-main" className="text-xs font-medium">
            Custom cover instructions (optional)
          </Label>
          <textarea
            id="cover-custom-prompt-main"
            className="w-full min-h-[88px] rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
            placeholder="e.g. Warmer evening light; show the river in the background; keep characters younger…"
            value={customPrompt}
            onChange={(e) => onCustomPromptChange(e.target.value.slice(0, MAX_COVER_PROMPT))}
            disabled={generating || !storyId}
            maxLength={MAX_COVER_PROMPT}
          />
          <p className="text-xs text-muted-foreground">
            Standard Tamixa cover template is always applied first; your text is appended. {customPrompt.length}/
            {MAX_COVER_PROMPT} characters.
          </p>
        </div>
        <div className="flex gap-2 flex-wrap">
          {storyId && (
            <Button asChild type="button" variant="outline" size="sm">
              <Link href={`/dashboard/stories/${storyId}/slideshow`}>Story slideshow</Link>
            </Button>
          )}
          <Button type="button" variant="outline" size="sm" disabled={generating || !storyId} onClick={generate}>
            <ImagePlus className="h-3.5 w-3.5 mr-1" />
            {generating ? "Generating…" : "Generate cover"}
          </Button>
        </div>
        {(coverImageUrl?.trim() || coverVideoUrl) && (
          <div className="space-y-2 pt-1">
            {coverVideoUrl?.trim() && (
              <div className="relative aspect-video max-w-xl rounded-lg border bg-muted/30 overflow-hidden">
                {coverVideoUrl.includes(".gif") ? (
                  <Image
                    key={refreshKey}
                    src={`${resolveCoverSrc(coverVideoUrl) ?? coverVideoUrl}?t=${refreshKey}`}
                    alt="Animated"
                    fill
                    unoptimized
                    className="object-cover"
                  />
                ) : (
                  <video
                    key={refreshKey}
                    src={resolveCoverSrc(coverVideoUrl) ?? coverVideoUrl}
                    className="w-full h-full object-cover"
                    controls
                    loop
                    muted
                    playsInline
                  />
                )}
              </div>
            )}
            {coverImageUrl?.trim() && (
              <div className="relative aspect-video max-w-xl rounded-lg border bg-muted/30 overflow-hidden">
                <CoverImageWithFallback
                  key={refreshKey}
                  src={`${resolveCoverSrc(coverImageUrl) ?? coverImageUrl}?t=${refreshKey}`}
                />
              </div>
            )}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
