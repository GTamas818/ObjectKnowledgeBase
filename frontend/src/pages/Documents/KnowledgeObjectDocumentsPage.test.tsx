// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import KnowledgeObjectDocumentsPage from "./KnowledgeObjectDocumentsPage";
import {
    deleteDocument,
    deleteDocuments,
    downloadDocuments,
    getDocumentsByKnowledgeObject
} from "../../api/documentApi";
import { getKnowledgeObjects } from "../../api/knowledgeObjectApi";
import type { DocumentResponse } from "../../types/document";

vi.mock("../../api/documentApi", () => ({
    deleteDocument: vi.fn(),
    deleteDocuments: vi.fn(),
    downloadDocument: vi.fn(),
    downloadDocuments: vi.fn(),
    getDocumentsByKnowledgeObject: vi.fn()
}));

vi.mock("../../api/knowledgeObjectApi", () => ({
    getKnowledgeObjects: vi.fn()
}));

vi.mock("../../components/tables/DocumentsTable", () => ({
    default: ({ documents, onDeleteDocument, onBulkDownloadDocuments, onBulkDeleteDocuments }: {
        documents: DocumentResponse[];
        onDeleteDocument?: (document: DocumentResponse) => void;
        onBulkDownloadDocuments: (documents: DocumentResponse[]) => void;
        onBulkDeleteDocuments: (documents: DocumentResponse[]) => void;
    }) => (
        <>
            <ul>
                {documents.map(document => (
                    <li key={document.id}>
                        <span>{document.fileName}</span>
                        {onDeleteDocument && (
                            <button onClick={() => onDeleteDocument(document)}>Delete {document.fileName}</button>
                        )}
                    </li>
                ))}
            </ul>
            <button onClick={() => onBulkDownloadDocuments(documents)}>Bulk download</button>
            <button onClick={() => onBulkDeleteDocuments(documents)}>Bulk delete</button>
            <button onClick={() => onBulkDownloadDocuments([])}>Bulk download empty</button>
            <button onClick={() => onBulkDeleteDocuments([])}>Bulk delete empty</button>
        </>
    )
}));

vi.mock("../../components/forms/UploadDocumentForm", () => ({
    default: ({ onError }: { onError: (count: number, message: string) => void }) => (
        <button onClick={() => onError(2, "Storage unavailable")}>Simulate upload error</button>
    )
}));
vi.mock("../../components/dialogs/DocumentPreviewDialog", () => ({ default: () => null }));

const getDocumentsByKnowledgeObjectMock = vi.mocked(getDocumentsByKnowledgeObject);
const getKnowledgeObjectsMock = vi.mocked(getKnowledgeObjects);
const deleteDocumentMock = vi.mocked(deleteDocument);
const deleteDocumentsMock = vi.mocked(deleteDocuments);
const downloadDocumentsMock = vi.mocked(downloadDocuments);
const documentRecord: DocumentResponse = {
    id: 12,
    knowledgeObjectId: 4,
    knowledgeObjectName: "Vehicle",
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

function renderPage() {
    return render(
        <MemoryRouter initialEntries={["/knowledge-objects/4/documents"]}>
            <Routes>
                <Route
                    path="/knowledge-objects/:knowledgeObjectId/documents"
                    element={<KnowledgeObjectDocumentsPage />}
                />
            </Routes>
        </MemoryRouter>
    );
}

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    getDocumentsByKnowledgeObjectMock.mockReset();
    getKnowledgeObjectsMock.mockReset();
    deleteDocumentMock.mockReset();
    deleteDocumentsMock.mockReset();
    downloadDocumentsMock.mockReset();
    getDocumentsByKnowledgeObjectMock.mockResolvedValue([documentRecord]);
    getKnowledgeObjectsMock.mockResolvedValue([{
        id: 4,
        mlModelId: 7,
        modelName: "Classifier",
        modelVersion: "2.1",
        mlLabel: "vehicle",
        displayName: "Vehicle"
    }]);
    deleteDocumentMock.mockResolvedValue(undefined);
    deleteDocumentsMock.mockResolvedValue(undefined);
    downloadDocumentsMock.mockResolvedValue(undefined);
});

describe("KnowledgeObjectDocumentsPage", () => {
    it("loads documents for the route object and deletes after confirmation", async () => {
        const user = userEvent.setup();
        getDocumentsByKnowledgeObjectMock.mockResolvedValueOnce([documentRecord]).mockResolvedValueOnce([]);
        renderPage();

        expect(await screen.findByText("report.pdf")).toBeInTheDocument();
        expect(screen.getByText("Showing documents for knowledge object: Vehicle")).toBeInTheDocument();
        expect(getDocumentsByKnowledgeObjectMock).toHaveBeenCalledWith(4);

        await user.click(screen.getByRole("button", { name: "Delete report.pdf" }));
        const confirmation = screen.getByRole("dialog", { name: "Delete Document" });
        expect(within(confirmation).getByText('Are you sure you want to delete the document "report.pdf"?'))
            .toBeInTheDocument();
        expect(deleteDocumentMock).not.toHaveBeenCalled();
        await user.click(within(confirmation).getByRole("button", { name: "Delete" }));

        await waitFor(() => {
            expect(deleteDocumentMock).toHaveBeenCalledWith(12);
            expect(getDocumentsByKnowledgeObjectMock).toHaveBeenCalledTimes(2);
        });
        expect(await screen.findByRole("alert")).toHaveTextContent("Document deleted successfully.");
        expect(screen.queryByText("report.pdf")).not.toBeInTheDocument();
    });

    it("shows upload failure feedback including the number of selected files", async () => {
        const user = userEvent.setup();
        renderPage();

        await user.click(screen.getByRole("button", { name: "Simulate upload error" }));

        expect(await screen.findByRole("alert")).toHaveTextContent(
            "Failed to upload 2 documents: Storage unavailable"
        );
        expect(getDocumentsByKnowledgeObjectMock).toHaveBeenCalledOnce();
        expect(screen.getByText("report.pdf")).toBeInTheDocument();
    });

    it("reports an individual document deletion error without refreshing the list", async () => {
        const user = userEvent.setup();
        deleteDocumentMock.mockRejectedValue(new Error("Document is locked"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        renderPage();

        await user.click(await screen.findByRole("button", { name: "Delete report.pdf" }));
        const confirmation = screen.getByRole("dialog", { name: "Delete Document" });
        await user.click(within(confirmation).getByRole("button", { name: "Delete" }));

        expect(await screen.findByRole("alert")).toHaveTextContent(
            "Failed to delete document: Document is locked"
        );
        await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
        expect(getDocumentsByKnowledgeObjectMock).toHaveBeenCalledOnce();
        expect(screen.getByText("report.pdf")).toBeInTheDocument();
    });

    it("downloads the selected object documents in bulk and reports success", async () => {
        const user = userEvent.setup();
        getDocumentsByKnowledgeObjectMock.mockResolvedValue([documentRecord, secondDocument]);
        renderPage();

        await screen.findByText("summary.pdf");
        await user.click(screen.getByRole("button", { name: "Bulk download" }));

        await waitFor(() => expect(downloadDocumentsMock).toHaveBeenCalledWith([12, 13]));
        expect(await screen.findByRole("alert")).toHaveTextContent("Download started for 2 documents.");
    });

    it("reports bulk download errors and skips empty selections", async () => {
        const user = userEvent.setup();
        downloadDocumentsMock.mockRejectedValue(new Error("Zip creation failed"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        renderPage();

        await screen.findByText("report.pdf");
        await user.click(screen.getByRole("button", { name: "Bulk download" }));
        expect(await screen.findByRole("alert")).toHaveTextContent(
            "Failed to download selected documents: Zip creation failed"
        );

        await user.click(screen.getByRole("button", { name: "Bulk download empty" }));
        expect(downloadDocumentsMock).toHaveBeenCalledOnce();
    });

    it("bulk deletes object documents, reloads them, and shows success", async () => {
        const user = userEvent.setup();
        getDocumentsByKnowledgeObjectMock.mockResolvedValueOnce([documentRecord, secondDocument]).mockResolvedValueOnce([]);
        renderPage();

        await screen.findByText("summary.pdf");
        await user.click(screen.getByRole("button", { name: "Bulk delete" }));

        await waitFor(() => {
            expect(deleteDocumentsMock).toHaveBeenCalledWith([12, 13]);
            expect(getDocumentsByKnowledgeObjectMock).toHaveBeenCalledTimes(2);
        });
        expect(await screen.findByRole("alert")).toHaveTextContent("2 documents deleted successfully.");
        expect(screen.queryByText("report.pdf")).not.toBeInTheDocument();
    });

    it("reports bulk delete errors without refreshing and skips empty selections", async () => {
        const user = userEvent.setup();
        deleteDocumentsMock.mockRejectedValue(new Error("Documents are locked"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        renderPage();

        await screen.findByText("report.pdf");
        await user.click(screen.getByRole("button", { name: "Bulk delete" }));
        expect(await screen.findByRole("alert")).toHaveTextContent(
            "Failed to delete selected documents: Documents are locked"
        );
        expect(getDocumentsByKnowledgeObjectMock).toHaveBeenCalledOnce();
        expect(screen.getByText("report.pdf")).toBeInTheDocument();

        await user.click(screen.getByRole("button", { name: "Bulk delete empty" }));
        expect(deleteDocumentsMock).toHaveBeenCalledOnce();
    });
});