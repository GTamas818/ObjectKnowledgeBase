// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter, useLocation } from "react-router";
import MlModelsTable from "./MlModelsTable";
import type { MlModelResponse } from "../../types/mlModel";

vi.mock("@mui/x-data-grid", async () => ({
    DataGrid: (await import("../../test/MockDataGrid")).default
}));

const model: MlModelResponse = {
    id: 7,
    name: "Classifier",
    version: "2.1",
    description: "Image classifier"
};

function CurrentPath() {
    return <output data-testid="current-path">{useLocation().pathname}</output>;
}

afterEach(() => {
    cleanup();
});

describe("MlModelsTable", () => {
    it("calls edit and delete handlers and navigates to model knowledge objects", async () => {
        const user = userEvent.setup();
        const onEdit = vi.fn();
        const onDelete = vi.fn();

        render(
            <MemoryRouter initialEntries={["/ml-models"]}>
                <MlModelsTable
                    loading={false}
                    models={[model]}
                    onEdit={onEdit}
                    onDelete={onDelete}
                />
                <CurrentPath />
            </MemoryRouter>
        );

        await user.click(screen.getByRole("button", { name: "Edit" }));
        await user.click(screen.getByRole("button", { name: "Delete" }));
        await user.click(screen.getByRole("button", { name: "Knowledge Objects" }));

        expect(onEdit).toHaveBeenCalledWith(model);
        expect(onDelete).toHaveBeenCalledWith(model);
        expect(screen.getByTestId("current-path")).toHaveTextContent("/knowledge-objects/by-model/7");
    });
});