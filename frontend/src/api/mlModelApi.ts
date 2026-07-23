import api from "./axios";

export interface MlModelResponse {
    id: number;
    name: string;
    version: string;
    description: string | null;
}

export async function getMlModels(): Promise<MlModelResponse[]> {
    const response = await api.get<MlModelResponse[]>("/admin/models");
    return response.data;
}