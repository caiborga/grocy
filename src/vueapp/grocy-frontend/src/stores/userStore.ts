import { ACCESS_TOKEN_KEY } from "@/constants/auth";
import { LoginRequest } from "@/models/Login";
import type { MagicSettings, Me } from "@/models/Me";
import { RegisterRequest } from "@/models/Register";
import { authService } from "@/services/authService";
import { userService } from "@/services/userService";
import { defineStore } from "pinia";
import { computed, ref } from "vue";
import { useHouseholdStore } from "./householdStore";

function hasMagicEffects(settings: MagicSettings) {
	return settings.magicCursorTrail !== false || settings.magicCheckFairy !== false
		|| settings.magicCheckDust !== false || settings.magicBackground === true;
}

export const useUserStore = defineStore("user", () => {
	const me = ref<Me | null>(null);
	const loading = ref(false);

	const token = ref<string | null>(localStorage.getItem(ACCESS_TOKEN_KEY));

	const isAuthenticated = computed(() => !!token.value);

	const activeHouseholdId = computed(
		() => me.value?.activeHouseholdId ?? null
	);

	const role = computed(() => me.value?.role ?? null);
	const backgroundPreview = ref<number | null>(null);
	const disablingMagicModeFor = ref<string | null>(null);
	const magicModeEnabled = computed(
		() => me.value?.magicMode === true && hasMagicEffects(me.value)
			&& disablingMagicModeFor.value !== me.value.id
	);

	async function loadMe(force = false) {
		if (!token.value) {
			me.value = null;
			return;
		}

		if (loading.value && !force) return;

		loading.value = true;
		try {
			const res = await userService.me();
			me.value = res.data;
		} finally {
			loading.value = false;
		}
	}

	async function login(payload: LoginRequest) {
		const data = await authService.login(payload);
		token.value = data.accessToken;

		await loadMe(true);

		const householdStore = useHouseholdStore();

		if (me.value?.activeHouseholdId) {
			await householdStore.loadActiveHousehold();
		} else {
			householdStore.activeHousehold = null;
			householdStore.activeHouseholdId = null;
		}
	}

	async function logout() {
		try {
			await authService.logout();
		} finally {
			token.value = null;
			me.value = null;
			localStorage.removeItem(ACCESS_TOKEN_KEY);

			const householdStore = useHouseholdStore();
			householdStore.activeHousehold = null;
			householdStore.activeHouseholdId = null;
		}
	}

	async function setActiveHousehold(householdId: string) {
		await userService.setActiveHousehold(householdId);
		if (me.value) me.value.activeHouseholdId = householdId;

		const householdStore = useHouseholdStore();
		await householdStore.loadActiveHousehold();
	}

	async function register(payload: RegisterRequest) {
		return authService.register(payload);
	}

	async function setMagicMode(settings: Partial<MagicSettings>) {
		const account = me.value;
		if (!account) return;
		const { id: userId } = account;
		const anyEffects = hasMagicEffects({ ...account, ...settings });
		const disabling = settings.magicMode === false || (settings.magicMode !== true && !anyEffects);
		if (disabling) disablingMagicModeFor.value = userId;
		try {
			await userService.setMagicMode(settings);
			if (me.value?.id !== userId) return;
			Object.assign(me.value, settings);
			if (!hasMagicEffects(me.value)) {
				if (settings.magicMode === true) me.value.magicCheckDust = true;
				else me.value.magicMode = false;
			}
		} finally {
			if (disabling && disablingMagicModeFor.value === userId) disablingMagicModeFor.value = null;
		}
	}

	return {
		me,
		isAuthenticated,
		activeHouseholdId,
		role,
		backgroundPreview,
		magicModeEnabled,
		loadMe,
		login,
		logout,
		register,
		setMagicMode,
		setActiveHousehold
	};
});
