import api from "./axios";
import type { CreateKnowledgeObjectRequest, KnowledgeObjectResponse, ReassignKnowledgeObjectsRequest, UpdateKnowledgeObjectRequest } from "../types/knowledgeObject";

export async function getKnowledgeObjects(): Promise<KnowledgeObjectResponse[]> {

    const response = await api.get<KnowledgeObjectResponse[]>(
        "/admin/knowledge-objects"
    );

    return response.data;
}

export async function getKnowledgeObjectsByModel(
    modelId: number
): Promise<KnowledgeObjectResponse[]> {

    const response = await api.get<KnowledgeObjectResponse[]>(
        `/admin/knowledge-objects/by-model/${modelId}`
    );

    return response.data;
}

export async function createKnowledgeObject(
    request: CreateKnowledgeObjectRequest
): Promise<KnowledgeObjectResponse> {

    const response = await api.post<KnowledgeObjectResponse>(
        "/admin/knowledge-objects",
        request
    );

    return response.data;
}

export async function updateKnowledgeObject(
    id: number,
    request: UpdateKnowledgeObjectRequest
): Promise<KnowledgeObjectResponse> {

    const response = await api.put<KnowledgeObjectResponse>(
        `/admin/knowledge-objects/${id}`,
        request
    );

    return response.data;
}

export async function deleteKnowledgeObject(
    id: number
): Promise<void> {

    await api.delete(`/admin/knowledge-objects/${id}`);
}

export async function deleteKnowledgeObjects(
    ids: number[]
): Promise<void> {

    await api.delete("/admin/knowledge-objects", {
        data: ids
    });
}

export async function reassignKnowledgeObjects(
    request: ReassignKnowledgeObjectsRequest
): Promise<KnowledgeObjectResponse[]> {

    const response = await api.post<KnowledgeObjectResponse[]>(
        "/admin/knowledge-objects/reassign",
        request
    );

    return response.data;
}