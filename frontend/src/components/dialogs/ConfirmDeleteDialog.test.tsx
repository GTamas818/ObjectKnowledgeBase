// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import ConfirmDeleteDialog from "./ConfirmDeleteDialog";

afterEach(() => {
    cleanup();
});

describe("ConfirmDeleteDialog", () => {
    it("shows the title and message and calls confirm only after Delete", async () => {
        const user = userEvent.setup();
        const onCancel = vi.fn();
        const onConfirm = vi.fn();

        render(
            <ConfirmDeleteDialog
                open
                title="Delete document"
                message="This action cannot be undone."
                onCancel={onCancel}
                onConfirm={onConfirm}
            />
        );

        expect(screen.getByRole("dialog", { name: "Delete document" })).toBeInTheDocument();
        expect(screen.getByText("This action cannot be undone.")).toBeInTheDocument();
        await user.click(screen.getByRole("button", { name: "Delete" }));

        expect(onConfirm).toHaveBeenCalledOnce();
        expect(onCancel).not.toHaveBeenCalled();
    });

    it("calls cancel without confirming when Cancel is selected", async () => {
        const user = userEvent.setup();
        const onCancel = vi.fn();
        const onConfirm = vi.fn();

        render(
            <ConfirmDeleteDialog
                open
                title="Delete model"
                message="Confirm deletion?"
                onCancel={onCancel}
                onConfirm={onConfirm}
            />
        );
        await user.click(screen.getByRole("button", { name: "Cancel" }));

        expect(onCancel).toHaveBeenCalledOnce();
        expect(onConfirm).not.toHaveBeenCalled();
    });

    it("does not display content while closed", () => {
        render(
            <ConfirmDeleteDialog
                open={false}
                title="Delete model"
                message="Confirm deletion?"
                onCancel={vi.fn()}
                onConfirm={vi.fn()}
            />
        );

        expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    });
});