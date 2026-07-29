import type { DocumentResponse } from "../types/document";
import api from "./axios";

export interface DashboardResponse {

    mlModelCount: number;

    knowledgeObjectCount: number;

    documentCount: number;

    recentDocuments: DocumentResponse[];

    backend: boolean;

    database: boolean;

    storage: boolean;

}

export async function getDashboard() {

    const response =
        await api.get<DashboardResponse>(
            "admin/dashboard"
        );

    return response.data;

}