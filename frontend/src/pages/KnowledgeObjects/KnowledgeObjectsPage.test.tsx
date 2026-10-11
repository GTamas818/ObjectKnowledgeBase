// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import KnowledgeObjectsPage from "./KnowledgeObjectsPage";
import {
    deleteKnowledgeObject,
    getKnowledgeObjects,
    reassignKnowledgeObjects
} from "../../api/knowledgeObjectApi";
import type { KnowledgeObjectResponse } from "../../types/knowledgeObject";
import type { MlModelResponse } from "../../types/mlModel";

vi.mock("../../api/knowledgeObjectApi", () => ({
    deleteKnowledgeObject: vi.fn(),
    getKnowledgeObjects: vi.fn(),
    reassignKnowledgeObjects: vi.fn()
}));

vi.mock("../../components/tables/KnowledgeObjectsTable", () => ({
    default: ({ knowledgeObjects, onDelete, onBulkEditKnowledgeObjects, selectedIds, onSelectedIdsChange }: {
        knowledgeObjects: KnowledgeObjectResponse[];
        onDelete: (knowledgeObject: KnowledgeObjectResponse) => void;
        onBulkEditKnowledgeObjects: (items: KnowledgeObjectResponse[]) => void;
        selectedIds: { ids: Set<unknown> };
        onSelectedIdsChange: (selection: { type: "include"; ids: Set<number> }) => void;
    }) => (
        <>
            <ul>
                {knowledgeObjects.map(knowledgeObject => (
                    <li key={knowledgeObject.id}>
                        <span>{knowledgeObject.displayName}</span>
                        <button onClick={() => onDelete(knowledgeObject)}>
                            Delete {knowledgeObject.displayName}
                        </button>
                    </li>
                ))}
            </ul>
            <output data-testid="selected-count">{selectedIds.ids.size}</output>
            <button onClick={() => onBulkEditKnowledgeObjects([])}>Reassign empty selection</button>
            <button onClick={() => {
                onSelectedIdsChange({ type: "include", ids: new Set(knowledgeObjects.map(item => item.id)) });
                onBulkEditKnowledgeObjects(knowledgeObjects);
            }}>
                Reassign selected
            </button>
        </>
    )
}));

vi.mock("../../components/forms/CreateKnowledgeObjectForm", () => ({ default: () => null }));
vi.mock("../../components/dialogs/EditKnowledgeObjectDialog", () => ({ default: () => null }));
vi.mock("../../components/dialogs/ReassignKnowledgeObjectsDialog", () => ({
    default: ({ open, knowledgeObjects, onClose, onConfirm }: {
        open: boolean;
        knowledgeObjects: KnowledgeObjectResponse[];
        onClose: () => void;
        onConfirm: (model: MlModelResponse) => void;
    }) => open ? (
        <div role="dialog" aria-label="Reassign knowledge objects">
            <span>{knowledgeObjects.length} selected for reassignment</span>
            <button onClick={() => onConfirm({ id: 9, name: "Detector", version: "1.4", description: null })}>
                Confirm reassignment
            </button>
            <button onClick={onClose}>Cancel reassignment</button>
        </div>
    ) : null
}));

const getKnowledgeObjectsMock = vi.mocked(getKnowledgeObjects);
const deleteKnowledgeObjectMock = vi.mocked(deleteKnowledgeObject);
const reassignKnowledgeObjectsMock = vi.mocked(reassignKnowledgeObjects);
const knowledgeObject: KnowledgeObjectResponse = {
    id: 15,
    mlModelId: 7,
    modelName: "Classifier",
    modelVersion: "2.1",
    mlLabel: "vehicle",
    displayName: "Vehicle",
    description: "A vehicle object"
};
const secondKnowledgeObject: KnowledgeObjectResponse = {
    ...knowledgeObject,
    id: 16,
    mlLabel: "person",
    displayName: "Person"
};

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    getKnowledgeObjectsMock.mockReset();
    deleteKnowledgeObjectMock.mockReset();
    reassignKnowledgeObjectsMock.mockReset();
    getKnowledgeObjectsMock.mockResolvedValue([knowledgeObject]);
    deleteKnowledgeObjectMock.mockResolvedValue(undefined);
    reassignKnowledgeObjectsMock.mockResolvedValue([knowledgeObject, secondKnowledgeObject]);
});

describe("KnowledgeObjectsPage", () => {
    it("cancels deletion without calling the API", async () => {
        const user = userEvent.setup();
        render(<KnowledgeObjectsPage />);

        await user.click(await screen.findByRole("button", { name: "Delete Vehicle" }));
        const confirmation = screen.getByRole("dialog", { name: "Delete Knowledge Object" });
        expect(within(confirmation).getByText('Are you sure you want to delete the knowledge object "Vehicle"?'))
            .toBeInTheDocument();
        await user.click(within(confirmation).getByRole("button", { name: "Cancel" }));

        expect(deleteKnowledgeObjectMock).not.toHaveBeenCalled();
        await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    });

    it("deletes a confirmed knowledge object, reloads the list, and shows success", async () => {
        const user = userEvent.setup();
        getKnowledgeObjectsMock.mockResolvedValueOnce([knowledgeObject]).mockResolvedValueOnce([]);
        render(<KnowledgeObjectsPage />);

        await user.click(await screen.findByRole("button", { name: "Delete Vehicle" }));
        const confirmation = screen.getByRole("dialog", { name: "Delete Knowledge Object" });
        await user.click(within(confirmation).getByRole("button", { name: "Delete" }));

        await waitFor(() => {
            expect(deleteKnowledgeObjectMock).toHaveBeenCalledWith(15);
            expect(getKnowledgeObjectsMock).toHaveBeenCalledTimes(2);
        });
        expect(await screen.findByRole("alert")).toHaveTextContent("Knowledge object deleted successfully.");
        expect(screen.queryByText("Vehicle")).not.toBeInTheDocument();
    });

    it("shows an error and closes the confirmation when deletion fails", async () => {
        const user = userEvent.setup();
        deleteKnowledgeObjectMock.mockRejectedValue(new Error("Object is in use"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        render(<KnowledgeObjectsPage />);

        await user.click(await screen.findByRole("button", { name: "Delete Vehicle" }));
        const confirmation = screen.getByRole("dialog", { name: "Delete Knowledge Object" });
        await user.click(within(confirmation).getByRole("button", { name: "Delete" }));

        expect(await screen.findByRole("alert")).toHaveTextContent("Failed to delete knowledge object: Object is in use");
        await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
        expect(getKnowledgeObjectsMock).toHaveBeenCalledOnce();
    });

    it("reassigns selected objects, refreshes the list, and clears selection", async () => {
        const user = userEvent.setup();
        getKnowledgeObjectsMock.mockResolvedValueOnce([knowledgeObject, secondKnowledgeObject]).mockResolvedValueOnce([]);
        render(<KnowledgeObjectsPage />);

        await screen.findByText("Person");
        await user.click(screen.getByRole("button", { name: "Reassign selected" }));
        const dialog = screen.getByRole("dialog", { name: "Reassign knowledge objects" });
        expect(within(dialog).getByText("2 selected for reassignment")).toBeInTheDocument();
        await user.click(within(dialog).getByRole("button", { name: "Confirm reassignment" }));

        await waitFor(() => {
            expect(reassignKnowledgeObjectsMock).toHaveBeenCalledWith({ ids: [15, 16], targetModelId: 9 });
            expect(getKnowledgeObjectsMock).toHaveBeenCalledTimes(2);
        });
        expect(await screen.findByRole("alert")).toHaveTextContent("2 knowledge objects reassigned successfully.");
        expect(screen.getByTestId("selected-count")).toHaveTextContent("0");
        expect(screen.queryByText("Vehicle")).not.toBeInTheDocument();
    });

    it("reports reassignment errors, closes the dialog, and retains the selected items", async () => {
        const user = userEvent.setup();
        reassignKnowledgeObjectsMock.mockRejectedValue(new Error("Target model unavailable"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        render(<KnowledgeObjectsPage />);

        await screen.findByText("Vehicle");
        await user.click(screen.getByRole("button", { name: "Reassign selected" }));
        const dialog = screen.getByRole("dialog", { name: "Reassign knowledge objects" });
        await user.click(within(dialog).getByRole("button", { name: "Confirm reassignment" }));

        expect(await screen.findByRole("alert")).toHaveTextContent(
            "Failed to reassign selected knowledge objects: Target model unavailable"
        );
        await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
        expect(getKnowledgeObjectsMock).toHaveBeenCalledOnce();
        expect(screen.getByText("Vehicle")).toBeInTheDocument();
        expect(screen.getByTestId("selected-count")).toHaveTextContent("1");
    });

    it("does not open reassignment or call the API for an empty selection", async () => {
        const user = userEvent.setup();
        render(<KnowledgeObjectsPage />);

        await screen.findByText("Vehicle");
        await user.click(screen.getByRole("button", { name: "Reassign empty selection" }));

        expect(screen.queryByRole("dialog", { name: "Reassign knowledge objects" })).not.toBeInTheDocument();
        expect(reassignKnowledgeObjectsMock).not.toHaveBeenCalled();
    });
});