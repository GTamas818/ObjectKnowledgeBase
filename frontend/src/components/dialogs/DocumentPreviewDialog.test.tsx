// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import DocumentPreviewDialog from "./DocumentPreviewDialog";
import type { DocumentResponse } from "../../types/document";

const documentRecord: DocumentResponse = {
    id: 12,
    knowledgeObjectId: 4,
    knowledgeObjectName: "Sample object",
    fileName: "report.pdf",
    contentType: "application/pdf",
    fileSize: 2048,
    uploadedAt: "2026-10-09T12:00:00Z"
};

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
});

describe("DocumentPreviewDialog", () => {
    it("renders a PDF preview using the document preview URL", () => {
        render(
            <DocumentPreviewDialog
                open
                document={documentRecord}
                onClose={vi.fn()}
            />
        );

        expect(screen.getByRole("dialog", { name: "report.pdf" })).toBeInTheDocument();
        expect(screen.getByTitle("report.pdf")).toHaveAttribute(
            "src",
            "http://localhost:8080/api/admin/documents/12/preview"
        );
    });

    it("renders image previews with the filename as alternative text", () => {
        render(
            <DocumentPreviewDialog
                open
                document={{ ...documentRecord, fileName: "diagram.png", contentType: "image/png" }}
                onClose={vi.fn()}
            />
        );

        expect(screen.getByRole("img", { name: "diagram.png" })).toHaveAttribute(
            "src",
            "http://localhost:8080/api/admin/documents/12/preview"
        );
    });

    it.each([
        ["text/plain", "notes.txt"],
        ["application/json", "data.json"],
        ["application/xml", "data.xml"]
    ])("loads text content for %s files", async (contentType, fileName) => {
        const fetchMock = vi.fn().mockResolvedValue({ text: async () => "Preview contents" });
        vi.stubGlobal("fetch", fetchMock);

        render(
            <DocumentPreviewDialog
                open
                document={{ ...documentRecord, contentType, fileName }}
                onClose={vi.fn()}
            />
        );

        expect(screen.getByText("Loading preview...")).toBeInTheDocument();
        expect(fetchMock).toHaveBeenCalledWith("http://localhost:8080/api/admin/documents/12/preview");
        expect(await screen.findByText("Preview contents")).toBeInTheDocument();
    });

    it("shows a fallback when text preview loading fails", async () => {
        vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new Error("Network error")));

        render(
            <DocumentPreviewDialog
                open
                document={{ ...documentRecord, contentType: "text/plain" }}
                onClose={vi.fn()}
            />
        );

        expect(await screen.findByText("Preview could not be loaded.")).toBeInTheDocument();
    });

    it("shows an unavailable message for unsupported file types", () => {
        const fetchMock = vi.fn();
        vi.stubGlobal("fetch", fetchMock);

        render(
            <DocumentPreviewDialog
                open
                document={{ ...documentRecord, contentType: "application/zip" }}
                onClose={vi.fn()}
            />
        );

        expect(screen.getByText("Preview is not available for this file type.")).toBeInTheDocument();
        expect(fetchMock).not.toHaveBeenCalled();
    });

    it("renders nothing when no document is supplied", () => {
        render(<DocumentPreviewDialog open document={null} onClose={vi.fn()} />);

        expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    });

    it("calls onClose when the Close button is clicked", async () => {
        const user = userEvent.setup();
        const onClose = vi.fn();
        render(
            <DocumentPreviewDialog
                open
                document={documentRecord}
                onClose={onClose}
            />
        );

        await user.click(screen.getByRole("button", { name: "Close" }));

        expect(onClose).toHaveBeenCalledOnce();
    });

    it("does not fetch a text preview when closed", async () => {
        const fetchMock = vi.fn();
        vi.stubGlobal("fetch", fetchMock);
        const { rerender } = render(
            <DocumentPreviewDialog
                open
                document={{ ...documentRecord, contentType: "text/plain" }}
                onClose={vi.fn()}
            />
        );

        await waitFor(() => expect(fetchMock).toHaveBeenCalledOnce());
        fetchMock.mockClear();
        rerender(
            <DocumentPreviewDialog
                open={false}
                document={{ ...documentRecord, contentType: "text/plain" }}
                onClose={vi.fn()}
            />
        );

        expect(fetchMock).not.toHaveBeenCalled();
    });
});