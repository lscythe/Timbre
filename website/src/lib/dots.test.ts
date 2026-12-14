import { describe, expect, it } from "vitest";
import { DOT_ART_PATTERNS, DOT_ART_VIEWBOX, diamond, dotArt } from "./dots";

describe("diamond", () => {
  it("draws the 41 dots of the launcher icon", () => {
    expect(diamond(10)).toHaveLength(41);
  });

  it("marks only the centre dot as the accent", () => {
    const accents = diamond(10).filter((dot) => dot.accent);

    expect(accents).toEqual([{ cx: 0, cy: 0, r: expect.any(Number), accent: true }]);
  });

  it("sizes each dot like the launcher icon, 56 units wide on a 76 unit pitch", () => {
    const radii = new Set(diamond(76).map((dot) => dot.r));

    expect([...radii]).toEqual([28]);
  });

  it("spans four pitches either side of the centre", () => {
    const xs = diamond(10).map((dot) => dot.cx);
    const ys = diamond(10).map((dot) => dot.cy);

    expect([Math.min(...xs), Math.max(...xs), Math.min(...ys), Math.max(...ys)]).toEqual([
      -40, 40, -40, 40,
    ]);
  });
});

describe("dotArt", () => {
  it.each(DOT_ART_PATTERNS)("gives the %s pattern exactly one accent dot", (pattern) => {
    expect(dotArt(pattern).filter((dot) => dot.accent)).toHaveLength(1);
  });

  it.each(DOT_ART_PATTERNS)("centres every %s dot inside the view box", (pattern) => {
    for (const dot of dotArt(pattern)) {
      expect(dot.cx).toBeGreaterThanOrEqual(0);
      expect(dot.cy).toBeGreaterThanOrEqual(0);
      expect(dot.cx).toBeLessThanOrEqual(DOT_ART_VIEWBOX);
      expect(dot.cy).toBeLessThanOrEqual(DOT_ART_VIEWBOX);
    }
  });

  it("puts a large accent dot at the centre of the rings", () => {
    expect(dotArt("rings").find((dot) => dot.accent)).toEqual({ cx: 52, cy: 52, r: 8, accent: true });
  });
});
