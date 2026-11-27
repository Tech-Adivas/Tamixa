"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { LucideIcon } from "lucide-react";
import { BookOpen, ClipboardCheck, Mic } from "lucide-react";
import { cn } from "@/lib/utils";

type StoryTab = { href: string; label: string; icon: LucideIcon };

/** Story library tabs. Library also covers every story sub-page (new, edit, slideshow, bulk generate). */
const STORY_TABS: StoryTab[] = [
  { href: "/dashboard/stories", label: "Library", icon: BookOpen },
  { href: "/dashboard/stories/approve", label: "Review", icon: ClipboardCheck },
  { href: "/dashboard/stories/to-speech", label: "Narration", icon: Mic },
];

/** The tab for this path: an exact match, otherwise Library. */
function activeTabHref(pathname: string): string {
  return STORY_TABS.find((t) => t.href !== STORY_TABS[0].href && pathname === t.href)?.href ?? STORY_TABS[0].href;
}

export default function StoriesLayout({ children }: { children: React.ReactNode }) {
  const active = activeTabHref(usePathname() ?? "");

  return (
    <div className="space-y-4">
      <div className="border-b border-border bg-muted/30">
        <nav className="flex gap-0 px-1" aria-label="Story library tabs">
          {STORY_TABS.map(({ href, label, icon: Icon }) => (
            <Link
              key={href}
              href={href}
              aria-current={href === active ? "page" : undefined}
              className={cn(
                "flex items-center gap-2 rounded-t-md border border-transparent border-b-0 px-4 py-3 text-sm font-medium transition-colors -mb-px",
                href === active
                  ? "bg-primary text-primary-foreground border border-border border-b-2 border-b-card shadow-sm"
                  : "text-muted-foreground hover:bg-muted hover:text-foreground",
              )}
            >
              <Icon className="h-4 w-4 shrink-0" />
              {label}
            </Link>
          ))}
        </nav>
      </div>
      {children}
    </div>
  );
}
