import type { AxiosProgressEvent, AxiosResponse } from "axios";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import api from "./axios";
import {
    deleteDocument,
    deleteDocuments,
    downloadDocument,
    downloadDocuments,
    getDocuments,
    getDocumentsByKnowledgeObject,
    getPreviewUrl,
    uploadDocument
} from "./documentApi";
import type { DocumentResponse } from "../types/document";

const documentRecord: DocumentResponse = {
    id: 12,
    knowledgeObjectId: 4,
    knowledgeObjectName: "Sample object",
    fileName: "sample.pdf",
    contentType: "application/pdf",
    fileSize: 2048,
    uploadedAt: "2026-10-09T12:00:00Z"
};

const downloadedLink = {
    href: "",
    download: "",
    click: vi.fn(),
    remove: vi.fn()
};
const appendChild = vi.fn();
const createObjectURL = vi.fn(() => "blob:test-download");
const revokeObjectURL = vi.fn();

function makeResponse<T>(data: T, headers: Record<string, string> = {}): AxiosResponse<T> {
    return { data, headers } as unknown as AxiosResponse<T>;
}

beforeEach(() => {
    vi.clearAllMocks();
    downloadedLink.href = "";
    downloadedLink.download = "";

    vi.stubGlobal("window", {
        URL: { createObjectURL, revokeObjectURL }
    });
    vi.stubGlobal("document", {
        createElement: vi.fn(() => downloadedLink),
        body: { appendChild }
    });
});

afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
});

describe("document API", () => {
    it("gets all documents and returns the response data", async () => {
        vi.spyOn(api, "get").mockResolvedValue(makeResponse([documentRecord]));

        await expect(getDocuments()).resolves.toEqual([documentRecord]);
        expect(api.get).toHaveBeenCalledWith("admin/documents");
    });

    it("gets documents for a knowledge object", async () => {
        vi.spyOn(api, "get").mockResolvedValue(makeResponse([documentRecord]));

        await expect(getDocumentsByKnowledgeObject(4)).resolves.toEqual([documentRecord]);
        expect(api.get).toHaveBeenCalledWith("admin/documents/by-knowledge-object/4");
    });

    it("uploads files as multipart form data and reports upload progress", async () => {
        const uploadedDocument = { ...documentRecord, id: 13 };
        const postSpy = vi.spyOn(api, "post").mockResolvedValue(makeResponse(uploadedDocument));
        const progressCallback = vi.fn();
        const files = [
            new File(["first"], "first.txt", { type: "text/plain" }),
            new File(["second"], "second.txt", { type: "text/plain" })
        ];

        await expect(uploadDocument(4, files, progressCallback)).resolves.toEqual(uploadedDocument);

        const [url, body, config] = postSpy.mock.calls[0]!;
        expect(url).toBe("admin/documents/upload");
        expect(body).toBeInstanceOf(FormData);
        expect((body as FormData).get("knowledgeObjectId")).toBe("4");
        expect(Array.from((body as FormData).getAll("files"), file => (file as File).name))
            .toEqual(["first.txt", "second.txt"]);
        expect(config?.headers).toMatchObject({ "Content-Type": "multipart/form-data" });

        config?.onUploadProgress?.({ loaded: 3, total: 8 } as AxiosProgressEvent);
        expect(progressCallback).toHaveBeenCalledWith(38);
    });

    it("does not report progress when the total size is unknown", async () => {
        const postSpy = vi.spyOn(api, "post").mockResolvedValue(makeResponse(documentRecord));
        const progressCallback = vi.fn();

        await uploadDocument(4, [new File(["data"], "data.txt")], progressCallback);

        const config = postSpy.mock.calls[0]![2];
        config?.onUploadProgress?.({ loaded: 10 } as AxiosProgressEvent);
        expect(progressCallback).not.toHaveBeenCalled();
    });

    it("downloads one document and uses its response filename", async () => {
        const blob = new Blob(["document"]);
        vi.spyOn(api, "get").mockResolvedValue(
            makeResponse(blob, { "content-disposition": 'attachment; filename="report.pdf"' })
        );

        await downloadDocument(12);

        expect(api.get).toHaveBeenCalledWith("admin/documents/12/download", { responseType: "blob" });
        expect(createObjectURL).toHaveBeenCalledWith(blob);
        expect(downloadedLink.href).toBe("blob:test-download");
        expect(downloadedLink.download).toBe("report.pdf");
        expect(appendChild).toHaveBeenCalledWith(downloadedLink);
        expect(downloadedLink.click).toHaveBeenCalledOnce();
        expect(downloadedLink.remove).toHaveBeenCalledOnce();
        expect(revokeObjectURL).toHaveBeenCalledWith("blob:test-download");
    });

    it("uses the default filename when a download has no content disposition", async () => {
        vi.spyOn(api, "get").mockResolvedValue(makeResponse(new Blob(["document"])));

        await downloadDocument(12);

        expect(downloadedLink.download).toBe("document");
    });

    it("uses the default filename when content disposition has no quoted filename", async () => {
        vi.spyOn(api, "get").mockResolvedValue(
            makeResponse(new Blob(["document"]), { "content-disposition": "attachment" })
        );

        await downloadDocument(12);

        expect(downloadedLink.download).toBe("document");
    });

    it("downloads multiple documents as a zip using the selected IDs", async () => {
        const blob = new Blob(["archive"]);
        const postSpy = vi.spyOn(api, "post").mockResolvedValue(makeResponse(blob));

        await downloadDocuments([12, 13]);

        expect(postSpy).toHaveBeenCalledWith("admin/documents/download", [12, 13], { responseType: "blob" });
        expect(downloadedLink.download).toBe("documents.zip");
        expect(createObjectURL).toHaveBeenCalledWith(blob);
        expect(revokeObjectURL).toHaveBeenCalledWith("blob:test-download");
    });

    it("builds a document preview URL from the API base URL", () => {
        expect(getPreviewUrl(12)).toBe("http://localhost:8080/api/admin/documents/12/preview");
    });

    it("deletes one document by ID", async () => {
        const deleteSpy = vi.spyOn(api, "delete").mockResolvedValue(makeResponse(undefined));

        await deleteDocument(12);

        expect(deleteSpy).toHaveBeenCalledWith("admin/documents/12");
    });

    it("deletes multiple documents by sending their IDs as request data", async () => {
        const deleteSpy = vi.spyOn(api, "delete").mockResolvedValue(makeResponse(undefined));

        await deleteDocuments([12, 13]);

        expect(deleteSpy).toHaveBeenCalledWith("admin/documents", { data: [12, 13] });
    });
});