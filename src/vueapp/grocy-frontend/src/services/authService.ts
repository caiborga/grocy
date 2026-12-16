import api from "@/services/api";
import { ACCESS_TOKEN_KEY } from "@/constants/auth";
import type { LoginRequest, LoginResponse } from "@/models/Login";
import type { RegisterRequest, RegisterResponse } from "@/models/Register";

// Hand off the local link once, without putting the token in browser history or storage.
let pendingVerification: RegisterResponse | undefined;

export const authService = {
    takeVerificationLink(email: string) {
        const response = pendingVerification;
        pendingVerification = undefined;
        return response?.email === email ? response?.devVerificationLink : undefined;
    },
	async register(payload: RegisterRequest): Promise<RegisterResponse> {
		const res = await api.post<RegisterResponse>("/auth/register", payload);
		pendingVerification = res.data.devVerificationLink ? res.data : undefined;
		return res.data;
	},

	async login(payload: LoginRequest): Promise<LoginResponse> {
		const res = await api.post<LoginResponse>("/auth/login", payload);
		localStorage.setItem(ACCESS_TOKEN_KEY, res.data.accessToken);
		return res.data;
	},

	async verifyEmail(token: string) {
		return api.post("/auth/verify-email", { token });
	},

	async resendVerification(email: string) {
		return api.post<Pick<RegisterResponse, "message" | "devVerificationLink" | "alreadyVerified">>("/auth/resend-verification", { email });
	},

	async forgotPassword(email: string) {
		return api.post("/auth/forgot-password", { email });
	},

	async changePassword(currentPassword: string, newPassword: string) {
		return api.post("/auth/change-password", { currentPassword, newPassword });
	},

	async resetPassword(token: string, password: string) {
		return api.post("/auth/reset-password", { token, password });
	},

	async logout() {
		try {
			await api.post("/auth/logout");
		} finally {
			localStorage.removeItem(ACCESS_TOKEN_KEY);
		}
	}
};
