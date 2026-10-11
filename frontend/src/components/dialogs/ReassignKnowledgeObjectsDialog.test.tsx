// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import ReassignKnowledgeObjectsDialog from "./ReassignKnowledgeObjectsDialog";
import { getMlModels } from "../../api/mlModelApi";

vi.mock("../../api/mlModelApi", () => ({
    getMlModels: vi.fn()
}));

const getMlModelsMock = vi.mocked(getMlModels);
const models = [
    { id: 7, name: "Classifier", version: "2.1", description: null },
    { id: 8, name: "Detector", version: "1.4", description: null }
];
const knowledgeObjects = [
    {
        id: 15,
        mlModelId: 7,
        modelName: "Classifier",
        modelVersion: "2.1",
        mlLabel: "vehicle",
        displayName: "Vehicle"
    },
    {
        id: 16,
        mlModelId: 7,
        modelName: "Classifier",
        modelVersion: "2.1",
        mlLabel: "person",
        displayName: "Person"
    }
];

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    getMlModelsMock.mockReset();
    getMlModelsMock.mockResolvedValue(models);
});

describe("ReassignKnowledgeObjectsDialog", () => {
    it("shows the selected-object count and requires a target model", async () => {
        const user = userEvent.setup();
        const onConfirm = vi.fn();

        render(
            <ReassignKnowledgeObjectsDialog
                open
                knowledgeObjects={knowledgeObjects}
                onClose={vi.fn()}
                onConfirm={onConfirm}
            />
        );

        expect(screen.getByText("2 knowledge objects will be moved to a different ML model.")).toBeInTheDocument();
        const saveButton = screen.getByRole("button", { name: "Save" });
        expect(saveButton).toBeDisabled();
        await waitFor(() => expect(getMlModelsMock).toHaveBeenCalledOnce());
        await user.click(await screen.findByRole("combobox", { name: "Target ML Model" }));
        await user.click(await screen.findByRole("option", { name: "Detector 1.4" }));

        expect(saveButton).toBeEnabled();
        expect(onConfirm).not.toHaveBeenCalled();
        await user.click(saveButton);

        expect(onConfirm).toHaveBeenCalledWith(models[1]);
    });

    it("closes when cancelled without confirming a reassignment", async () => {
        const user = userEvent.setup();
        const onClose = vi.fn();
        const onConfirm = vi.fn();

        render(
            <ReassignKnowledgeObjectsDialog
                open
                knowledgeObjects={[knowledgeObjects[0]! ]}
                onClose={onClose}
                onConfirm={onConfirm}
            />
        );
        await user.click(screen.getByRole("button", { name: "Cancel" }));

        expect(onClose).toHaveBeenCalledOnce();
        expect(onConfirm).not.toHaveBeenCalled();
    });
});