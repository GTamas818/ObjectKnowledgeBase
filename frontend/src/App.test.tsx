// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import App from "./App";

vi.mock("./router/AppRouter", () => ({
    default: () => <div>Test route content</div>
}));

afterEach(() => {
    cleanup();
    localStorage.clear();
});

beforeEach(() => {
    localStorage.clear();
});

describe("App", () => {
    it("restores a saved dark theme", () => {
        localStorage.setItem("theme", "dark");

        render(<App />);

        expect(screen.getByRole("button", { name: "Switch to light mode" })).toBeInTheDocument();
        expect(screen.getByText("Test route content")).toBeInTheDocument();
    });

    it("toggles the theme and persists each selection", async () => {
        const user = userEvent.setup();
        render(<App />);

        await user.click(screen.getByRole("button", { name: "Switch to dark mode" }));
        expect(localStorage.getItem("theme")).toBe("dark");
        expect(screen.getByRole("button", { name: "Switch to light mode" })).toBeInTheDocument();

        await user.click(screen.getByRole("button", { name: "Switch to light mode" }));
        expect(localStorage.getItem("theme")).toBe("light");
        expect(screen.getByRole("button", { name: "Switch to dark mode" })).toBeInTheDocument();
    });
});