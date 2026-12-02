import { describe, expect, it } from "vitest";
import { formatCurrency } from "./utils";

describe("formatCurrency", () => {
  it("formats claim amounts consistently", () => {
    expect(formatCurrency(1250)).toBe("$1,250.00");
  });
});
