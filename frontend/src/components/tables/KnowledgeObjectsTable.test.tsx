// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter, useLocation } from "react-router";
import KnowledgeObjectsTable from "./KnowledgeObjectsTable";
import type { KnowledgeObjectResponse } from "../../types/knowledgeObject";

vi.mock("@mui/x-data-grid", async () => ({
    DataGrid: (await import("../../test/MockDataGrid")).default
}));

const knowledgeObject: KnowledgeObjectResponse = {
    id: 15,
    mlModelId: 7,
    modelName: "Classifier",
    modelVersion: "2.1",
    mlLabel: "vehicle",
    displayName: "Vehicle",
    description: "A vehicle object"
};

function CurrentPath() {
    return <output data-testid="current-path">{useLocation().pathname}</output>;
}

afterEach(() => {
    cleanup();
});

describe("KnowledgeObjectsTable", () => {
    it("invokes row actions and opens the object's documents route", async () => {
        const user = userEvent.setup();
        const onEdit = vi.fn();
        const onDelete = vi.fn();

        render(
            <MemoryRouter initialEntries={["/knowledge-objects"]}>
                <KnowledgeObjectsTable
                    loading={false}
                    knowledgeObjects={[knowledgeObject]}
                    showMlModel
                    onEdit={onEdit}
                    onDelete={onDelete}
                />
                <CurrentPath />
            </MemoryRouter>
        );

        await user.click(screen.getByRole("button", { name: "Edit" }));
        await user.click(within(screen.getByTestId("grid-row-15")).getByRole("button", { name: "Delete" }));
        await user.click(screen.getByRole("button", { name: "Documents" }));

        expect(onEdit).toHaveBeenCalledWith(knowledgeObject);
        expect(onDelete).toHaveBeenCalledWith(knowledgeObject);
        expect(screen.getByTestId("current-path")).toHaveTextContent("/knowledge-objects/15/documents");
        expect(screen.getByText("Classifier - 2.1")).toBeInTheDocument();
    });

    it("passes selected objects to bulk edit and confirms bulk delete", async () => {
        const user = userEvent.setup();
        const onBulkEditKnowledgeObjects = vi.fn();
        const onBulkDeleteKnowledgeObjects = vi.fn();

        render(
            <MemoryRouter>
                <KnowledgeObjectsTable
                    loading={false}
                    knowledgeObjects={[knowledgeObject]}
                    showMlModel={false}
                    onEdit={vi.fn()}
                    onDelete={vi.fn()}
                    onBulkEditKnowledgeObjects={onBulkEditKnowledgeObjects}
                    onBulkDeleteKnowledgeObjects={onBulkDeleteKnowledgeObjects}
                />
            </MemoryRouter>
        );

        await user.click(screen.getByRole("checkbox", { name: "Select Vehicle" }));
        expect(screen.getByText("1 selected")).toBeInTheDocument();
        const selectionToolbar = screen.getByText("1 selected").parentElement!;
        await user.click(within(selectionToolbar).getByRole("button", { name: "Edit" }));
        expect(onBulkEditKnowledgeObjects).toHaveBeenCalledWith([knowledgeObject]);

        await user.click(within(selectionToolbar).getByRole("button", { name: "Delete" }));
        const confirmation = screen.getByRole("dialog", { name: "Delete 1 Knowledge Object?" });
        await user.click(within(confirmation).getByRole("button", { name: "Delete" }));
        expect(onBulkDeleteKnowledgeObjects).toHaveBeenCalledWith([knowledgeObject]);
    });
});