import { defineCollection } from "astro:content";
import { glob } from "astro/loaders";
import { z } from "astro/zod";
import { DOC_SECTIONS } from "./lib/docs";
import { PIXEL_ICON_NAMES } from "./lib/icons";

const docs = defineCollection({
  loader: glob({ base: "./src/content/docs", pattern: "**/*.md" }),
  schema: z.object({
    title: z.string(),
    description: z.string(),
    section: z.enum(DOC_SECTIONS),
    order: z.number().int().positive(),
    inApp: z.string().optional(),
    icon: z.enum(PIXEL_ICON_NAMES),
  }),
});

export const collections = { docs };
