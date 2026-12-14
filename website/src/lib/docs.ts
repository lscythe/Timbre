export const DOC_SECTIONS = ["Getting started", "Using Timbre", "Project"] as const;
export type DocSection = (typeof DOC_SECTIONS)[number];

export interface DocLike {
  id: string;
  data: { title: string; section: DocSection; order: number };
}

export interface DocGroup<T extends DocLike> {
  section: DocSection;
  docs: T[];
}

export function groupDocs<T extends DocLike>(docs: readonly T[]): DocGroup<T>[] {
  return DOC_SECTIONS.map((section) => ({
    section,
    docs: docs.filter((doc) => doc.data.section === section).sort((a, b) => a.data.order - b.data.order),
  })).filter((group) => group.docs.length > 0);
}

export function neighbours<T extends DocLike>(docs: readonly T[], id: string): { previous?: T; next?: T } {
  const ordered = groupDocs(docs).flatMap((group) => group.docs);
  const index = ordered.findIndex((doc) => doc.id === id);
  return { previous: ordered[index - 1], next: index >= 0 ? ordered[index + 1] : undefined };
}
