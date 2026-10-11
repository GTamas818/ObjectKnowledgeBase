// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter, useLocation } from "react-router";
import DocumentsTable from "./DocumentsTable";
import type { DocumentResponse } from "../../types/document";

vi.mock("@mui/x-data-grid", async () => ({
    DataGrid: (await import("../../test/MockDataGrid")).default
}));

const documentRecord: DocumentResponse = {
    id: 12,
    knowledgeObjectId: 4,
    knowledgeObjectName: "Sample object",
    fileName: "report.pdf",
    contentType: "application/pdf",
    fileSize: 2048,
    uploadedAt: "2026-10-09T12:00:00Z"
};

function CurrentPath() {
    return <output data-testid="current-path">{useLocation().pathname}</output>;
}

afterEach(() => {
    cleanup();
});

describe("DocumentsTable", () => {
    it("offers preview and download actions and navigates to the related object", async () => {
        const user = userEvent.setup();
        const onPreviewDocument = vi.fn();
        const onDownloadDocument = vi.fn();

        render(
            <MemoryRouter initialEntries={["/documents"]}>
                <DocumentsTable
                    documents={[documentRecord]}
                    loading={false}
                    showKnowledgeObject
                    onPreviewDocument={onPreviewDocument}
                    onDownloadDocument={onDownloadDocument}
                />
                <CurrentPath />
            </MemoryRouter>
        );

        await user.click(screen.getByRole("button", { name: "Preview document" }));
        await user.click(screen.getByRole("button", { name: "Download document" }));
        await user.click(screen.getByRole("button", { name: "Sample object" }));

        expect(onPreviewDocument).toHaveBeenCalledWith(documentRecord);
        expect(onDownloadDocument).toHaveBeenCalledWith(documentRecord);
        expect(screen.getByTestId("current-path")).toHaveTextContent("/knowledge-objects/4/documents");
        expect(screen.queryByRole("button", { name: "Delete document" })).not.toBeInTheDocument();
    });

    it("passes selected rows to bulk actions and waits for delete confirmation", async () => {
        const user = userEvent.setup();
        const onBulkDownloadDocuments = vi.fn();
        const onBulkDeleteDocuments = vi.fn();

        render(
            <MemoryRouter>
                <DocumentsTable
                    documents={[documentRecord]}
                    loading={false}
                    showKnowledgeObject={false}
                    onPreviewDocument={vi.fn()}
                    onDownloadDocument={vi.fn()}
                    onDeleteDocument={vi.fn()}
                    onBulkDownloadDocuments={onBulkDownloadDocuments}
                    onBulkDeleteDocuments={onBulkDeleteDocuments}
                />
            </MemoryRouter>
        );

        await user.click(screen.getByRole("checkbox", { name: "Select report.pdf" }));
        expect(screen.getByText("1 selected")).toBeInTheDocument();
        await user.click(screen.getByRole("button", { name: "Download" }));
        expect(onBulkDownloadDocuments).toHaveBeenCalledWith([documentRecord]);

        await user.click(screen.getByRole("button", { name: "Delete" }));
        const confirmation = screen.getByRole("dialog", { name: "Delete 1 document?" });
        await user.click(within(confirmation).getByRole("button", { name: "Cancel" }));
        expect(onBulkDeleteDocuments).not.toHaveBeenCalled();

        await user.click(screen.getByRole("button", { name: "Delete" }));
        const reopenedConfirmation = screen.getByRole("dialog", { name: "Delete 1 document?" });
        await user.click(within(reopenedConfirmation).getByRole("button", { name: "Delete" }));
        expect(onBulkDeleteDocuments).toHaveBeenCalledWith([documentRecord]);
    });
});