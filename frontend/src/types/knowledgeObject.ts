export interface KnowledgeObjectResponse {
    id: number;
    mlModelId: number;
    modelName: string;
    modelVersion: string;
    mlLabel: string;
    displayName: string;
    description?: string;
}

export interface CreateKnowledgeObjectRequest {
    mlModelId: number;
    mlLabel: string;
    displayName: string;
    description?: string;
}

export interface UpdateKnowledgeObjectRequest {
    mlModelId: number;
    mlLabel: string;
    displayName: string;
    description?: string;
}

export interface ReassignKnowledgeObjectsRequest {
    targetModelId: number;
    ids: number[];
}