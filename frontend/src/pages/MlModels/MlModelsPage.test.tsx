// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import MlModelsPage from "./MlModelsPage";
import { deleteMlModel, getMlModels } from "../../api/mlModelApi";
import type { MlModelResponse } from "../../types/mlModel";

vi.mock("../../api/mlModelApi", () => ({
    deleteMlModel: vi.fn(),
    getMlModels: vi.fn()
}));

vi.mock("../../components/tables/MlModelsTable", () => ({
    default: ({ models, onDelete }: {
        models: MlModelResponse[];
        onDelete: (model: MlModelResponse) => void;
    }) => (
        <ul>
            {models.map(model => (
                <li key={model.id}>
                    <span>{model.name}</span>
                    <button onClick={() => onDelete(model)}>Delete {model.name}</button>
                </li>
            ))}
        </ul>
    )
}));

vi.mock("../../components/forms/CreateMlModelForm", () => ({ default: () => null }));
vi.mock("../../components/dialogs/EditMlModelDialog", () => ({ default: () => null }));

const getMlModelsMock = vi.mocked(getMlModels);
const deleteMlModelMock = vi.mocked(deleteMlModel);
const model: MlModelResponse = {
    id: 7,
    name: "Classifier",
    version: "2.1",
    description: "Image classifier"
};

afterEach(() => {
    cleanup();
});

beforeEach(() => {
    getMlModelsMock.mockReset();
    deleteMlModelMock.mockReset();
    getMlModelsMock.mockResolvedValue([model]);
    deleteMlModelMock.mockResolvedValue(undefined);
});

describe("MlModelsPage", () => {
    it("loads models and deletes only after confirmation, then refreshes the list", async () => {
        const user = userEvent.setup();
        getMlModelsMock.mockResolvedValueOnce([model]).mockResolvedValueOnce([]);

        render(<MlModelsPage />);

        expect(await screen.findByText("Classifier")).toBeInTheDocument();
        expect(getMlModelsMock).toHaveBeenCalledOnce();
        await user.click(screen.getByRole("button", { name: "Delete Classifier" }));

        const confirmation = screen.getByRole("dialog", { name: "Delete ML Model" });
        expect(within(confirmation).getByText('Are you sure you want to delete the model "Classifier"?'))
            .toBeInTheDocument();
        expect(deleteMlModelMock).not.toHaveBeenCalled();

        await user.click(within(confirmation).getByRole("button", { name: "Delete" }));

        await waitFor(() => {
            expect(deleteMlModelMock).toHaveBeenCalledWith(7);
            expect(getMlModelsMock).toHaveBeenCalledTimes(2);
        });
        expect(await screen.findByRole("alert")).toHaveTextContent("ML model deleted successfully.");
        expect(screen.queryByText("Classifier")).not.toBeInTheDocument();
    });

    it("does not call delete when deletion is cancelled", async () => {
        const user = userEvent.setup();
        render(<MlModelsPage />);

        await user.click(await screen.findByRole("button", { name: "Delete Classifier" }));
        const confirmation = screen.getByRole("dialog", { name: "Delete ML Model" });
        await user.click(within(confirmation).getByRole("button", { name: "Cancel" }));

        expect(deleteMlModelMock).not.toHaveBeenCalled();
        await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    });
});