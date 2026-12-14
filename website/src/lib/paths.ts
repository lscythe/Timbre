export function withBase(path: string, base: string = import.meta.env.BASE_URL): string {
  if (/^[a-z]+:/i.test(path)) return path;
  const trimmedBase = base.replace(/\/+$/, "");
  return `${trimmedBase}${path.startsWith("/") ? path : `/${path}`}`;
}
