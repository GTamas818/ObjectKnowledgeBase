import api from "./axios";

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


export async function getMlModels(): Promise<MlModelResponse[]> {
    const response = await api.get<MlModelResponse[]>("/admin/models");
    return response.data;
}

export async function createMlModel(
    request: CreateMlModelRequest
): Promise<MlModelResponse> {

    const response = await api.post<MlModelResponse>(
        "/admin/models",
        request
    );

    return response.data;
}

export async function updateMlModel(
    id: number,
    request: UpdateMlModelRequest
): Promise<MlModelResponse> {

    const response = await api.put<MlModelResponse>(
        `/admin/models/${id}`,
        request
    );

    return response.data;
}

export async function deleteMlModel(
    id: number
): Promise<void> {

    await api.delete(`/admin/models/${id}`);
}