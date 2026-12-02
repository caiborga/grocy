import { RegisterRequest, RegisterResponse } from "@/models/Register";
import type { MagicSettings } from "@/models/Me";
import api from "@/services/api";

export const userService = {
	register(payload: RegisterRequest) {
		return api.post<RegisterResponse>("/users", payload);
	},

	me() {
		return api.get("/me");
	},

	setActiveHousehold(householdId: string) {
		return api.patch(`/me/active-household/${householdId}`);
	},

	setMagicMode({ magicMode, ...effects }: Partial<MagicSettings>) {
		return api.patch("/me/magic-mode", { enabled: magicMode, ...effects });
	},

	exportData() {
		return api.get("/me/export");
	},

	deleteAccount() {
		return api.delete("/me");
	}
};
