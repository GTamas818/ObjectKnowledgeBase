import type { DashboardResponse } from "../types/dashboard";
import api from "./axios";

export async function getDashboard() {

    const response =
        await api.get<DashboardResponse>(
            "admin/dashboard"
        );

    return response.data;

}