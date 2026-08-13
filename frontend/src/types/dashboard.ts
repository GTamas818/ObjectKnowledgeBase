import type { DocumentResponse } from "./document";

export interface DashboardResponse {

    mlModelCount: number;

    knowledgeObjectCount: number;

    documentCount: number;

    recentDocuments: DocumentResponse[];

    backend: boolean;

    database: boolean;

    storage: boolean;

}