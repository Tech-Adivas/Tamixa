import { buildProxyUrl, isSafeProxyPath } from "./proxy-path";

describe("isSafeProxyPath", () => {
  it("allows normal API paths", () => {
    expect(isSafeProxyPath(["v1", "admin", "stories", "114", "activities", "suggest"])).toBe(true);
    expect(isSafeProxyPath(["v1", "auth", "login"])).toBe(true);
    expect(isSafeProxyPath(["v1", "admin", "library-stories", "a_b.c~d"])).toBe(true);
  });

  it("rejects decoded traversal attempts that would leave /api/v1", () => {
    expect(isSafeProxyPath(["v1/../../actuator/metrics"])).toBe(false); // from v1%2F..%2F..%2Factuator%2Fmetrics
    expect(isSafeProxyPath(["v1", "..", "..", "actuator"])).toBe(false);
    expect(isSafeProxyPath(["v1", "."])).toBe(false);
    expect(isSafeProxyPath(["v1", "a\\..\\b"])).toBe(false);
    expect(isSafeProxyPath(["v1", "%2e%2e"])).toBe(false); // double-encoded
    expect(isSafeProxyPath(["v1", ""])).toBe(false);
    expect(isSafeProxyPath([])).toBe(false);
  });

  it("rejects segments the URL parser would rewrite (review finding F1)", () => {
    expect(isSafeProxyPath(["v1", ".\t.", ".\t.", "actuator"])).toBe(false); // from .%09.
    expect(isSafeProxyPath(["v1", ".\n."])).toBe(false);
    expect(isSafeProxyPath(["v1", "..;"])).toBe(false);
    expect(isSafeProxyPath(["v1", "a?b"])).toBe(false);
    expect(isSafeProxyPath(["v1", "x#y"])).toBe(false);
    expect(isSafeProxyPath(["v1", "a b"])).toBe(false);
  });
});

describe("buildProxyUrl", () => {
  const base = "http://127.0.0.1:8080";

  it("keeps normal requests, including the query string", () => {
    expect(buildProxyUrl(base, ["v1", "admin", "stories"], "?page=2&size=20")).toBe(
      "http://127.0.0.1:8080/api/v1/admin/stories?page=2&size=20",
    );
  });

  it("returns null for anything that would resolve outside /api/v1/", () => {
    expect(buildProxyUrl(base, ["v1", ".\t.", ".\t.", "actuator", "health"], "")).toBeNull();
    expect(buildProxyUrl(base, ["v1/../../actuator"], "")).toBeNull();
    expect(buildProxyUrl(base, ["v2", "x"], "")).toBeNull();
  });
});
