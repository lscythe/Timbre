import { diamond } from "./dots";

export const ICON_COLORS = { tile: "#171717", dots: "#F5F5F5", accent: "#FF3B30" } as const;

const FULL_BLEED_PITCH = 76 / 1024;

export function iconPitch(tileSize: number): number {
  return tileSize * FULL_BLEED_PITCH;
}

export function appIconSvg(size: number, cornerRadius: number): string {
  const centre = size / 2;
  const circles = diamond(iconPitch(size))
    .map((dot) => {
      const fill = dot.accent ? ICON_COLORS.accent : ICON_COLORS.dots;
      return `<circle cx="${(centre + dot.cx).toFixed(2)}" cy="${(centre + dot.cy).toFixed(2)}" r="${dot.r.toFixed(2)}" fill="${fill}"/>`;
    })
    .join("");
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${size} ${size}"><rect width="${size}" height="${size}" rx="${cornerRadius}" fill="${ICON_COLORS.tile}"/>${circles}</svg>`;
}
