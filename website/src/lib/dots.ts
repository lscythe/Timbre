export interface Dot {
  cx: number;
  cy: number;
  r: number;
  accent: boolean;
}

const DIAMOND_ROWS: ReadonlyArray<readonly [first: number, last: number, everyOther: boolean]> = [
  [4, 4, false],
  [2, 6, true],
  [2, 6, false],
  [1, 7, false],
  [0, 8, false],
  [1, 7, false],
  [2, 6, false],
  [2, 6, true],
  [4, 4, false],
];

const LAUNCHER_DOT_TO_PITCH = 56 / 76;

export function diamond(pitch: number): Dot[] {
  const r = (pitch * LAUNCHER_DOT_TO_PITCH) / 2;
  return DIAMOND_ROWS.flatMap(([first, last, everyOther], row) => {
    const dots: Dot[] = [];
    for (let col = first; col <= last; col++) {
      if (everyOther && col % 2 === 1) continue;
      dots.push({ cx: (col - 4) * pitch, cy: (row - 4) * pitch, r, accent: row === 4 && col === 4 });
    }
    return dots;
  });
}

export const DOT_ART_VIEWBOX = 104;
export const DOT_ART_PATTERNS = ["rings", "halftone", "spiral", "burst", "eq"] as const;
export type DotArtPattern = (typeof DOT_ART_PATTERNS)[number];

const CENTRE = DOT_ART_VIEWBOX / 2;

function dot(cx: number, cy: number, diameter: number, accent = false): Dot {
  return { cx, cy, r: diameter / 2, accent };
}

function onCircle(radius: number, angle: number, diameter: number): Dot {
  return dot(CENTRE + radius * Math.cos(angle), CENTRE + radius * Math.sin(angle), diameter);
}

const PATTERNS: Record<DotArtPattern, () => Dot[]> = {
  rings: () => [
    ...[
      [46, 22],
      [32, 16],
      [18, 10],
    ].flatMap(([radius, count]) =>
      Array.from({ length: count }, (_, i) => onCircle(radius, (2 * Math.PI * i) / count, 6)),
    ),
    dot(CENTRE, CENTRE, 16, true),
  ],
  halftone: () =>
    Array.from({ length: 49 }, (_, i) => {
      const row = Math.floor(i / 7);
      const col = i % 7;
      const weight = (row + (6 - col)) / 12;
      return dot(10 + col * 14, 10 + row * 14, 2 + 9 * weight, row === 6 && col === 0);
    }),
  spiral: () => [
    ...Array.from({ length: 46 }, (_, i) => onCircle(4 + i * 1.02, i * 0.42, 3 + i * 0.12)),
    dot(CENTRE, CENTRE, 10, true),
  ],
  burst: () => [
    ...Array.from({ length: 12 }, (_, spoke) =>
      Array.from({ length: 4 }, (_, step) =>
        onCircle(18 + step * 9, (2 * Math.PI * spoke) / 12, 8 - step * 1.5),
      ),
    ).flat(),
    dot(CENTRE, CENTRE, 14, true),
  ],
  eq: () =>
    [3, 5, 7, 4, 8, 6, 3, 5, 2].flatMap((height, col) =>
      Array.from({ length: height }, (_, step) =>
        dot(8 + col * 11, 96 - step * 11, 7, col === 4 && step === height - 1),
      ),
    ),
};

export function dotArt(pattern: DotArtPattern): Dot[] {
  return PATTERNS[pattern]();
}
