import { expect, test } from "@playwright/test";

test("dashboard loads live summary data and recent documents", async ({ page }) => {
    const dashboardResponse = page.waitForResponse(response =>
        new URL(response.url()).pathname === "/api/admin/dashboard"
    );

    await page.goto("/");

    const response = await dashboardResponse;
    expect(response.ok()).toBeTruthy();
    await expect(page.getByRole("heading", { name: "Dashboard" })).toBeVisible();
    await expect(page.getByText("ML Models", { exact: true }).last()).toBeVisible();
    await expect(page.getByText("Knowledge Objects", { exact: true }).last()).toBeVisible();
    const recentDocumentsHeading = page.getByText("Recently Uploaded Documents");
    await expect(recentDocumentsHeading).toBeVisible();
    await recentDocumentsHeading.scrollIntoViewIfNeeded();
    await expect(page.getByRole("grid")).toBeVisible();
});