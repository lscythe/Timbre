import type { APIRoute } from "astro";
import { appIconSvg } from "../lib/icon";

export const GET: APIRoute = () =>
  new Response(appIconSvg(108, 24), { headers: { "Content-Type": "image/svg+xml" } });
