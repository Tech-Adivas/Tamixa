/** A level silhouette fitted into its box (level tiles, completion card) — mobile `drawLevelThumbnail`. */
import { TANGRAM_PIECE_COLORS, thumbnailPolygons } from "./colors";
import type { TangramLevel } from "./model";

export function TangramThumbnail({ level, fill = "#fff", pieces = false, size }: { level: TangramLevel; fill?: string; pieces?: boolean; size?: number }) {
  const polys = thumbnailPolygons(level);
  return (
    <svg viewBox={`-0.05 -0.05 ${level.width + 0.1} ${level.height + 0.1}`} width={size} height={size} preserveAspectRatio="xMidYMid meet" aria-hidden>
      {polys.map((pts, i) => (
        <polygon
          key={i}
          points={pts}
          fill={pieces ? TANGRAM_PIECE_COLORS[i % TANGRAM_PIECE_COLORS.length] : fill}
          stroke={pieces ? "rgba(255,255,255,0.75)" : fill}
          strokeWidth={pieces ? 2 : 1}
          strokeLinejoin="round"
          vectorEffect="non-scaling-stroke"
        />
      ))}
    </svg>
  );
}
