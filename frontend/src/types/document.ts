export interface DocumentResponse {
    id: number;
    knowledgeObjectId: number;
    knowledgeObjectName: string,
    fileName: string;
    contentType: string;
    fileSize: number;
    uploadedAt: string;
}