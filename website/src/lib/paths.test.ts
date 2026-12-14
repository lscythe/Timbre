import { describe, expect, it } from "vitest";
import { withBase } from "./paths";

describe("withBase", () => {
  it("prefixes a site path with the base", () => {
    expect(withBase("/docs/sources/", "/Timbre/")).toBe("/Timbre/docs/sources/");
  });

  it("accepts a base without a trailing slash", () => {
    expect(withBase("/privacy/", "/Timbre")).toBe("/Timbre/privacy/");
  });

  it("keeps an anchor on the home page", () => {
    expect(withBase("/#faq", "/Timbre/")).toBe("/Timbre/#faq");
  });

  it("maps the root to the base itself", () => {
    expect(withBase("/", "/Timbre/")).toBe("/Timbre/");
  });

  it("works when the site is served from the domain root", () => {
    expect(withBase("/changelog/", "/")).toBe("/changelog/");
  });

  it("leaves external links alone", () => {
    expect(withBase("https://github.com/lscythe/Timbre", "/Timbre/")).toBe(
      "https://github.com/lscythe/Timbre",
    );
  });
});
