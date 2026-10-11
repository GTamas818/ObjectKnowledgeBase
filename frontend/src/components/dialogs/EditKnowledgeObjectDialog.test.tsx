// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import EditKnowledgeObjectDialog from "./EditKnowledgeObjectDialog";
import { updateKnowledgeObject } from "../../api/knowledgeObjectApi";
import { getMlModels } from "../../api/mlModelApi";

vi.mock("../../api/knowledgeObjectApi", () => ({
    updateKnowledgeObject: vi.fn()
}));

vi.mock("../../api/mlModelApi", () => ({
    getMlModels: vi.fn()
}));

const updateKnowledgeObjectMock = vi.mocked(updateKnowledgeObject);
const getMlModelsMock = vi.mocked(getMlModels);
const models = [
    { id: 7, name: "Classifier", version: "2.1", description: "Original" },
    { id: 8, name: "Detector", version: "1.4", description: "Alternative" }
];
const knowledgeObject = {
    id: 15,
    mlModelId: 7,
    modelName: "Classifier",
    modelVersion: "2.1",
    mlLabel: "vehicle",
    displayName: "Vehicle",
    description: "A vehicle object"
};

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    updateKnowledgeObjectMock.mockReset();
    getMlModelsMock.mockReset();
    getMlModelsMock.mockResolvedValue(models);
});

describe("EditKnowledgeObjectDialog", () => {
    it("loads the current model and saves edited values with the selected model", async () => {
        const user = userEvent.setup();
        const onClose = vi.fn();
        const onUpdated = vi.fn();
        const onSuccess = vi.fn();
        const onError = vi.fn();
        updateKnowledgeObjectMock.mockResolvedValue(knowledgeObject);

        render(
            <EditKnowledgeObjectDialog
                open
                model={knowledgeObject}
                onClose={onClose}
                onUpdated={onUpdated}
                onSuccess={onSuccess}
                onError={onError}
            />
        );

        const modelInput = await screen.findByRole("combobox", { name: "ML Model" });
        await waitFor(() => expect(modelInput).toHaveValue("Classifier 2.1"));
        expect(screen.getByRole("textbox", { name: "Display Name" })).toHaveValue("Vehicle");
        expect(screen.getByRole("textbox", { name: "ML Label" })).toHaveValue("vehicle");
        expect(screen.getByRole("textbox", { name: "Description" })).toHaveValue("A vehicle object");

        await user.click(modelInput);
        await user.click(await screen.findByRole("option", { name: "Detector 1.4" }));
        const nameInput = screen.getByRole("textbox", { name: "Display Name" });
        await user.clear(nameInput);
        await user.type(nameInput, "Transport vehicle");
        await user.click(screen.getByRole("button", { name: "Save" }));

        await waitFor(() => {
            expect(updateKnowledgeObjectMock).toHaveBeenCalledWith(15, {
                displayName: "Transport vehicle",
                mlLabel: "vehicle",
                description: "A vehicle object",
                mlModelId: 8
            });
        });
        expect(getMlModelsMock).toHaveBeenCalledOnce();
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
        updateKnowledgeObjectMock.mockRejectedValue(new Error("Object update failed"));
        vi.spyOn(console, "error").mockImplementation(() => {});

        render(
            <EditKnowledgeObjectDialog
                open
                model={knowledgeObject}
                onClose={onClose}
                onUpdated={onUpdated}
                onSuccess={onSuccess}
                onError={onError}
            />
        );
        await screen.findByRole("combobox", { name: "ML Model" });
        await user.click(screen.getByRole("button", { name: "Save" }));

        await waitFor(() => {
            expect(onError).toHaveBeenCalledWith("Object update failed");
        });
        expect(onUpdated).not.toHaveBeenCalled();
        expect(onSuccess).not.toHaveBeenCalled();
        expect(onClose).not.toHaveBeenCalled();
    });

    it("closes without saving when cancelled", async () => {
        const user = userEvent.setup();
        const onClose = vi.fn();

        render(
            <EditKnowledgeObjectDialog
                open
                model={knowledgeObject}
                onClose={onClose}
                onUpdated={vi.fn()}
                onSuccess={vi.fn()}
                onError={vi.fn()}
            />
        );
        await user.click(screen.getByRole("button", { name: "Cancel" }));

        expect(onClose).toHaveBeenCalledOnce();
        expect(updateKnowledgeObjectMock).not.toHaveBeenCalled();
    });
});