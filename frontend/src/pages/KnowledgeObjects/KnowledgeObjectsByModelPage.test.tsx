// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import KnowledgeObjectsByModelPage from "./KnowledgeObjectsByModelPage";
import {
    deleteKnowledgeObjects,
    getKnowledgeObjectsByModel,
    reassignKnowledgeObjects
} from "../../api/knowledgeObjectApi";
import { getMlModels } from "../../api/mlModelApi";
import type { KnowledgeObjectResponse } from "../../types/knowledgeObject";
import type { MlModelResponse } from "../../types/mlModel";

vi.mock("../../api/knowledgeObjectApi", () => ({
    deleteKnowledgeObject: vi.fn(),
    deleteKnowledgeObjects: vi.fn(),
    getKnowledgeObjectsByModel: vi.fn(),
    reassignKnowledgeObjects: vi.fn()
}));

vi.mock("../../api/mlModelApi", () => ({ getMlModels: vi.fn() }));

vi.mock("../../components/tables/KnowledgeObjectsTable", () => ({
    default: ({ knowledgeObjects, onBulkEditKnowledgeObjects, onBulkDeleteKnowledgeObjects }: {
        knowledgeObjects: KnowledgeObjectResponse[];
        onBulkEditKnowledgeObjects: (items: KnowledgeObjectResponse[]) => void;
        onBulkDeleteKnowledgeObjects: (items: KnowledgeObjectResponse[]) => void;
    }) => (
        <div>
            <ul>{knowledgeObjects.map(item => <li key={item.id}>{item.displayName}</li>)}</ul>
            <button onClick={() => onBulkEditKnowledgeObjects(knowledgeObjects)}>Reassign selected</button>
            <button onClick={() => onBulkDeleteKnowledgeObjects(knowledgeObjects)}>Delete selected</button>
        </div>
    )
}));

vi.mock("../../components/dialogs/EditKnowledgeObjectDialog", () => ({ default: () => null }));

const getKnowledgeObjectsByModelMock = vi.mocked(getKnowledgeObjectsByModel);
const getMlModelsMock = vi.mocked(getMlModels);
const reassignKnowledgeObjectsMock = vi.mocked(reassignKnowledgeObjects);
const deleteKnowledgeObjectsMock = vi.mocked(deleteKnowledgeObjects);
const models: MlModelResponse[] = [
    { id: 7, name: "Classifier", version: "2.1", description: null },
    { id: 9, name: "Detector", version: "1.4", description: null }
];
const knowledgeObjects: KnowledgeObjectResponse[] = [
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

function renderPage() {
    return render(
        <MemoryRouter initialEntries={["/knowledge-objects/by-model/7"]}>
            <Routes>
                <Route path="/knowledge-objects/by-model/:modelId" element={<KnowledgeObjectsByModelPage />} />
            </Routes>
        </MemoryRouter>
    );
}

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    getKnowledgeObjectsByModelMock.mockReset();
    getMlModelsMock.mockReset();
    reassignKnowledgeObjectsMock.mockReset();
    deleteKnowledgeObjectsMock.mockReset();
    getKnowledgeObjectsByModelMock.mockResolvedValue(knowledgeObjects);
    getMlModelsMock.mockResolvedValue(models);
    reassignKnowledgeObjectsMock.mockResolvedValue(knowledgeObjects);
    deleteKnowledgeObjectsMock.mockResolvedValue(undefined);
});

describe("KnowledgeObjectsByModelPage", () => {
    it("reassigns the selected objects to a target model and refreshes the list", async () => {
        const user = userEvent.setup();
        renderPage();

        expect(await screen.findByText("Showing objects for model: Classifier 2.1")).toBeInTheDocument();
        await user.click(screen.getByRole("button", { name: "Reassign selected" }));
        await user.click(await screen.findByRole("combobox", { name: "Target ML Model" }));
        await user.click(await screen.findByRole("option", { name: "Detector 1.4" }));
        await user.click(screen.getByRole("button", { name: "Save" }));

        await waitFor(() => {
            expect(reassignKnowledgeObjectsMock).toHaveBeenCalledWith({
                ids: [15, 16],
                targetModelId: 9
            });
            expect(getKnowledgeObjectsByModelMock).toHaveBeenCalledTimes(2);
        });
        expect(await screen.findByRole("alert")).toHaveTextContent("2 knowledge objects reassigned successfully.");
    });

    it("bulk deletes the selected objects, refreshes the list, and reports success", async () => {
        const user = userEvent.setup();
        getKnowledgeObjectsByModelMock.mockResolvedValueOnce(knowledgeObjects).mockResolvedValueOnce([]);
        renderPage();

        await screen.findByText("Vehicle");
        await user.click(screen.getByRole("button", { name: "Delete selected" }));

        await waitFor(() => {
            expect(deleteKnowledgeObjectsMock).toHaveBeenCalledWith([15, 16]);
            expect(getKnowledgeObjectsByModelMock).toHaveBeenCalledTimes(2);
        });
        expect(await screen.findByRole("alert")).toHaveTextContent("2 knowledge objects deleted successfully.");
        expect(screen.queryByText("Vehicle")).not.toBeInTheDocument();
    });

    it("shows reassignment errors, closes the dialog, and keeps the current list", async () => {
        const user = userEvent.setup();
        reassignKnowledgeObjectsMock.mockRejectedValue(new Error("Target model is unavailable"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        renderPage();

        await screen.findByText("Vehicle");
        await user.click(screen.getByRole("button", { name: "Reassign selected" }));
        await user.click(await screen.findByRole("combobox", { name: "Target ML Model" }));
        await user.click(await screen.findByRole("option", { name: "Detector 1.4" }));
        await user.click(screen.getByRole("button", { name: "Save" }));

        expect(await screen.findByRole("alert")).toHaveTextContent(
            "Failed to reassign selected knowledge objects: Target model is unavailable"
        );
        await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
        expect(getKnowledgeObjectsByModelMock).toHaveBeenCalledOnce();
        expect(screen.getByText("Vehicle")).toBeInTheDocument();
    });

    it("shows bulk-delete errors without reloading or removing the current objects", async () => {
        const user = userEvent.setup();
        deleteKnowledgeObjectsMock.mockRejectedValue(new Error("One object is still referenced"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        renderPage();

        await screen.findByText("Vehicle");
        await user.click(screen.getByRole("button", { name: "Delete selected" }));

        expect(await screen.findByRole("alert")).toHaveTextContent(
            "Failed to delete selected knowledge objects: One object is still referenced"
        );
        expect(getKnowledgeObjectsByModelMock).toHaveBeenCalledOnce();
        expect(screen.getByText("Vehicle")).toBeInTheDocument();
        expect(screen.getByText("Person")).toBeInTheDocument();
    });
});