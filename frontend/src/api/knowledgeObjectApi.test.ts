import type { AxiosResponse } from "axios";
import { afterEach, describe, expect, it, vi } from "vitest";
import api from "./axios";
import {
    createKnowledgeObject,
    deleteKnowledgeObject,
    deleteKnowledgeObjects,
    getKnowledgeObjects,
    getKnowledgeObjectsByModel,
    reassignKnowledgeObjects,
    updateKnowledgeObject
} from "./knowledgeObjectApi";
import type { KnowledgeObjectResponse } from "../types/knowledgeObject";

const knowledgeObject: KnowledgeObjectResponse = {
    id: 15,
    mlModelId: 7,
    modelName: "Classifier",
    modelVersion: "2.1",
    mlLabel: "vehicle",
    displayName: "Vehicle",
    description: "A vehicle object"
};

function makeResponse<T>(data: T): AxiosResponse<T> {
    return { data } as AxiosResponse<T>;
}

afterEach(() => {
    vi.restoreAllMocks();
});

describe("knowledge object API", () => {
    it("gets all knowledge objects and returns the response data", async () => {
        vi.spyOn(api, "get").mockResolvedValue(makeResponse([knowledgeObject]));

        await expect(getKnowledgeObjects()).resolves.toEqual([knowledgeObject]);
        expect(api.get).toHaveBeenCalledWith("/admin/knowledge-objects");
    });

    it("gets knowledge objects by model ID", async () => {
        vi.spyOn(api, "get").mockResolvedValue(makeResponse([knowledgeObject]));

        await expect(getKnowledgeObjectsByModel(7)).resolves.toEqual([knowledgeObject]);
        expect(api.get).toHaveBeenCalledWith("/admin/knowledge-objects/by-model/7");
    });

    it("creates a knowledge object with the supplied request", async () => {
        const request = {
            mlModelId: 7,
            mlLabel: "vehicle",
            displayName: "Vehicle",
            description: "A vehicle object"
        };
        vi.spyOn(api, "post").mockResolvedValue(makeResponse(knowledgeObject));

        await expect(createKnowledgeObject(request)).resolves.toEqual(knowledgeObject);
        expect(api.post).toHaveBeenCalledWith("/admin/knowledge-objects", request);
    });

    it("updates a knowledge object by ID with the supplied request", async () => {
        const request = {
            mlModelId: 8,
            mlLabel: "truck",
            displayName: "Truck",
            description: "A truck object"
        };
        vi.spyOn(api, "put").mockResolvedValue(makeResponse(knowledgeObject));

        await expect(updateKnowledgeObject(15, request)).resolves.toEqual(knowledgeObject);
        expect(api.put).toHaveBeenCalledWith("/admin/knowledge-objects/15", request);
    });

    it("deletes one knowledge object by ID", async () => {
        const deleteSpy = vi.spyOn(api, "delete").mockResolvedValue(makeResponse(undefined));

        await expect(deleteKnowledgeObject(15)).resolves.toBeUndefined();
        expect(deleteSpy).toHaveBeenCalledWith("/admin/knowledge-objects/15");
    });

    it("deletes multiple knowledge objects by sending their IDs as request data", async () => {
        const deleteSpy = vi.spyOn(api, "delete").mockResolvedValue(makeResponse(undefined));

        await expect(deleteKnowledgeObjects([15, 16])).resolves.toBeUndefined();
        expect(deleteSpy).toHaveBeenCalledWith("/admin/knowledge-objects", { data: [15, 16] });
    });

    it("reassigns knowledge objects with the target model and IDs", async () => {
        const request = { targetModelId: 9, ids: [15, 16] };
        vi.spyOn(api, "post").mockResolvedValue(makeResponse([knowledgeObject]));

        await expect(reassignKnowledgeObjects(request)).resolves.toEqual([knowledgeObject]);
        expect(api.post).toHaveBeenCalledWith("/admin/knowledge-objects/reassign", request);
    });
});