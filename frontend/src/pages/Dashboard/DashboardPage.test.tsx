// @vitest-environment jsdom

import "@testing-library/jest-dom/vitest";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter, useLocation } from "react-router";
import DashboardPage from "./DashboardPage";
import { getDashboard } from "../../api/dashboardApi";
import { downloadDocument } from "../../api/documentApi";
import type { DashboardResponse } from "../../types/dashboard";
import type { DocumentResponse } from "../../types/document";

vi.mock("../../api/dashboardApi", () => ({ getDashboard: vi.fn() }));
vi.mock("../../api/documentApi", () => ({ downloadDocument: vi.fn() }));
vi.mock("@mui/x-data-grid", async () => ({
    DataGrid: (await import("../../test/MockDataGrid")).default
}));
vi.mock("../../components/dialogs/DocumentPreviewDialog", () => ({
    default: ({ open, document }: { open: boolean; document: DocumentResponse | null }) =>
        open ? <div role="dialog">Previewing {document?.fileName}</div> : null
}));

const getDashboardMock = vi.mocked(getDashboard);
const downloadDocumentMock = vi.mocked(downloadDocument);
const recentDocument: DocumentResponse = {
    id: 12,
    knowledgeObjectId: 4,
    knowledgeObjectName: "Vehicle",
    fileName: "report.pdf",
    contentType: "application/pdf",
    fileSize: 2048,
    uploadedAt: "2026-10-09T12:00:00Z"
};
const dashboard: DashboardResponse = {
    mlModelCount: 3,
    knowledgeObjectCount: 8,
    documentCount: 21,
    recentDocuments: [recentDocument],
    backend: true,
    database: false,
    storage: true
};

function CurrentPath() {
    return <output data-testid="current-path">{useLocation().pathname}</output>;
}

afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
});

beforeEach(() => {
    getDashboardMock.mockReset();
    downloadDocumentMock.mockReset();
    getDashboardMock.mockResolvedValue(dashboard);
    downloadDocumentMock.mockResolvedValue(undefined);
});

describe("DashboardPage", () => {
    it("shows statistics and service states and supports recent-document actions", async () => {
        const user = userEvent.setup();

        render(
            <MemoryRouter initialEntries={["/"]}>
                <DashboardPage />
                <CurrentPath />
            </MemoryRouter>
        );

        expect(await screen.findByText("3", { selector: "div" })).toBeInTheDocument();
        expect(screen.getByText("8", { selector: "div" })).toBeInTheDocument();
        expect(screen.getByText("21", { selector: "div" })).toBeInTheDocument();
        expect(screen.getByText("Backend").parentElement).toHaveTextContent("Online");
        expect(screen.getByText("Database").parentElement).toHaveTextContent("Offline");
        expect(screen.getByText("Storage").parentElement).toHaveTextContent("Online");

        await user.click(await screen.findByRole("button", { name: "Preview document" }));
        expect(screen.getByRole("dialog")).toHaveTextContent("Previewing report.pdf");
        await user.click(screen.getByRole("button", { name: "Download document" }));
        await waitFor(() => expect(downloadDocumentMock).toHaveBeenCalledWith(12));
        expect(await screen.findByRole("alert")).toHaveTextContent("Download started successfully.");

        await user.click(screen.getByRole("button", { name: "Vehicle" }));
        expect(screen.getByTestId("current-path")).toHaveTextContent("/knowledge-objects/4/documents");
    });

    it("shows a useful message when a recent-document download fails", async () => {
        const user = userEvent.setup();
        downloadDocumentMock.mockRejectedValue(new Error("File unavailable"));
        vi.spyOn(console, "error").mockImplementation(() => {});
        render(<MemoryRouter><DashboardPage /></MemoryRouter>);

        await user.click(await screen.findByRole("button", { name: "Download document" }));

        expect(await screen.findByRole("alert")).toHaveTextContent("Failed to download document: File unavailable");
    });
});