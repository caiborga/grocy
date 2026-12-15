<template>
	<div class="g-page">
		<div class="g-page-inner-narrow space-y-4">
			<section class="g-panel">
				<h1 class="g-page-title">Einstellungen</h1>
				<p class="g-page-sub">
					Kontoeinstellungen, Datenexport und Löschung.
				</p>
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

			<LegalFooter />
		</div>
	</div>
</template>

<script setup>
import { ref, computed, onBeforeUnmount } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { userService } from "@/services/userService";
import { useUserStore } from "@/stores/userStore";
import LegalFooter from "@/components/LegalFooter.vue";
import MagicDust from "@/components/MagicDust.vue";

const router = useRouter();
const userStore = useUserStore();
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
