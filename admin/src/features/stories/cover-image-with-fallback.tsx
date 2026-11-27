"use client";

import { useState } from "react";
import Image from "next/image";

/** A story cover that falls back to a book emoji when the image can't load. */
export function CoverImageWithFallback({ src }: { src: string }) {
  const [errored, setErrored] = useState(false);
  if (errored) return <span className="text-3xl opacity-50">📖</span>;
  return (
    <Image
      src={src}
      alt="Story cover"
      fill
      unoptimized
      className="object-cover rounded-lg"
      onError={() => setErrored(true)}
    />
  );
}
