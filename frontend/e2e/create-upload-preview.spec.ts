import { Buffer } from "node:buffer";
import { env } from "node:process";
import { expect, test, type APIRequestContext } from "@playwright/test";

const apiBaseUrl = "http://localhost:8080/api";

async function deleteCreatedRecords(
    request: APIRequestContext,
    knowledgeObjectId: number | undefined,
    modelId: number | undefined,
    fileName: string
) {
    if (knowledgeObjectId !== undefined) {
        const documentsResponse = await request.get(
            `${apiBaseUrl}/admin/documents/by-knowledge-object/${knowledgeObjectId}`
        );
        expect(documentsResponse.ok()).toBeTruthy();

        const documents = await documentsResponse.json() as Array<{ id: number; fileName: string }>;
        for (const document of documents.filter(item => item.fileName === fileName)) {
            const response = await request.delete(`${apiBaseUrl}/admin/documents/${document.id}`);
            expect(response.ok()).toBeTruthy();
        }

        const response = await request.delete(`${apiBaseUrl}/admin/knowledge-objects/${knowledgeObjectId}`);
        expect(response.ok()).toBeTruthy();
    }

    if (modelId !== undefined) {
        const response = await request.delete(`${apiBaseUrl}/admin/models/${modelId}`);
        expect(response.ok()).toBeTruthy();
    }
}

test("creates a model and knowledge object, uploads a text document, and previews it", async ({ page, request }) => {
    test.skip(env.E2E_ALLOW_WRITES !== "true", "Set E2E_ALLOW_WRITES=true to opt into database writes.");

    const apiHost = new URL(apiBaseUrl).hostname;
    test.skip(!["localhost", "127.0.0.1", "::1"].includes(apiHost), "Write tests are restricted to a local API.");

    const suffix = `${Date.now()}-${Math.floor(Math.random() * 1_000_000)}`;
    const modelName = `e2e-model-${suffix}`;
    const version = "e2e";
    const displayName = `E2E object ${suffix}`;
    const label = `e2e-${suffix}`;
    const fileName = `e2e-preview-${suffix}.txt`;
    const previewText = `Preview content ${suffix}`;
    let modelId: number | undefined;
    let knowledgeObjectId: number | undefined;

    try {
        await page.goto("/ml-models");
        await page.getByRole("textbox", { name: "Name" }).fill(modelName);
        await page.getByRole("textbox", { name: "Version" }).fill(version);
        await page.getByRole("textbox", { name: "Description" }).fill("Created by Playwright E2E");

        const createModelResponse = page.waitForResponse(response =>
            response.request().method() === "POST" && new URL(response.url()).pathname === "/api/admin/models"
        );
        await page.getByRole("button", { name: "Create" }).click();
        const modelResponse = await createModelResponse;
        expect(modelResponse.ok()).toBeTruthy();
        modelId = (await modelResponse.json() as { id: number }).id;
        await expect(page.getByRole("alert")).toContainText("ML model created successfully.");

        await page.getByRole("list").getByRole("button", { name: "Knowledge Objects" }).click();
        const modelInput = page.getByRole("combobox", { name: "ML Model" });
        await modelInput.click();
        await page.getByRole("option", { name: `${modelName} ${version}` }).click();
        await page.getByRole("textbox", { name: "Display Name" }).fill(displayName);
        await page.getByRole("textbox", { name: "ML Label" }).fill(label);
        await page.getByRole("textbox", { name: "Description" }).fill("Created by Playwright E2E");

        const createObjectResponse = page.waitForResponse(response =>
            response.request().method() === "POST" && new URL(response.url()).pathname === "/api/admin/knowledge-objects"
        );
        await page.getByRole("button", { name: "Create" }).click();
        const objectResponse = await createObjectResponse;
        expect(objectResponse.ok()).toBeTruthy();
        knowledgeObjectId = (await objectResponse.json() as { id: number }).id;
        await expect(page.getByRole("alert")).toContainText("Knowledge object created successfully.");

        const objectRow = page.getByRole("row").filter({ hasText: displayName });
        await objectRow.getByRole("button", { name: "Documents" }).click();
        await expect(page.getByRole("heading", { name: "Knowledge Object Documents" })).toBeVisible();

        await page.locator('input[type="file"]').setInputFiles({
            name: fileName,
            mimeType: "text/plain",
            buffer: Buffer.from(previewText)
        });
        const uploadResponse = page.waitForResponse(response =>
            response.request().method() === "POST" && new URL(response.url()).pathname === "/api/admin/documents/upload"
        );
        await page.getByRole("button", { name: "Upload" }).click();
        expect((await uploadResponse).ok()).toBeTruthy();
        await expect(page.getByRole("alert")).toContainText("1 document uploaded successfully.");

        const documentRow = page.getByRole("row").filter({ hasText: fileName });
        await documentRow.getByRole("button", { name: "Preview document" }).click();
        const previewDialog = page.getByRole("dialog", { name: fileName });
        await expect(previewDialog).toBeVisible();
        await expect(previewDialog.getByText(previewText)).toBeVisible();
    } finally {
        await deleteCreatedRecords(request, knowledgeObjectId, modelId, fileName);
    }
});