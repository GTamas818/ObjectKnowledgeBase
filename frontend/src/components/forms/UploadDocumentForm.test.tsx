// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { act, cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import UploadDocumentForm from "./UploadDocumentForm";
import { uploadDocument } from "../../api/documentApi";

vi.mock("../../api/documentApi", () => ({
    uploadDocument: vi.fn()
}));

const uploadDocumentMock = vi.mocked(uploadDocument);
const uploadedDocument = {
    id: 12,
    knowledgeObjectId: 4,
    knowledgeObjectName: "Sample object",
    fileName: "report.pdf",
    contentType: "application/pdf",
    fileSize: 2048,
    uploadedAt: "2026-10-09T12:00:00Z"
};

function createFile(name: string, content = "file content") {
    return new File([content], name, { type: "application/pdf" });
}

function renderUploadForm() {
    const callbacks = {
        onUploaded: vi.fn(),
        onSuccess: vi.fn(),
        onError: vi.fn()
    };

    const result = render(
        <UploadDocumentForm knowledgeObjectId={4} {...callbacks} />
    );

    return { ...result, callbacks };
}

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    uploadDocumentMock.mockReset();
});

describe("UploadDocumentForm", () => {
    it("keeps upload disabled when no files are selected", async () => {
        renderUploadForm();

        const uploadButton = screen.getByRole("button", { name: "Upload" });
        expect(uploadButton).toBeDisabled();
        expect(uploadDocumentMock).not.toHaveBeenCalled();
    });

    it("adds selected and dropped files and lets the user remove a file", async () => {
        const user = userEvent.setup();
        const { container } = renderUploadForm();
        const selectedFile = createFile("selected.pdf");
        const droppedFile = createFile("dropped.pdf");
        const fileInput = container.querySelector<HTMLInputElement>('input[type="file"]');

        expect(fileInput).not.toBeNull();
        fireEvent.change(fileInput!, { target: { files: [selectedFile] } });
        fireEvent.drop(screen.getByText("Drag & Drop files here").parentElement!, {
            dataTransfer: { files: [droppedFile] }
        });

        expect(screen.getByText("selected.pdf")).toBeInTheDocument();
        expect(screen.getByText("dropped.pdf")).toBeInTheDocument();
        expect(screen.getByRole("button", { name: "Upload" })).toBeEnabled();

        const selectedFileRow = screen.getByText("selected.pdf").closest("li");
        expect(selectedFileRow).not.toBeNull();
        await user.click(within(selectedFileRow!).getByRole("button"));

        expect(screen.queryByText("selected.pdf")).not.toBeInTheDocument();
        expect(screen.getByText("dropped.pdf")).toBeInTheDocument();
    });

    it("reports progress while uploading and disables changes until completion", async () => {
        const user = userEvent.setup();
        const { container, callbacks } = renderUploadForm();
        const file = createFile("report.pdf");
        const fileInput = container.querySelector<HTMLInputElement>('input[type="file"]');
        let finishUpload!: (document: typeof uploadedDocument) => void;

        uploadDocumentMock.mockImplementation((_id, _files, onProgress) => {
            onProgress?.(62);
            return new Promise(resolve => {
                finishUpload = resolve;
            });
        });
        fireEvent.change(fileInput!, { target: { files: [file] } });
        await user.click(screen.getByRole("button", { name: "Upload" }));

        expect(screen.getByRole("button", { name: "Uploading..." })).toBeDisabled();
        expect(screen.getByRole("progressbar")).toHaveAttribute("aria-valuenow", "62");
        expect(within(screen.getByRole("listitem")).getByRole("button")).toBeDisabled();
        expect(uploadDocumentMock).toHaveBeenCalledWith(4, [file], expect.any(Function));
        expect(callbacks.onUploaded).not.toHaveBeenCalled();

        await act(async () => {
            finishUpload(uploadedDocument);
        });

        expect(callbacks.onUploaded).toHaveBeenCalledOnce();
        expect(callbacks.onSuccess).toHaveBeenCalledWith(1);
    });

    it("clears selected files and reports the uploaded count after success", async () => {
        const user = userEvent.setup();
        const { container, callbacks } = renderUploadForm();
        const files = [createFile("first.pdf"), createFile("second.pdf")];
        const fileInput = container.querySelector<HTMLInputElement>('input[type="file"]');
        uploadDocumentMock.mockImplementation(async (_id, _files, onProgress) => {
            onProgress?.(100);
            return uploadedDocument;
        });
        fireEvent.change(fileInput!, { target: { files } });

        await user.click(screen.getByRole("button", { name: "Upload" }));

        await waitFor(() => {
            expect(callbacks.onSuccess).toHaveBeenCalledWith(2);
        });
        expect(uploadDocumentMock).toHaveBeenCalledWith(4, files, expect.any(Function));
        expect(callbacks.onUploaded).toHaveBeenCalledOnce();
        expect(callbacks.onError).not.toHaveBeenCalled();
        expect(screen.queryByText("first.pdf")).not.toBeInTheDocument();
        expect(screen.queryByText("second.pdf")).not.toBeInTheDocument();
        expect(screen.getByText("No files selected yet")).toBeInTheDocument();
        expect(screen.getByRole("button", { name: "Upload" })).toBeDisabled();
    });

    it("reports an upload error and keeps files selected for retry", async () => {
        const user = userEvent.setup();
        const { container, callbacks } = renderUploadForm();
        const files = [createFile("first.pdf"), createFile("second.pdf")];
        const fileInput = container.querySelector<HTMLInputElement>('input[type="file"]');
        uploadDocumentMock.mockRejectedValue(new Error("Storage unavailable"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        fireEvent.change(fileInput!, { target: { files } });

        await user.click(screen.getByRole("button", { name: "Upload" }));

        await waitFor(() => {
            expect(callbacks.onError).toHaveBeenCalledWith(2, "Storage unavailable");
        });
        expect(callbacks.onUploaded).not.toHaveBeenCalled();
        expect(callbacks.onSuccess).not.toHaveBeenCalled();
        expect(screen.getByText("first.pdf")).toBeInTheDocument();
        expect(screen.getByText("second.pdf")).toBeInTheDocument();
        expect(screen.getByRole("button", { name: "Upload" })).toBeEnabled();
        expect(screen.getByRole("progressbar")).toHaveAttribute("aria-valuenow", "0");
    });
});