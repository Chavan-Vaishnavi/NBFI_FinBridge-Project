
import axios from "axios";

const api = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080",
    headers: {
        "Content-Type": "application/json"
    }
});

// Add JWT token only to requests that require authentication
api.interceptors.request.use((config) => {

    const isAuthRequest =
        config.url?.includes("/api/auth/login") ||
        config.url?.includes("/api/auth/register") ||
        config.url?.includes("/api/auth/agent/register");

    if (isAuthRequest) {

        // Never send an old JWT with login or registration requests
        config.headers.delete("Authorization");

    } else {

        const token = localStorage.getItem("token");

        if (token) {
            config.headers.set(
                "Authorization",
                `Bearer ${token}`
            );
        } else {
            config.headers.delete("Authorization");
        }
    }

    // Handle JSON and FormData requests
    if (config.data instanceof FormData) {

        // Browser automatically sets multipart boundary
        config.headers.delete("Content-Type");

    } else {

        config.headers.set(
            "Content-Type",
            "application/json"
        );
    }

    return config;
});

// Handle unauthorized responses
api.interceptors.response.use(

    (response) => response,

    (error) => {

        if (error.response?.status === 401) {

            localStorage.removeItem("token");
            localStorage.removeItem("role");
            localStorage.removeItem("name");
            localStorage.removeItem("email");
        }

        return Promise.reject(error);
    }
);

// Common API error message handler
export function getErrorMessage(
    error,
    fallback = "Something went wrong."
) {

    const data = error?.response?.data;

    if (typeof data === "string" && data.trim()) {
        return data;
    }

    return (
        data?.message ||
        data?.error ||
        error?.message ||
        fallback
    );
}

export default api;
