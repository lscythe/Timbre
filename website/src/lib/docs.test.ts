import { describe, expect, it } from "vitest";
import { type DocLike, groupDocs, neighbours } from "./docs";

const doc = (id: string, section: DocLike["data"]["section"], order: number): DocLike => ({
  id,
  data: { title: id, section, order },
});

const docs = [
  doc("player", "Using Timbre", 3),
  doc("install", "Getting started", 1),
  doc("roadmap", "Project", 1),
  doc("sources", "Using Timbre", 1),
  doc("first-steps", "Getting started", 2),
  doc("library", "Using Timbre", 2),
];

describe("groupDocs", () => {
  it("orders sections as the sidebar shows them and pages by their order", () => {
    expect(groupDocs(docs).map((group) => [group.section, group.docs.map((d) => d.id)])).toEqual([
      ["Getting started", ["install", "first-steps"]],
      ["Using Timbre", ["sources", "library", "player"]],
      ["Project", ["roadmap"]],
    ]);
  });

  it("leaves out sections that have no pages", () => {
    expect(groupDocs([doc("install", "Getting started", 1)]).map((g) => g.section)).toEqual([
      "Getting started",
    ]);
  });
});

describe("neighbours", () => {
  it("links to the pages before and after in reading order, across sections", () => {
    const { previous, next } = neighbours(docs, "sources");

    expect([previous?.id, next?.id]).toEqual(["first-steps", "library"]);
  });

  it("has no previous page for the first page", () => {
    expect(neighbours(docs, "install").previous).toBeUndefined();
  });

  it("has no next page for the last page", () => {
    expect(neighbours(docs, "roadmap").next).toBeUndefined();
  });
});
