// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import CreateMlModelForm from "./CreateMlModelForm";
import { createMlModel } from "../../api/mlModelApi";

vi.mock("../../api/mlModelApi", () => ({
    createMlModel: vi.fn()
}));

const createMlModelMock = vi.mocked(createMlModel);

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    createMlModelMock.mockReset();
});

describe("CreateMlModelForm", () => {
    it("submits entered values, clears the form, and calls success callbacks", async () => {
        const user = userEvent.setup();
        const onCreated = vi.fn();
        const onSuccess = vi.fn();
        const onError = vi.fn();
        createMlModelMock.mockResolvedValue({
            id: 7,
            name: "Classifier",
            version: "2.1",
            description: "Image classifier"
        });

        render(<CreateMlModelForm onCreated={onCreated} onSuccess={onSuccess} onError={onError} />);

        await user.type(screen.getByRole("textbox", { name: "Name" }), "Classifier");
        await user.type(screen.getByRole("textbox", { name: "Version" }), "2.1");
        await user.type(screen.getByRole("textbox", { name: "Description" }), "Image classifier");
        await user.click(screen.getByRole("button", { name: "Create" }));

        await waitFor(() => {
            expect(createMlModelMock).toHaveBeenCalledWith({
                name: "Classifier",
                version: "2.1",
                description: "Image classifier"
            });
        });
        expect(screen.getByRole("textbox", { name: "Name" })).toHaveValue("");
        expect(screen.getByRole("textbox", { name: "Version" })).toHaveValue("");
        expect(screen.getByRole("textbox", { name: "Description" })).toHaveValue("");
        expect(onCreated).toHaveBeenCalledOnce();
        expect(onSuccess).toHaveBeenCalledOnce();
        expect(onError).not.toHaveBeenCalled();
    });

    it("reports a creation error and does not call success callbacks", async () => {
        const user = userEvent.setup();
        const onCreated = vi.fn();
        const onSuccess = vi.fn();
        const onError = vi.fn();
        createMlModelMock.mockRejectedValue(new Error("Model name already exists"));
        vi.spyOn(console, "error").mockImplementation(() => {});

        render(<CreateMlModelForm onCreated={onCreated} onSuccess={onSuccess} onError={onError} />);

        await user.type(screen.getByRole("textbox", { name: "Name" }), "Classifier");
        await user.type(screen.getByRole("textbox", { name: "Version" }), "2.1");
        fireEvent.submit(screen.getByRole("button", { name: "Create" }).closest("form")!);

        await waitFor(() => {
            expect(onError).toHaveBeenCalledWith("Model name already exists");
        });
        expect(onCreated).not.toHaveBeenCalled();
        expect(onSuccess).not.toHaveBeenCalled();
    });
});