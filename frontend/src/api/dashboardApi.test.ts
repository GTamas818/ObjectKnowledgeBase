import type { AxiosResponse } from "axios";
import { afterEach, describe, expect, it, vi } from "vitest";
import api from "./axios";
import { getDashboard } from "./dashboardApi";
import type { DashboardResponse } from "../types/dashboard";

const dashboard: DashboardResponse = {
    mlModelCount: 3,
    knowledgeObjectCount: 8,
    documentCount: 21,
    recentDocuments: [],
    backend: true,
    database: false,
    storage: true
};

afterEach(() => {
    vi.restoreAllMocks();
});

describe("dashboard API", () => {
    it("requests the dashboard endpoint and returns the response data", async () => {
        vi.spyOn(api, "get").mockResolvedValue({ data: dashboard } as AxiosResponse<DashboardResponse>);

        await expect(getDashboard()).resolves.toEqual(dashboard);
        expect(api.get).toHaveBeenCalledWith("admin/dashboard");
    });
});