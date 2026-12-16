<template>
	<section class="g-panel" aria-labelledby="security-title">
		<h2 id="security-title" class="font-display text-lg font-bold text-ink">Sicherheit</h2>
		<form class="mt-3 grid gap-3" @submit.prevent="save" @input="error = ''">
			<input type="hidden" autocomplete="username" :value="email" />
			<div class="grid gap-3 md:grid-cols-3">
				<div v-for="field in fields" :key="field.key">
					<label class="mb-1 block text-sm font-medium" :for="field.key">{{ field.label }}</label>
					<el-input :id="field.key" v-model="values[field.key]" type="password" show-password
						:autocomplete="field.key === 'current' ? 'current-password' : 'new-password'"
						:disabled="saving" required />
				</div>
			</div>
			<p class="g-page-sub">Das neue Passwort muss 8 bis 72 Zeichen lang sein. Andere Sitzungen werden abgemeldet.</p>
			<p v-if="error" role="alert" class="text-sm text-danger">{{ error }}</p>
			<el-button class="justify-self-start" native-type="submit" round type="primary" :loading="saving">
				Passwort ändern
			</el-button>
		</form>
	</section>
</template>

<script setup lang="ts">
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { isAxiosError } from "axios";
import { authService } from "@/services/authService";

defineProps<{ email: string }>();
const fields = [
	{ key: "current", label: "Aktuelles Passwort" },
	{ key: "next", label: "Neues Passwort" },
	{ key: "repeat", label: "Neues Passwort wiederholen" },
] as const;
const values = reactive({ current: "", next: "", repeat: "" });
const saving = ref(false);
const error = ref("");

async function save() {
	if (saving.value) return;
	const { current, next, repeat } = values;
	if (!current.trim() || !next.trim() || next.length < 8 || next.length > 72) {
		error.value = "Bitte gib dein aktuelles Passwort und ein neues Passwort mit 8 bis 72 Zeichen ein.";
		return;
	}
	if (new TextEncoder().encode(next).length > 72) {
		error.value = "Das neue Passwort ist zu lang. Sonderzeichen können mehrere der 72 erlaubten Bytes belegen.";
		return;
	}
	if (next !== repeat) {
		error.value = "Die neuen Passwörter stimmen nicht überein.";
		return;
	}
	if (current === next) {
		error.value = "Das neue Passwort muss sich vom aktuellen unterscheiden.";
		return;
	}
	saving.value = true;
	error.value = "";
	try {
		await authService.changePassword(current, next);
		values.current = values.next = values.repeat = "";
		ElMessage.success("Passwort geändert. Du bleibst hier angemeldet.");
	} catch (e) {
		const response = isAxiosError(e) ? e.response : undefined;
		if (response?.status === 429) error.value = "Zu viele Versuche. Bitte warte einige Minuten.";
		else if (response?.status === 401) error.value = "Bitte melde dich erneut an.";
		else if (response?.data?.code === "bad_request") error.value = response.data.message;
		else error.value = "Passwortänderung fehlgeschlagen. Bitte versuche es erneut.";
	} finally {
		saving.value = false;
	}
}
</script>
