"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { api, type RhymeAdmin } from "@/lib/api";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Badge } from "@/components/ui/badge";
import { Skeleton } from "@/components/ui/skeleton";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { useActionResult } from "@/contexts/action-result-context";
import { Music, Pencil, Plus, Trash2, Eye, EyeOff } from "lucide-react";

/** Rhymes shown in the app under Categories → Rhymes. Everything here is stored in the database. */
export default function RhymesPage() {
  const { showSuccess, showError } = useActionResult();
  const [rhymes, setRhymes] = useState<RhymeAdmin[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [filter, setFilter] = useState("");
  const [busyId, setBusyId] = useState<number | null>(null);
  const [toDelete, setToDelete] = useState<RhymeAdmin | null>(null);

  const load = useCallback(async () => {
    setError(null);
    try {
      setRhymes(await api.admin.getRhymes());
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e));
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const shown = useMemo(
    () =>
      (rhymes ?? []).filter(
        (r) =>
          !filter.trim() ||
          r.title.toLowerCase().includes(filter.trim().toLowerCase()) ||
          r.category.includes(filter.trim().toLowerCase()),
      ),
    [rhymes, filter],
  );

  async function togglePublish(r: RhymeAdmin) {
    setBusyId(r.id);
    try {
      const updated = await api.admin.publishRhyme(r.id, !r.isPublished);
      setRhymes((list) => list?.map((x) => (x.id === r.id ? updated : x)) ?? null);
      showSuccess("Rhymes", updated.isPublished ? `"${r.title}" is now visible in the app` : `"${r.title}" is hidden from the app`);
    } catch (e) {
      showError("Rhymes", e instanceof Error ? e.message : "Could not change publish state");
    } finally {
      setBusyId(null);
    }
  }

  async function confirmDelete() {
    if (!toDelete) return;
    setBusyId(toDelete.id);
    try {
      await api.admin.deleteRhyme(toDelete.id);
      setRhymes((list) => list?.filter((x) => x.id !== toDelete.id) ?? null);
      showSuccess("Rhymes", `Deleted "${toDelete.title}"`);
      setToDelete(null);
    } catch (e) {
      showError("Rhymes", e instanceof Error ? e.message : "Delete failed");
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold flex items-center gap-2">
            <Music className="h-6 w-6" /> Rhymes
          </h1>
          <p className="text-sm text-muted-foreground">
            Nursery rhymes in the app (Categories → Rhymes). Children hear them read aloud — spoken, not sung — by the
            Tamixa narrator or a parent&apos;s saved voice. Only add words you may legally use.
          </p>
        </div>
        <Button asChild>
          <Link href="/dashboard/rhymes/new">
            <Plus className="h-4 w-4 mr-1" /> New rhyme
          </Link>
        </Button>
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between gap-3">
          <CardTitle className="text-base">
            {rhymes ? `${rhymes.length} rhymes · ${rhymes.filter((r) => r.isPublished).length} published` : "Rhymes"}
          </CardTitle>
          <Input
            placeholder="Filter by title or category"
            value={filter}
            onChange={(e) => setFilter(e.target.value)}
            className="max-w-xs"
          />
        </CardHeader>
        <CardContent>
          {error && <p className="text-sm text-destructive mb-3">{error}</p>}
          {!rhymes && !error ? (
            <div className="space-y-2">
              {[0, 1, 2, 3].map((i) => (
                <Skeleton key={i} className="h-10 w-full" />
              ))}
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="w-16">Order</TableHead>
                  <TableHead>Title</TableHead>
                  <TableHead>Category</TableHead>
                  <TableHead>Lang</TableHead>
                  <TableHead>Ages</TableHead>
                  <TableHead>Copyright</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead title="Rhymes Catcher needs word timings of the narrator audio to pause exactly before a missing word">
                    Catcher sync
                  </TableHead>
                  <TableHead className="text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {shown.map((r) => (
                  <TableRow key={r.id}>
                    <TableCell>{r.sortOrder}</TableCell>
                    <TableCell className="font-medium">
                      <Link href={`/dashboard/rhymes/${r.id}`} className="hover:underline">
                        {r.title}
                      </Link>
                      <div className="text-xs text-muted-foreground truncate max-w-[280px]">{r.lyrics.split("\n")[0]}</div>
                    </TableCell>
                    <TableCell>{r.category}</TableCell>
                    <TableCell>{r.language}</TableCell>
                    <TableCell>
                      {r.ageMin}–{r.ageMax}
                    </TableCell>
                    <TableCell>
                      <Badge variant="outline">{r.copyrightStatus.replace("_", " ").toLowerCase()}</Badge>
                    </TableCell>
                    <TableCell>
                      {r.isPublished ? <Badge>Published</Badge> : <Badge variant="secondary">Draft</Badge>}
                    </TableCell>
                    <TableCell>
                      <CatcherSyncBadge status={r.narratorTimingStatus ?? null} />
                    </TableCell>
                    <TableCell className="text-right space-x-1 whitespace-nowrap">
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={busyId === r.id}
                        onClick={() => togglePublish(r)}
                        title={r.isPublished ? "Unpublish" : "Publish"}
                      >
                        {r.isPublished ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                      </Button>
                      <Button size="sm" variant="outline" asChild title="Edit">
                        <Link href={`/dashboard/rhymes/${r.id}`}>
                          <Pencil className="h-4 w-4" />
                        </Link>
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={busyId === r.id}
                        onClick={() => setToDelete(r)}
                        title="Delete"
                      >
                        <Trash2 className="h-4 w-4 text-destructive" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
                {shown.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={8} className="text-center text-muted-foreground py-8">
                      No rhymes match.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>

      <ConfirmDialog
        open={toDelete !== null}
        onOpenChange={(o) => !o && setToDelete(null)}
        title="Delete rhyme?"
        description={`"${toDelete?.title ?? ""}" and all of its saved narration audio will be removed. This cannot be undone.`}
        confirmLabel="Delete"
        variant="destructive"
        loading={busyId === toDelete?.id}
        onConfirm={confirmDelete}
      />
    </div>
  );
}

/** Rhymes Catcher readiness: whether real word timings exist for the narrator audio. */
function CatcherSyncBadge({ status }: { status: RhymeAdmin["narratorTimingStatus"] }) {
  switch (status) {
    case "READY":
      return (
        <Badge variant="success" title="Word timings stored: the game pauses exactly before missing words">
          Synced
        </Badge>
      );
    case "PENDING":
      return (
        <Badge variant="secondary" title="Word timings are being prepared; refresh in a minute">
          Preparing
        </Badge>
      );
    case "FAILED":
      return (
        <Badge variant="destructive" title="Alignment failed; the game uses guided mode. Preview narration to retry later">
          Needs timings
        </Badge>
      );
    case "UNAVAILABLE":
      return (
        <Badge variant="outline" title="Forced alignment is not configured on this server; the game uses guided mode">
          Guided only
        </Badge>
      );
    default:
      return (
        <Badge variant="outline" title="Not narrated yet: use Preview narration once to prepare audio and timings">
          No audio yet
        </Badge>
      );
  }
}
