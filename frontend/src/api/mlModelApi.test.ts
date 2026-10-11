import type { AxiosResponse } from "axios";
import { afterEach, describe, expect, it, vi } from "vitest";
import api from "./axios";
import { createMlModel, deleteMlModel, getMlModels, updateMlModel } from "./mlModelApi";
import type { MlModelResponse } from "../types/mlModel";

const model: MlModelResponse = {
    id: 7,
    name: "Classifier",
    version: "2.1",
    description: "Image classifier"
};

function makeResponse<T>(data: T): AxiosResponse<T> {
    return { data } as AxiosResponse<T>;
}

afterEach(() => {
    vi.restoreAllMocks();
});

describe("ML model API", () => {
    it("gets all ML models and returns the response data", async () => {
        vi.spyOn(api, "get").mockResolvedValue(makeResponse([model]));

        await expect(getMlModels()).resolves.toEqual([model]);
        expect(api.get).toHaveBeenCalledWith("/admin/models");
    });

    it("creates an ML model with the supplied request", async () => {
        const request = { name: "Classifier", version: "2.1", description: "Image classifier" };
        vi.spyOn(api, "post").mockResolvedValue(makeResponse(model));

        await expect(createMlModel(request)).resolves.toEqual(model);
        expect(api.post).toHaveBeenCalledWith("/admin/models", request);
    });

    it("updates an ML model by ID with the supplied request", async () => {
        const request = { name: "Updated classifier", version: "2.2", description: "Updated" };
        vi.spyOn(api, "put").mockResolvedValue(makeResponse(model));

        await expect(updateMlModel(7, request)).resolves.toEqual(model);
        expect(api.put).toHaveBeenCalledWith("/admin/models/7", request);
    });

    it("deletes an ML model by ID", async () => {
        const deleteSpy = vi.spyOn(api, "delete").mockResolvedValue(makeResponse(undefined));

        await expect(deleteMlModel(7)).resolves.toBeUndefined();
        expect(deleteSpy).toHaveBeenCalledWith("/admin/models/7");
    });
});