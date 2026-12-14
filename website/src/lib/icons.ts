interface PixelIcon {
  viewBox: string;
  d: string;
  accent?: string;
}

const APP_DOTS = [
  [512, 208], [360, 284], [512, 284], [664, 284], [360, 360], [436, 360], [512, 360], [588, 360],
  [664, 360], [284, 436], [360, 436], [436, 436], [512, 436], [588, 436], [664, 436], [740, 436],
  [208, 512], [284, 512], [360, 512], [436, 512], [588, 512], [664, 512], [740, 512], [816, 512],
  [284, 588], [360, 588], [436, 588], [512, 588], [588, 588], [664, 588], [740, 588], [360, 664],
  [436, 664], [512, 664], [588, 664], [664, 664], [360, 740], [512, 740], [664, 740], [512, 816],
];
const dotPath = ([cx, cy]: number[]) => `M${cx - 28} ${cy}a28 28 0 1 1 56 0a28 28 0 1 1 -56 0Z`;

export const PIXEL_ICONS = {
  download: {
    viewBox: "0 0 24 24",
    d: "M21 15v4h-2v-4ZM19 19v2L5 21v-2ZM5 15v4L3 19v-4ZM13 3v14h-2L11 3ZM7 11v2h10v-2ZM9 13v2h2v-2ZM13 13v2h2v-2ZM15 11v2h2v-2Z",
  },
  play: {
    viewBox: "0 0 24 24",
    d: "M7 3h2v2h2v2h2v2h2v2h2v2h-2v2h-2v2h-2v2h-2v2h-2Z",
  },
  server: {
    viewBox: "0 0 24 24",
    d: "M20 6h-2v2h2ZM22 8h-2v4h2ZM20 12L4 12v2h16ZM4 8L2 8v4h2ZM8 6L4 6v2h4ZM16 2h-6v2h6ZM10 4L8 4v2h2ZM10 8L8 8v2h2ZM18 4h-2v2h2ZM18 8h-2v2h2ZM11 16h2v2h-2ZM11 20h2v2h-2ZM4 18h7v2L4 20ZM13 18h7v2h-7ZM11 14h2v2h-2Z",
  },
  library: {
    viewBox: "0 0 24 24",
    d: "M3 4h2v17L3 21ZM7 8h2v13L7 21ZM11 6h2v15h-2ZM15 6h2v5h-2ZM17 11h2v5h-2ZM19 16h2v5h-2Z",
  },
  waveform: {
    viewBox: "0 0 24 24",
    d: "M3 7h2v5L3 12ZM7 7h2v13L7 20ZM11 4h2v16h-2ZM15 4h2v13h-2ZM5 5h2v2L5 7ZM9 20h2v2L9 22ZM13 2h2v2h-2ZM17 17h2v2h-2ZM19 12h2v5h-2ZM21 10h2v2h-2ZM1 12h2v2L1 14Z",
  },
  map: {
    viewBox: "0 0 24 24",
    d: "M4 20h2v2L2 22L2 6h2ZM16 20h2v2h-4v-2h-2v-2h2L14 8h-2L12 6h4ZM8 20L6 20v-2h2ZM20 20h-2v-2h2ZM10 4h2v2h-2v10h2v2L8 18L8 4L6 4L6 2h4ZM22 18h-2L20 4h-2L18 2h4ZM6 6L4 6L4 4h2ZM18 6h-2L16 4h2Z",
  },
  app: {
    viewBox: "170 170 684 684",
    d: APP_DOTS.map(dotPath).join(""),
    accent: dotPath([512, 512]),
  },
} satisfies Record<string, PixelIcon>;

export type PixelIconName = keyof typeof PIXEL_ICONS;
export const PIXEL_ICON_NAMES = Object.keys(PIXEL_ICONS) as [PixelIconName, ...PixelIconName[]];
