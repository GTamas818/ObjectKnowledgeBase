export interface MlModelResponse {
    id: number;
    name: string;
    version: string;
    description: string | null;
}

export interface CreateMlModelRequest {
    name: string;
    version: string;
    description?: string;
}

export interface UpdateMlModelRequest {
    name: string;
    version: string;
    description?: string;
}