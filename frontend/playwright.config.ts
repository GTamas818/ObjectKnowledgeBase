import { defineConfig, devices } from "@playwright/test";
import { env } from "node:process";

export default defineConfig({
    testDir: "./e2e",
    fullyParallel: false,
    forbidOnly: Boolean(env.CI),
    retries: env.CI ? 1 : 0,
    reporter: "list",
    use: {
        baseURL: "http://localhost:5173",
        trace: "retain-on-failure",
        screenshot: "only-on-failure"
    },
    projects: [
        {
            name: "chromium",
            use: { ...devices["Desktop Chrome"] }
        }
    ],
    webServer: {
        command: "npm run dev -- --host localhost",
        url: "http://localhost:5173",
        reuseExistingServer: !env.CI,
        timeout: 120_000
    }
});