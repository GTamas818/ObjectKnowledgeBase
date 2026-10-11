// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import CreateKnowledgeObjectForm from "./CreateKnowledgeObjectForm";
import { createKnowledgeObject } from "../../api/knowledgeObjectApi";
import { getMlModels } from "../../api/mlModelApi";

vi.mock("../../api/knowledgeObjectApi", () => ({
    createKnowledgeObject: vi.fn()
}));

vi.mock("../../api/mlModelApi", () => ({
    getMlModels: vi.fn()
}));

const createKnowledgeObjectMock = vi.mocked(createKnowledgeObject);
const getMlModelsMock = vi.mocked(getMlModels);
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
    createKnowledgeObjectMock.mockReset();
    getMlModelsMock.mockReset();
    getMlModelsMock.mockResolvedValue([model]);
});

describe("CreateKnowledgeObjectForm", () => {
    it("loads models and creates an object with the selected model and entered values", async () => {
        const user = userEvent.setup();
        const onCreated = vi.fn();
        const onSuccess = vi.fn();
        const onError = vi.fn();
        createKnowledgeObjectMock.mockResolvedValue({
            id: 15,
            mlModelId: model.id,
            modelName: model.name,
            modelVersion: model.version,
            mlLabel: "vehicle",
            displayName: "Vehicle",
            description: "A vehicle object"
        });

        render(<CreateKnowledgeObjectForm onCreated={onCreated} onSuccess={onSuccess} onError={onError} />);

        const modelInput = await screen.findByRole("combobox", { name: "ML Model" });
        await user.click(modelInput);
        await user.click(await screen.findByRole("option", { name: "Classifier 2.1" }));
        await user.type(screen.getByRole("textbox", { name: "Display Name" }), "Vehicle");
        await user.type(screen.getByRole("textbox", { name: "ML Label" }), "vehicle");
        await user.type(screen.getByRole("textbox", { name: "Description" }), "A vehicle object");
        await user.click(screen.getByRole("button", { name: "Create" }));

        await waitFor(() => {
            expect(createKnowledgeObjectMock).toHaveBeenCalledWith({
                displayName: "Vehicle",
                mlLabel: "vehicle",
                description: "A vehicle object",
                mlModelId: 7
            });
        });
        expect(getMlModelsMock).toHaveBeenCalledOnce();
        expect(screen.getByRole("textbox", { name: "Display Name" })).toHaveValue("");
        expect(screen.getByRole("textbox", { name: "ML Label" })).toHaveValue("");
        expect(screen.getByRole("textbox", { name: "Description" })).toHaveValue("");
        expect(modelInput).toHaveValue("");
        expect(onCreated).toHaveBeenCalledOnce();
        expect(onSuccess).toHaveBeenCalledOnce();
        expect(onError).not.toHaveBeenCalled();
    });

    it("does not create an object when no model is selected", async () => {
        const onCreated = vi.fn();
        const onSuccess = vi.fn();
        const onError = vi.fn();

        render(<CreateKnowledgeObjectForm onCreated={onCreated} onSuccess={onSuccess} onError={onError} />);

        await screen.findByRole("combobox", { name: "ML Model" });
        fireEvent.submit(screen.getByRole("button", { name: "Create" }).closest("form")!);

        expect(createKnowledgeObjectMock).not.toHaveBeenCalled();
        expect(onCreated).not.toHaveBeenCalled();
        expect(onSuccess).not.toHaveBeenCalled();
        expect(onError).not.toHaveBeenCalled();
    });

    it("reports a creation error and does not call success callbacks", async () => {
        const user = userEvent.setup();
        const onCreated = vi.fn();
        const onSuccess = vi.fn();
        const onError = vi.fn();
        createKnowledgeObjectMock.mockRejectedValue(new Error("Invalid ML label"));
        vi.spyOn(console, "error").mockImplementation(() => {});

        render(<CreateKnowledgeObjectForm onCreated={onCreated} onSuccess={onSuccess} onError={onError} />);

        const modelInput = await screen.findByRole("combobox", { name: "ML Model" });
        await user.click(modelInput);
        await user.click(await screen.findByRole("option", { name: "Classifier 2.1" }));
        await user.type(screen.getByRole("textbox", { name: "Display Name" }), "Vehicle");
        await user.type(screen.getByRole("textbox", { name: "ML Label" }), "invalid");
        fireEvent.submit(screen.getByRole("button", { name: "Create" }).closest("form")!);

        await waitFor(() => {
            expect(onError).toHaveBeenCalledWith("Invalid ML label");
        });
        expect(onCreated).not.toHaveBeenCalled();
        expect(onSuccess).not.toHaveBeenCalled();
    });
});