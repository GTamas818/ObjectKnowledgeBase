import { isAxiosError } from "axios";

interface ErrorResponseBody {
    message?: string;
    error?: string;
}

export function getErrorMessage(error: unknown, fallback = "An unexpected error occurred."): string {
    if (isAxiosError<ErrorResponseBody>(error)) {
        const responseMessage = error.response?.data?.message ?? error.response?.data?.error;

        if (typeof responseMessage === "string" && responseMessage.trim()) {
            return responseMessage;
        }

        if (typeof error.message === "string" && error.message.trim()) {
            return error.message;
        }

        if (error.response?.status) {
            return `Request failed with status ${error.response.status}.`;
        }
    }

    if (error instanceof Error && error.message.trim()) {
        return error.message;
    }

    return fallback;
}
