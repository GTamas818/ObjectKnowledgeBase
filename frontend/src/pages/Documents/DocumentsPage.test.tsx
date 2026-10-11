// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import DocumentsPage from "./DocumentsPage";
import { downloadDocument, downloadDocuments, getDocuments } from "../../api/documentApi";
import type { DocumentResponse } from "../../types/document";

vi.mock("../../api/documentApi", () => ({
    downloadDocument: vi.fn(),
    downloadDocuments: vi.fn(),
    getDocuments: vi.fn()
}));

vi.mock("../../components/tables/DocumentsTable", () => ({
    default: ({ documents, onPreviewDocument, onDownloadDocument, onBulkDownloadDocuments }: {
        documents: DocumentResponse[];
        onPreviewDocument: (document: DocumentResponse) => void;
        onDownloadDocument: (document: DocumentResponse) => void;
        onBulkDownloadDocuments: (documents: DocumentResponse[]) => void;
    }) => (
        <>
            <ul>
                {documents.map(document => (
                    <li key={document.id}>
                        <span>{document.fileName}</span>
                        <button onClick={() => onPreviewDocument(document)}>Preview {document.fileName}</button>
                        <button onClick={() => onDownloadDocument(document)}>Download {document.fileName}</button>
                    </li>
                ))}
            </ul>
            <button onClick={() => onBulkDownloadDocuments(documents)}>Bulk download</button>
            <button onClick={() => onBulkDownloadDocuments([])}>Bulk download empty</button>
        </>
    )
}));

vi.mock("../../components/dialogs/DocumentPreviewDialog", () => ({
    default: ({ open, document }: { open: boolean; document: DocumentResponse | null }) =>
        open ? <div role="dialog">Previewing {document?.fileName}</div> : null
}));

const getDocumentsMock = vi.mocked(getDocuments);
const downloadDocumentMock = vi.mocked(downloadDocument);
const downloadDocumentsMock = vi.mocked(downloadDocuments);
const documentRecord: DocumentResponse = {
    id: 12,
    knowledgeObjectId: 4,
    knowledgeObjectName: "Sample object",
    fileName: "report.pdf",
    contentType: "application/pdf",
    fileSize: 2048,
    uploadedAt: "2026-10-09T12:00:00Z"
};
const secondDocument: DocumentResponse = {
    ...documentRecord,
    id: 13,
    fileName: "summary.pdf"
};

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    getDocumentsMock.mockReset();
    downloadDocumentMock.mockReset();
    downloadDocumentsMock.mockReset();
    getDocumentsMock.mockResolvedValue([documentRecord]);
    downloadDocumentMock.mockResolvedValue(undefined);
    downloadDocumentsMock.mockResolvedValue(undefined);
});

describe("DocumentsPage", () => {
    it("loads documents and wires preview and successful download actions", async () => {
        const user = userEvent.setup();
        render(<DocumentsPage />);

        expect(await screen.findByText("report.pdf")).toBeInTheDocument();
        expect(getDocumentsMock).toHaveBeenCalledOnce();

        await user.click(screen.getByRole("button", { name: "Preview report.pdf" }));
        expect(screen.getByRole("dialog")).toHaveTextContent("Previewing report.pdf");

        await user.click(screen.getByRole("button", { name: "Download report.pdf" }));
        await waitFor(() => expect(downloadDocumentMock).toHaveBeenCalledWith(12));
        expect(await screen.findByRole("alert")).toHaveTextContent("Download started.");
    });

    it("shows an error message when a document download fails", async () => {
        const user = userEvent.setup();
        downloadDocumentMock.mockRejectedValue(new Error("File unavailable"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        render(<DocumentsPage />);

        await user.click(await screen.findByRole("button", { name: "Download report.pdf" }));

        expect(await screen.findByRole("alert")).toHaveTextContent("Failed to download document: File unavailable");
    });

    it("downloads all documents in bulk and reports the selected count", async () => {
        const user = userEvent.setup();
        getDocumentsMock.mockResolvedValue([documentRecord, secondDocument]);
        render(<DocumentsPage />);

        await screen.findByText("summary.pdf");
        await user.click(screen.getByRole("button", { name: "Bulk download" }));

        await waitFor(() => expect(downloadDocumentsMock).toHaveBeenCalledWith([12, 13]));
        expect(await screen.findByRole("alert")).toHaveTextContent("Download started for 2 documents.");
    });

    it("reports bulk download failures", async () => {
        const user = userEvent.setup();
        downloadDocumentsMock.mockRejectedValue(new Error("Archive generation failed"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        render(<DocumentsPage />);

        await user.click(await screen.findByRole("button", { name: "Bulk download" }));

        expect(await screen.findByRole("alert")).toHaveTextContent(
            "Failed to download selected documents: Archive generation failed"
        );
    });

    it("skips bulk download when there are no documents", async () => {
        const user = userEvent.setup();
        render(<DocumentsPage />);

        await user.click(screen.getByRole("button", { name: "Bulk download empty" }));

        expect(downloadDocumentsMock).not.toHaveBeenCalled();
        expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    });
});