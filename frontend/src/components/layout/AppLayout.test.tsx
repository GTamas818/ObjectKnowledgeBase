// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter, useLocation } from "react-router-dom";
import AppLayout from "./AppLayout";
import { ColorModeContext } from "../../theme/ColorModeContext";

function CurrentPath() {
    return <output data-testid="current-path">{useLocation().pathname}</output>;
}

function renderLayout(toggleColorMode = vi.fn()) {
    return {
        toggleColorMode,
        ...render(
            <MemoryRouter initialEntries={["/"]}>
                <ColorModeContext.Provider value={{ mode: "light", toggleColorMode }}>
                    <AppLayout>
                        <CurrentPath />
                    </AppLayout>
                </ColorModeContext.Provider>
            </MemoryRouter>
        )
    };
}

afterEach(() => {
    cleanup();
});

describe("AppLayout", () => {
    it.each([
        ["Dashboard", "/"],
        ["ML Models", "/ml-models"],
        ["Knowledge Objects", "/knowledge-objects"],
        ["Documents", "/documents"]
    ])("navigates to %s", async (label, path) => {
        const user = userEvent.setup();
        renderLayout();

        await user.click(within(screen.getByRole("list")).getByRole("button", { name: label }));

        expect(screen.getByTestId("current-path")).toHaveTextContent(path);
    });

    it("delegates theme changes to the color mode context", async () => {
        const user = userEvent.setup();
        const toggleColorMode = vi.fn();
        renderLayout(toggleColorMode);

        await user.click(screen.getByRole("button", { name: "Switch to dark mode" }));

        expect(toggleColorMode).toHaveBeenCalledOnce();
    });
});