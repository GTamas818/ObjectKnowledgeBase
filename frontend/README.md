# React + TypeScript + Vite

## End-to-end tests

Install the Chromium browser once with `npx playwright install chromium`. Start the backend with its PostgreSQL database available, then run `npm run test:e2e`; Playwright starts the Vite frontend automatically.

The dashboard smoke test is read-only. The full model, knowledge-object, document-upload, and preview flow is skipped unless `E2E_ALLOW_WRITES=true` is set. It creates uniquely named records through the UI and removes only those records through the local API during cleanup. Use this opt-in only with the local development database (`localhost:5432/object_knowledge_base`), never with shared or production data.

In PowerShell, opt in for a write-flow run with:

```powershell
$env:E2E_ALLOW_WRITES = "true"
npm run test:e2e
```
