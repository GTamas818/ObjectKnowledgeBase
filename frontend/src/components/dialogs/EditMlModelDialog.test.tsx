// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import EditMlModelDialog from "./EditMlModelDialog";
import { updateMlModel } from "../../api/mlModelApi";

vi.mock("../../api/mlModelApi", () => ({
    updateMlModel: vi.fn()
}));

const updateMlModelMock = vi.mocked(updateMlModel);
const model = {
    id: 7,
    name: "Classifier",
    version: "2.1",
    description: "Image classifier"
};

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    updateMlModelMock.mockReset();
});

describe("EditMlModelDialog", () => {
    it("shows the current values and saves edits before notifying callbacks", async () => {
        const user = userEvent.setup();
        const onClose = vi.fn();
        const onUpdated = vi.fn();
        const onSuccess = vi.fn();
        const onError = vi.fn();
        updateMlModelMock.mockResolvedValue(model);

        render(
            <EditMlModelDialog
                open
                model={model}
                onClose={onClose}
                onUpdated={onUpdated}
                onSuccess={onSuccess}
                onError={onError}
            />
        );

        const nameInput = screen.getByRole("textbox", { name: "Name" });
        expect(nameInput).toHaveValue("Classifier");
        expect(screen.getByRole("textbox", { name: "Version" })).toHaveValue("2.1");
        expect(screen.getByRole("textbox", { name: "Description" })).toHaveValue("Image classifier");

        await user.clear(nameInput);
        await user.type(nameInput, "Updated classifier");
        await user.click(screen.getByRole("button", { name: "Save" }));

        await waitFor(() => {
            expect(updateMlModelMock).toHaveBeenCalledWith(7, {
                name: "Updated classifier",
                version: "2.1",
                description: "Image classifier"
            });
        });
        expect(onUpdated).toHaveBeenCalledOnce();
        expect(onSuccess).toHaveBeenCalledOnce();
        expect(onClose).toHaveBeenCalledOnce();
        expect(onError).not.toHaveBeenCalled();
    });

    it("reports save errors without calling success callbacks", async () => {
        const user = userEvent.setup();
        const onClose = vi.fn();
        const onUpdated = vi.fn();
        const onSuccess = vi.fn();
        const onError = vi.fn();
        updateMlModelMock.mockRejectedValue(new Error("Update rejected"));
        vi.spyOn(console, "error").mockImplementation(() => {});

        render(
            <EditMlModelDialog
                open
                model={model}
                onClose={onClose}
                onUpdated={onUpdated}
                onSuccess={onSuccess}
                onError={onError}
            />
        );
        await user.click(screen.getByRole("button", { name: "Save" }));

        await waitFor(() => {
            expect(onError).toHaveBeenCalledWith("Update rejected");
        });
        expect(onUpdated).not.toHaveBeenCalled();
        expect(onSuccess).not.toHaveBeenCalled();
        expect(onClose).not.toHaveBeenCalled();
    });

    it("closes without saving when cancelled", async () => {
        const user = userEvent.setup();
        const onClose = vi.fn();

        render(
            <EditMlModelDialog
                open
                model={model}
                onClose={onClose}
                onUpdated={vi.fn()}
                onSuccess={vi.fn()}
                onError={vi.fn()}
            />
        );
        await user.click(screen.getByRole("button", { name: "Cancel" }));

        expect(onClose).toHaveBeenCalledOnce();
        expect(updateMlModelMock).not.toHaveBeenCalled();
    });
});