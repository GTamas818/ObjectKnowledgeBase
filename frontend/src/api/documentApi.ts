import type { AxiosResponse } from "axios";
import type { DocumentResponse } from "../types/document";
import api from "./axios";

export async function getDocumentsByKnowledgeObject(
    knowledgeObjectId: number
): Promise<DocumentResponse[]> {

    const response =
        await api.get<DocumentResponse[]>(
            `admin/documents/by-knowledge-object/${knowledgeObjectId}`
        );

    return response.data;

}

export async function uploadDocument(
    knowledgeObjectId: number,
    files: Array<File>,
    onUploadProgress?: (progress: number) => void
): Promise<DocumentResponse> {

    const formData = new FormData();

    formData.append(
        "knowledgeObjectId",
        knowledgeObjectId.toString()
    );

    files.forEach(file => {
        formData.append(
            "files",
            file
        );
    });

    const response = await api.post<DocumentResponse>(
        "admin/documents/upload",
        formData,
        {
            headers: {
                "Content-Type": "multipart/form-data"
            },
            onUploadProgress: (event) => {
                if (!event.total) {
                    return;
                }

                const progress = Math.round((event.loaded * 100) / event.total);

                onUploadProgress?.(progress);
            }
        }
    );

    return response.data;
}

function triggerBlobDownload(
    response: AxiosResponse<Blob>,
    fallbackFileName: string
): void {
    const url = window.URL.createObjectURL(response.data);

    const link = document.createElement("a");

    link.href = url;

    const disposition = response.headers["content-disposition"];

    let fileName = fallbackFileName;

    if (disposition) {
        const fileNameMatch = disposition.match(/filename="(.+)"/);

        if (fileNameMatch) {
            fileName = fileNameMatch[1];
        }
    }

    link.download = fileName;

    document.body.appendChild(link);
    link.click();
    link.remove();

    window.URL.revokeObjectURL(url);
}

export async function downloadDocument(
    id: number
): Promise<void> {

    const response = await api.get(
        `admin/documents/${id}/download`,
        {
            responseType: "blob"
        }
    );

    triggerBlobDownload(response, "document");

}

export async function downloadDocuments(
    ids: number[]
): Promise<void> {

    const response = await api.post(
        "admin/documents/download",
        ids,
        {
            responseType: "blob"
        }
    );

    triggerBlobDownload(response, "documents.zip");
    
}

export async function getDocuments() {

    const response =
        await api.get<DocumentResponse[]>(
            "admin/documents"
        );

    return response.data;

}

export function getPreviewUrl(
    id: number
): string {
    return `${api.defaults.baseURL}/admin/documents/${id}/preview`;
}

export async function deleteDocument(
    id: number
): Promise<void> {

    await api.delete(`admin/documents/${id}`);

}

export async function deleteDocuments(
    ids: number[]
): Promise<void> {
    await api.delete(
        "admin/documents",
        {
            data: ids
        }
    );
}