<template>
	<div class="g-page workspace-page">
		<div class="g-page-inner flex flex-col gap-[var(--panel-gap)]">
			<section v-if="me" class="g-panel [overflow-wrap:anywhere]" aria-label="Dein Konto">
				<div class="flex items-center gap-3">
					<span class="overview-icon shrink-0" aria-hidden="true">
						<el-icon :size="18"><User /></el-icon>
					</span>
					<div class="min-w-0">
						<h1 class="font-display text-xl font-bold text-ink">
							<span class="sr-only">Nutzername </span>{{ me.name || "Dein Konto" }}
						</h1>
						<p class="text-sm text-muted">{{ me.email }}</p>
					</div>
				</div>
				<dl class="mt-3 flex flex-wrap gap-x-8 gap-y-2 border-t border-border pt-3 text-sm text-ink">
					<div v-if="created">
						<dt class="text-xs text-muted">Mitglied seit</dt>
						<dd><time :datetime="created.toISOString()">{{ created.toLocaleDateString("de-DE", { dateStyle: "long" }) }}</time></dd>
					</div>
					<div v-if="householdStore.activeHousehold">
						<dt class="text-xs text-muted">Aktiver Haushalt</dt>
						<dd>{{ householdStore.activeHousehold.name }}</dd>
					</div>
					<div v-if="householdStore.activeHousehold && roleLabels[me.role]">
						<dt class="text-xs text-muted">Rolle im Haushalt</dt>
						<dd>{{ roleLabels[me.role] }}</dd>
					</div>
				</dl>
			</section>

			<PasswordSettings v-if="me" :key="me.id" :email="me.email" />

			<section class="g-panel" aria-labelledby="legal-heading">
				<h2 id="legal-heading" class="font-display text-lg font-bold text-ink">Rechtliches</h2>
				<LegalFooter class="account-legal" />
			</section>

			<section class="g-panel">
				<label class="flex items-center justify-between gap-4">
					<span>
						<span class="block font-display text-lg font-bold text-ink">Magic Mode</span>
						<span class="g-page-sub block">Magische Effekte in der App.</span>
					</span>
					<span class="relative inline-flex shrink-0">
						<input
							type="checkbox"
							class="h-5 w-5 accent-primary"
							:checked="userStore.magicModeEnabled"
							:disabled="!userStore.me || savingMagicMode"
							@change="saveMagicMode"
						/>
						<MagicDust v-if="userStore.magicModeEnabled && showMagicPreview" @finished="showMagicPreview = false" />
					</span>
				</label>

				<fieldset v-if="userStore.magicModeEnabled" class="mt-4 space-y-3 border-t border-border pt-4" :disabled="savingMagicMode">
					<legend class="sr-only">Magic-Mode-Effekte</legend>
					<label
						v-for="effect in magicEffects"
						:key="effect.key"
                        v-show="effect.key !== 'magicCursorTrail' || hasMouse"
						class="flex items-center justify-between gap-4 text-sm text-ink"
					>
						{{ effect.label }}
						<input
							type="checkbox"
							class="h-5 w-5 shrink-0 accent-primary"
							:checked="userStore.me[effect.key] ?? effect.defaultEnabled ?? true"
							@change="saveMagicMode($event, effect.key, effect.defaultEnabled)"
						/>
					</label>
				    <label v-if="userStore.me.magicBackground" class="block text-sm">
                        <span class="flex justify-between">Intensität <span>{{ intensity }} %</span></span>
                        <input type="range" min="5" max="100" step="5" class="w-full accent-primary"
                            aria-label="Intensität des magischen Hintergrunds" :value="intensity"
                            @input="userStore.backgroundPreview = $event.target.valueAsNumber"
                            @change="saveIntensity" />
                    </label>
                </fieldset>
			</section>

			<section class="g-panel">
				<h2 class="font-display text-lg font-bold text-ink mb-2">
					Deine Daten
				</h2>
				<p class="g-page-sub mb-4">
					Du kannst eine Kopie deiner personenbezogenen und
					fachlichen Daten herunterladen.
				</p>
				<el-button type="primary" round :loading="exporting" @click="exportData">
					Daten exportieren
				</el-button>
			</section>

			<section class="g-panel">
				<h2 class="font-display text-lg font-bold text-ink mb-2">
					Account löschen
				</h2>
				<p class="g-page-sub mb-4">
					Gemeinsame Haushaltsdaten anderer Mitglieder bleiben
					erhalten. Wenn du alleiniger Eigentümer eines Haushalts mit
					weiteren Mitgliedern bist, musst du das Eigentum zuerst
					übertragen.
				</p>
				<el-button type="danger" round plain :loading="deleting" @click="deleteAccount">
					Account löschen
				</el-button>
			</section>

		</div>
	</div>
</template>

<script setup>
import { ref, computed, onBeforeUnmount } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { userService } from "@/services/userService";
import { useUserStore } from "@/stores/userStore";
import { useHouseholdStore } from "@/stores/householdStore";
import { User } from "@element-plus/icons-vue";
import LegalFooter from "@/components/LegalFooter.vue";
import PasswordSettings from "@/components/PasswordSettings.vue";
import MagicDust from "@/components/MagicDust.vue";

const router = useRouter();
const userStore = useUserStore();
const householdStore = useHouseholdStore();
const me = computed(() => userStore.me);
const roleLabels = { OWNER: "Besitzer", EDITOR: "Bearbeiter", VIEWER: "Betrachter" };
const created = computed(() => {
	const date = new Date(me.value?.createdAt);
	return me.value?.createdAt && Number.isFinite(date.getTime()) ? date : null;
});
const exporting = ref(false);
const deleting = ref(false);
const savingMagicMode = ref(false);
const showMagicPreview = ref(false);
const mouseQuery = window.matchMedia("(hover: hover) and (pointer: fine)");
const hasMouse = ref(mouseQuery.matches);
function updateMouse() { hasMouse.value = mouseQuery.matches; }
mouseQuery.addEventListener("change", updateMouse);
onBeforeUnmount(() => {
    mouseQuery.removeEventListener("change", updateMouse);
    userStore.backgroundPreview = null;
});

const intensity = computed(() => userStore.backgroundPreview ?? userStore.me?.magicBackgroundIntensity ?? 100);
async function saveIntensity(event) {
    savingMagicMode.value = true;
    try {
        await userStore.setMagicMode({ magicBackgroundIntensity: event.target.valueAsNumber });
    } catch {
        ElMessage.error("Intensität konnte nicht gespeichert werden.");
    } finally {
        userStore.backgroundPreview = null;
        savingMagicMode.value = false;
    }
}

const magicEffects = [
	{ key: "magicCursorTrail", label: "Feenstaubspur am Mauszeiger" },
	{ key: "magicCheckFairy", label: "Feenflug beim Abhaken" },
	{ key: "magicCheckDust", label: "Feenstaub beim Abhaken" },
	{ key: "magicBackground", label: "Magischer Hintergrund", defaultEnabled: false }
];

async function saveMagicMode(event, key = "magicMode", defaultEnabled = true) {
	const input = event.currentTarget;
	const enabled = input.checked;
	savingMagicMode.value = true;
	showMagicPreview.value = false;
	try {
		await userStore.setMagicMode({ [key]: enabled });
		showMagicPreview.value = key === "magicMode" && enabled && userStore.me?.magicCheckDust !== false;
	} catch (error) {
		console.error(error);
		input.checked = userStore.me?.[key] ?? (key !== "magicMode" && defaultEnabled);
		ElMessage.error("Magic Mode konnte nicht gespeichert werden.");
	} finally {
		savingMagicMode.value = false;
	}
}

async function exportData() {
	exporting.value = true;
	try {
		const res = await userService.exportData();
		const blob = new Blob([JSON.stringify(res.data, null, 2)], {
			type: "application/json"
		});
		const url = URL.createObjectURL(blob);
		const link = document.createElement("a");
		link.href = url;
		link.download = "ListFairy-export.json";
		link.click();
		URL.revokeObjectURL(url);
		ElMessage.success("Export heruntergeladen");
	} catch (e) {
		console.error(e);
		ElMessage.error("Export fehlgeschlagen. Bitte später erneut versuchen.");
	} finally {
		exporting.value = false;
	}
}

async function deleteAccount() {
	try {
		await ElMessageBox.confirm(
			"Account wirklich löschen? Diese Aktion kann nicht rückgängig gemacht werden.",
			"Account löschen",
			{
				confirmButtonText: "Löschen",
				cancelButtonText: "Abbrechen",
				type: "warning"
			}
		);
	} catch {
		return;
	}

	deleting.value = true;
	try {
		await userService.deleteAccount();
		await userStore.logout();
		ElMessage.success("Account gelöscht");
		router.push("/");
	} catch (e) {
		const code = e?.response?.data?.code;
		if (code === "ownership_transfer_required") {
			ElMessage.error(
				"Bitte übertrage zuerst das Eigentum an Haushalten mit weiteren Mitgliedern."
			);
			router.push("/households");
		} else {
			ElMessage.error("Account konnte nicht gelöscht werden.");
		}
	} finally {
		deleting.value = false;
	}
}
</script>

<style scoped>
.account-legal {
	justify-content: flex-start;
	margin-top: 4px;
	flex-wrap: wrap;
	font-size: 0.875rem;
	font-weight: 600;
}
.account-legal :deep(a) {
	color: var(--g-primary);
	text-decoration: underline;
	text-underline-offset: 3px;
	padding-block: 4px;
}
</style>
