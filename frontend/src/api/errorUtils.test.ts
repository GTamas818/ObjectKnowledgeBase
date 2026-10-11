import { describe, expect, it } from "vitest";
import { getErrorMessage } from "./errorUtils";

function createAxiosError(overrides: Record<string, unknown> = {}): unknown {
    return {
        isAxiosError: true,
        message: "Request failed",
        ...overrides
    };
}

describe("getErrorMessage", () => {
    it("prefers the response message", () => {
        const error = createAxiosError({
            response: { data: { message: "Validation failed", error: "Bad request" } }
        });

        expect(getErrorMessage(error)).toBe("Validation failed");
    });

    it("uses the response error when no response message is provided", () => {
        const error = createAxiosError({
            response: { data: { error: "Resource not found" } }
        });

        expect(getErrorMessage(error)).toBe("Resource not found");
    });

    it("ignores a blank response message and uses the Axios message", () => {
        const error = createAxiosError({
            message: "Network unavailable",
            response: { data: { message: "   " } }
        });

        expect(getErrorMessage(error)).toBe("Network unavailable");
    });

    it("uses the Axios message when the response has no message", () => {
        expect(getErrorMessage(createAxiosError())).toBe("Request failed");
    });

    it("uses the HTTP status when the Axios message is blank", () => {
        const error = createAxiosError({
            message: " ",
            response: { status: 503, data: {} }
        });

        expect(getErrorMessage(error)).toBe("Request failed with status 503.");
    });

    it("returns a non-empty standard Error message", () => {
        expect(getErrorMessage(new Error("Unexpected failure"))).toBe("Unexpected failure");
    });

    it("uses the fallback for an Error with a blank message", () => {
        expect(getErrorMessage(new Error("  "))).toBe("An unexpected error occurred.");
    });

    it("uses the default fallback for an unknown value", () => {
        expect(getErrorMessage({ reason: "unknown" })).toBe("An unexpected error occurred.");
    });

    it("uses a caller-provided fallback", () => {
        expect(getErrorMessage(null, "Please try again.")).toBe("Please try again.");
    });
});