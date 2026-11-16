import * as THREE from "three";

/**
 * Canvas-drawn textures for the hero scene. Tamil is drawn with the browser's own text shaper
 * (canvas fillText), which handles Tamil vowel signs and ligatures correctly; 3D text libraries
 * such as troika do not shape Tamil, so they are deliberately not used.
 */

import { TAMIL_FONT, ensureTamilFont } from "../fonts";

export const ensureFonts = ensureTamilFont;

function seeded(seed: number) {
  let s = seed % 2147483647 || 1;
  return () => {
    s = (s * 16807) % 2147483647;
    return (s - 1) / 2147483646;
  };
}

function makeCanvas(w: number, h: number) {
  const canvas = document.createElement("canvas");
  canvas.width = w;
  canvas.height = h;
  const ctx = canvas.getContext("2d");
  if (!ctx) throw new Error("2D canvas unavailable");
  return { canvas, ctx };
}

function toTexture(canvas: HTMLCanvasElement, mirrored = false) {
  const tex = new THREE.CanvasTexture(canvas);
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.anisotropy = 4;
  if (mirrored) {
    tex.wrapS = THREE.RepeatWrapping;
    tex.repeat.x = -1;
    tex.offset.x = 1;
  }
  tex.needsUpdate = true;
  return tex;
}

function roundRect(ctx: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
}

function fitText(ctx: CanvasRenderingContext2D, text: string, maxWidth: number, startSize: number, weight = 700) {
  let size = startSize;
  ctx.font = `${weight} ${size}px ${TAMIL_FONT}`;
  while (ctx.measureText(text).width > maxWidth && size > 12) {
    size -= 2;
    ctx.font = `${weight} ${size}px ${TAMIL_FONT}`;
  }
  return size;
}

/** Draws one palm-leaf strip (ஓலைச்சுவடி) with fibres, a binding hole and optional script. */
function drawLeaf(ctx: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, rand: () => number, text?: string) {
  ctx.save();
  roundRect(ctx, x, y, w, h, h * 0.45);
  const g = ctx.createLinearGradient(x, y, x, y + h);
  g.addColorStop(0, "#efd395");
  g.addColorStop(0.5, "#e2bb6e");
  g.addColorStop(1, "#c99a4c");
  ctx.fillStyle = g;
  ctx.fill();
  ctx.clip();
  for (let i = 0; i < 26; i++) {
    const fy = y + rand() * h;
    ctx.strokeStyle = `rgba(120, 72, 20, ${0.05 + rand() * 0.12})`;
    ctx.lineWidth = 0.6 + rand();
    ctx.beginPath();
    ctx.moveTo(x, fy);
    ctx.lineTo(x + w, fy + (rand() - 0.5) * 3);
    ctx.stroke();
  }
  const edge = ctx.createLinearGradient(x, 0, x + w, 0);
  edge.addColorStop(0, "rgba(110,60,15,0.35)");
  edge.addColorStop(0.08, "rgba(110,60,15,0)");
  edge.addColorStop(0.92, "rgba(110,60,15,0)");
  edge.addColorStop(1, "rgba(110,60,15,0.35)");
  ctx.fillStyle = edge;
  ctx.fillRect(x, y, w, h);
  ctx.restore();

  ctx.fillStyle = "#5b3410";
  ctx.beginPath();
  ctx.arc(x + w * 0.1, y + h / 2, h * 0.09, 0, Math.PI * 2);
  ctx.fill();

  if (text) {
    ctx.fillStyle = "#4a2309";
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";
    fitText(ctx, text, w * 0.74, Math.round(h * 0.42));
    ctx.fillText(text, x + w * 0.55, y + h * 0.53);
  }
}

/** A storybook page carrying four palm-leaf strips with up to four lines of Tamil. */
export function pageTexture(lines: string[], seed: number, size: number, mirrored = false) {
  const w = size;
  const h = Math.round(size * 1.32);
  const { canvas, ctx } = makeCanvas(w, h);
  const rand = seeded(seed * 977 + 13);

  const paper = ctx.createLinearGradient(0, 0, w, 0);
  paper.addColorStop(0, "#f2ddb0");
  paper.addColorStop(0.12, "#fbefd2");
  paper.addColorStop(1, "#f6e3b8");
  ctx.fillStyle = paper;
  ctx.fillRect(0, 0, w, h);

  ctx.strokeStyle = "rgba(160, 82, 20, 0.55)";
  ctx.lineWidth = w * 0.008;
  ctx.strokeRect(w * 0.05, h * 0.04, w * 0.9, h * 0.92);
  ctx.lineWidth = w * 0.003;
  ctx.strokeRect(w * 0.065, h * 0.052, w * 0.87, h * 0.896);

  const strips = 4;
  const stripH = h * 0.17;
  const gap = (h * 0.84 - strips * stripH) / (strips - 1);
  for (let i = 0; i < strips; i++) {
    drawLeaf(ctx, w * 0.1, h * 0.08 + i * (stripH + gap), w * 0.8, stripH, rand, lines[i]);
  }
  return toTexture(canvas, mirrored);
}

export function coverTexture(size: number) {
  const w = size;
  const h = Math.round(size * 1.32);
  const { canvas, ctx } = makeCanvas(w, h);
  const g = ctx.createRadialGradient(w / 2, h / 2, w * 0.1, w / 2, h / 2, w * 0.8);
  g.addColorStop(0, "#a8233d");
  g.addColorStop(1, "#5a0f2a");
  ctx.fillStyle = g;
  ctx.fillRect(0, 0, w, h);

  ctx.strokeStyle = "#ffd36b";
  ctx.lineWidth = w * 0.014;
  ctx.strokeRect(w * 0.06, h * 0.05, w * 0.88, h * 0.9);
  ctx.lineWidth = w * 0.005;
  ctx.strokeRect(w * 0.09, h * 0.07, w * 0.82, h * 0.86);

  // Simple kolam dot grid with loops in the centre.
  ctx.fillStyle = "#ffd36b";
  ctx.strokeStyle = "rgba(255, 211, 107, 0.8)";
  const cx = w / 2;
  const cy = h * 0.36;
  const step = w * 0.07;
  for (let i = -2; i <= 2; i++) {
    for (let j = -2; j <= 2; j++) {
      if (Math.abs(i) + Math.abs(j) > 2) continue;
      ctx.beginPath();
      ctx.arc(cx + i * step, cy + j * step, w * 0.008, 0, Math.PI * 2);
      ctx.fill();
      ctx.beginPath();
      ctx.arc(cx + i * step, cy + j * step, step * 0.5, 0, Math.PI * 2);
      ctx.lineWidth = w * 0.004;
      ctx.stroke();
    }
  }

  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  ctx.fillStyle = "#ffe6a3";
  ctx.shadowColor = "rgba(0,0,0,0.4)";
  ctx.shadowBlur = w * 0.02;
  ctx.font = `800 ${Math.round(w * 0.16)}px ${TAMIL_FONT}`;
  ctx.fillText("தமிழ்", cx, h * 0.66);
  ctx.font = `700 ${Math.round(w * 0.09)}px ${TAMIL_FONT}`;
  ctx.fillText("கதைகள்", cx, h * 0.78);
  return toTexture(canvas);
}

export function glowLetterTexture(letter: string, color: string) {
  const s = 256;
  const { canvas, ctx } = makeCanvas(s, s);
  const g = ctx.createRadialGradient(s / 2, s / 2, 0, s / 2, s / 2, s / 2);
  g.addColorStop(0, "rgba(255, 236, 160, 0.85)");
  g.addColorStop(0.35, "rgba(255, 196, 80, 0.35)");
  g.addColorStop(1, "rgba(255, 160, 40, 0)");
  ctx.fillStyle = g;
  ctx.fillRect(0, 0, s, s);
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  ctx.font = `800 ${Math.round(s * 0.5)}px ${TAMIL_FONT}`;
  ctx.shadowColor = color;
  ctx.shadowBlur = 24;
  ctx.lineWidth = 6;
  ctx.strokeStyle = "rgba(255,255,255,0.9)";
  ctx.strokeText(letter, s / 2, s * 0.54);
  ctx.fillStyle = color;
  ctx.fillText(letter, s / 2, s * 0.54);
  return toTexture(canvas);
}

export function cubeFaceTexture(letter: string, hue: number) {
  const s = 256;
  const { canvas, ctx } = makeCanvas(s, s);
  const g = ctx.createLinearGradient(0, 0, s, s);
  g.addColorStop(0, `hsl(${hue} 95% 70%)`);
  g.addColorStop(1, `hsl(${hue + 25} 85% 50%)`);
  ctx.fillStyle = g;
  ctx.fillRect(0, 0, s, s);
  ctx.strokeStyle = "rgba(255,255,255,0.55)";
  ctx.lineWidth = 10;
  roundRect(ctx, 14, 14, s - 28, s - 28, 36);
  ctx.stroke();
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  ctx.font = `800 ${Math.round(s * 0.52)}px ${TAMIL_FONT}`;
  ctx.fillStyle = "rgba(0,0,0,0.18)";
  ctx.fillText(letter, s / 2 + 5, s * 0.56 + 6);
  ctx.fillStyle = "#ffffff";
  ctx.fillText(letter, s / 2, s * 0.56);
  return toTexture(canvas);
}

export function leafTexture(seed: number, text: string) {
  const { canvas, ctx } = makeCanvas(512, 72);
  drawLeaf(ctx, 0, 0, 512, 72, seeded(seed), text);
  return toTexture(canvas);
}

export function glowDotTexture() {
  const s = 64;
  const { canvas, ctx } = makeCanvas(s, s);
  const g = ctx.createRadialGradient(s / 2, s / 2, 0, s / 2, s / 2, s / 2);
  g.addColorStop(0, "rgba(255,255,255,1)");
  g.addColorStop(0.25, "rgba(255,226,140,0.9)");
  g.addColorStop(1, "rgba(255,180,60,0)");
  ctx.fillStyle = g;
  ctx.fillRect(0, 0, s, s);
  return toTexture(canvas);
}

export function shadowTexture() {
  const s = 128;
  const { canvas, ctx } = makeCanvas(s, s);
  const g = ctx.createRadialGradient(s / 2, s / 2, 0, s / 2, s / 2, s / 2);
  g.addColorStop(0, "rgba(60, 20, 80, 0.45)");
  g.addColorStop(1, "rgba(60, 20, 80, 0)");
  ctx.fillStyle = g;
  ctx.fillRect(0, 0, s, s);
  return toTexture(canvas);
}
