<script setup lang="ts">
import { computed, nextTick, ref, watch } from "vue";
import api from "@/services/api";
import { Folder, ArrowRight, ArrowLeft as FolderBack } from "@element-plus/icons-vue";
import SortMenu from "@/components/SortMenu.vue";
import CreatedAt from "@/components/CreatedAt.vue";
import { useSortedOverview } from "@/composables/useSortedOverview";
import { useMobileLayout } from "@/composables/useMobileLayout";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { householdService } from "@/services/householdService";
import { recipeService } from "@/services/recepieService";
import type { List } from "@/models/List";
import type { Recipe } from "@/models/Recipe";
import { useHouseholdStore } from "@/stores/householdStore";
import { useUserStore } from "@/stores/userStore";
import type { Household } from "@/models/Household";
import { usePermissions } from "@/composables/permissionComp";
import { PERM } from "@/auth/perms";

const router = useRouter();
const route = useRoute();
const householdStore = useHouseholdStore();
const userStore = useUserStore();
const otherHouseholds = ref<Household[]>([]);
const switching = ref(false);
const { can } = usePermissions();

const loading = ref(false);
const loadError = ref("");
const search = ref("");
const recipes = ref<Recipe[]>([]);
const selectedRecipeId = ref<string | null>(null);
const isMobile = useMobileLayout();
const routeId = computed(() => typeof route.params.id === "string" ? route.params.id : "");
const showingRecipe = computed(() => isMobile.value && !!routeId.value);
const selectionPanel = ref<HTMLElement | null>(null);
const recipeHeading = ref<HTMLElement | null>(null);
const contentTab = ref<"ingredients" | "steps">("ingredients");
const deleting = ref(false);

const addDialogOpen = ref(false);
const addingToList = ref(false);
const listsLoading = ref(false);
const lists = ref<List[]>([]);
const selectedListId = ref("");
const targetServings = ref(1);

const householdId = computed(() => householdStore.activeHousehold?.id);

const { order, sorted } = useSortedOverview("listfairy.recipeOrder", recipes, recipe => recipe.title);
type Book = { id: string; name: string; folders: string[]; writable: boolean; personal: boolean };
const books = ref<Book[]>([]);
const scope = ref("home");
function changeScope(id: string, path = "") {
	scope.value = id;
	folder.value = path;
	search.value = "";
	selectedRecipeId.value = null;
	contentTab.value = "ingredients";
	if (routeId.value) router.replace("/recipes");
}
const folder = ref("");
const activeBook = computed(() => books.value.find(b => b.id === scope.value));
const destination = ref("");
const targetFolder = ref("");
const transferOpen = ref(false);
const saving = ref(false);
const targetBook = computed(() => books.value.find(b => b.id === destination.value));
const writable = computed(() => books.value.filter(b => b.writable));

const folderRows = computed(() => {
	const book = activeBook.value;
	const prefix = folder.value ? folder.value + "/" : "";
	const rows = book
		? book.folders.filter(path => path.startsWith(prefix) && !path.slice(prefix.length).includes("/"))
			.map(path => ({ id: book.id, path, name: path.slice(prefix.length) }))
		: books.value.map(b => ({ id: b.id, path: "", name: b.name }));
	return rows.filter(row => row.name.toLowerCase().includes(search.value.trim().toLowerCase()));
});

function parentFolder() {
	if (!folder.value) return changeScope("home");
	changeScope(scope.value, folder.value.split("/").slice(0, -1).join("/"));
}

async function addEntry(command: string) {
	const book = activeBook.value;
	if (command === "recipe") {
		await router.push({ path: "/recipes/new", query: book ? { collection: book.id, folder: folder.value || undefined } : {} });
		return;
	}
	const prefix = folder.value ? folder.value + "/" : "";
	try {
		const { value } = await ElMessageBox.prompt(book ? "Ordnername" : "Name des privaten Ordners", "Neuer Ordner", {
			confirmButtonText: "Anlegen", cancelButtonText: "Abbrechen",
			inputValidator: (name: string) => !!name?.trim() && !name.includes("/") && (prefix + name.trim()).length <= 120
				|| "Bitte einen gültigen Ordnernamen ohne / eingeben.",
		});
		const name = prefix + value.trim();
		const res = await api.post(book ? `/collections/${book.id}/folders` : "/collections", { name });
		await loadRecipes();
		changeScope(book?.id ?? res.data, book ? name : "");
	} catch (e) {
		if (e !== "cancel" && e !== "close") ElMessage.error("Ordner konnte nicht angelegt werden.");
	}
}

function openTransfer() {
	destination.value = selectedRecipe.value?.collectionId && can(PERM.RECIPE_EDIT) ? "" : writable.value[0]?.id ?? "";
	targetFolder.value = "";
	transferOpen.value = true;
}

async function transfer() {
	const recipe = selectedRecipe.value;
	if (!recipe || saving.value) return;
	saving.value = true;
	try {
		const body = { collectionId: destination.value || null, folder: targetFolder.value || null };
		if (destination.value === recipe.collectionId) {
			await api.put(`/collections/${destination.value}/recipes/${recipe.id}`, body);
			ElMessage.success("Ordner geändert");
		} else {
			await api.post(`/collections/copy/${householdId.value}/${recipe.id}`, body);
			ElMessage.success("Rezept kopiert");
		}
		transferOpen.value = false;
		await loadRecipes();
	} catch {
		ElMessage.error("Rezept konnte nicht gespeichert werden.");
	} finally {
		saving.value = false;
	}
}

const filteredRecipes = computed(() => {
	const term = search.value.trim().toLowerCase();

	return sorted.value.filter(recipe =>
		(scope.value === "home" ? !recipe.collectionId : recipe.collectionId === scope.value) &&
		(recipe.folder ?? "") === folder.value &&
		recipe.title.toLowerCase().includes(term)
	);
});

const selectedRecipe = computed(() => {
	if (routeId.value) return recipes.value.find(recipe => recipe.id === routeId.value) ?? null;
	if (isMobile.value) return null;
	return filteredRecipes.value.find(recipe => recipe.id === selectedRecipeId.value)
		?? filteredRecipes.value[0] ?? null;
});

const useQuantityFactor = computed(() =>
	!!selectedRecipe.value?.collectionId && selectedRecipe.value.baseServings === 1
);

const selectedName = computed(
	() => selectedRecipe.value?.title ?? "Kein Rezept ausgewählt"
);

const selectedIngredients = computed(
	() => selectedRecipe.value?.ingredients ?? []
);

const selectedSteps = computed(() => selectedRecipe.value?.steps ?? []);

async function loadRecipes() {
	const id = householdId.value;
	otherHouseholds.value = [];
	if (!id) {
		loading.value = false;
		loadError.value =
			"Kein Haushalt ausgewählt. Wähle zuerst einen Haushalt.";
		return;
	}

	loading.value = true;
	loadError.value = "";

	try {
		const [response, groups] = await Promise.all([recipeService.getAll(id), api.get<Book[]>("/collections")]);
		if (id !== householdId.value) return;
		books.value = groups.data;
		recipes.value = response.data;
		selectedRecipeId.value = routeId.value || null;
		if (routeId.value) {
			const linked = recipes.value.find(recipe => recipe.id === routeId.value);
			if (linked) {
				scope.value = linked.collectionId ?? "home";
				folder.value = linked.folder ?? "";
			}
		}
		if (!recipes.value.some(recipe => !recipe.collectionId)) void loadOtherHouseholds(id);
	} catch (e) {
		if (id !== householdId.value) return;
		console.error(e);
		recipes.value = [];
		selectedRecipeId.value = null;
		loadError.value =
			"Rezepte konnten nicht geladen werden. Bitte Seite neu laden oder später erneut versuchen.";
		ElMessage.error(loadError.value);
	} finally {
		if (id === householdId.value) loading.value = false;
	}
}

async function loadOtherHouseholds(id: string) {
	try {
		const { data } = await householdService.getAll();
		if (id !== householdId.value) return;
		otherHouseholds.value = data.filter(h => !h.archived && h.id !== id && (h.recipeCount ?? 0) > 0);
	} catch {
		// The link to the household overview remains available.
	}
}

async function switchHousehold(id: string) {
	if (switching.value) return;
	switching.value = true;
	try {
		await householdStore.selectHousehold(id);
		await userStore.loadMe();
	} catch {
		ElMessage.error("Haushalt konnte nicht gewechselt werden.");
	} finally {
		switching.value = false;
	}
}

function selectRecipe(id: string) {
	if (selectedRecipeId.value !== id) contentTab.value = "ingredients";
	selectedRecipeId.value = id;
	if (isMobile.value) {
		router.push({ name: "recipes", params: { id }, state: { fromRecipeList: true } });
	} else if (routeId.value) {
		router.replace({ name: "recipes", params: { id } });
	}
}

function showSelection() {
	if (window.history.state?.fromRecipeList) router.back();
	else router.replace("/recipes");
}

watch(routeId, async (id, previous) => {
	if (id) selectedRecipeId.value = id;
	addDialogOpen.value = false;
	if (!isMobile.value) return;
	await nextTick();
	if (id) {
		recipeHeading.value?.focus({ preventScroll: true });
	} else if (previous) {
		selectionPanel.value?.querySelector<HTMLButtonElement>("[data-last-recipe]")
			?.focus({ preventScroll: true });
	}
});

function goToRecipeEdit(id?: string) {
	if (!id) {
		return;
	}

	router.push(`/recipes/${id}/edit`);
}

async function openAddToListDialog() {
	if (!householdId.value || !selectedRecipe.value) {
		return;
	}

	targetServings.value = selectedRecipe.value.baseServings;
	addDialogOpen.value = true;

	if (lists.value.length > 0) {
		return;
	}

	listsLoading.value = true;

	try {
		const response = await householdService.getById(householdId.value);
		lists.value = (response.data.lists ?? []).filter(
			(list) => !list.archived && !list.todo
		);

		selectedListId.value =
			lists.value.find((list) => list.isDefault)?.id ??
			lists.value[0]?.id ??
			"";
	} finally {
		listsLoading.value = false;
	}
}

async function addToShoppingList() {
	if (!householdId.value || !selectedRecipe.value) {
		return;
	}

	if (!selectedListId.value) {
		ElMessage.error("Bitte wähle eine Liste aus");
		return;
	}

	addingToList.value = true;

	try {
		const response = await recipeService.addToList(
			householdId.value,
			selectedRecipe.value.id,
			{
				listId: selectedListId.value,
				servings: targetServings.value
			}
		);

		addDialogOpen.value = false;
		ElMessage.success(
			`${response.data.added} Zutaten zur Einkaufsliste hinzugefügt`
		);
	} catch (e) {
		console.error(e);
		ElMessage.error(
			"Zutaten konnten nicht hinzugefügt werden. Bitte erneut versuchen."
		);
	} finally {
		addingToList.value = false;
	}
}

async function deleteSelectedRecipe() {
	if (!householdId.value || !selectedRecipe.value) {
		return;
	}

	const recipe = selectedRecipe.value;

	try {
		await ElMessageBox.confirm(
			`"${recipe.title}" wirklich löschen?`,
			"Rezept löschen",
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
		await recipeService.deleteRecipe(householdId.value, recipe.id);
		recipes.value = recipes.value.filter((entry) => entry.id !== recipe.id);
		selectedRecipeId.value = filteredRecipes.value[0]?.id ?? null;
		if (routeId.value) router.replace("/recipes");
		ElMessage.success("Rezept gelöscht");
	} catch (e) {
		console.error(e);
		ElMessage.error(
			"Rezept konnte nicht gelöscht werden. Bitte erneut versuchen."
		);
	} finally {
		deleting.value = false;
	}
}

watch(householdId, () => {
	books.value = [];
	scope.value = "home";
	folder.value = "";
	search.value = "";
	recipes.value = [];
	lists.value = [];
	addDialogOpen.value = false;
	loadRecipes();
}, { immediate: true });
</script>

<template>
	<div class="g-page workspace-page recipes-page">
		<div class="g-page-inner recipe-layout">
			<div class="recipe-panels grid grid-cols-1 gap-[var(--panel-gap)] md:grid-cols-3">
				<section ref="selectionPanel" v-show="!showingRecipe" class="g-panel md:col-span-1">
					<div class="panel-heading flex items-center gap-1">
						<el-button v-if="activeBook" circle plain title="Eine Ebene zurück" aria-label="Eine Ebene zurück" @click="parentFolder">
							<el-icon><FolderBack /></el-icon>
						</el-button>
						<h1 class="mr-auto min-w-0 truncate" :title="folder || activeBook?.name">
							{{ folder.split("/").pop() || activeBook?.name || "Rezepte" }}
						</h1>
						<span class="g-chip g-chip-success">{{ filteredRecipes.length }}</span>
						<SortMenu v-model="order" />
						<el-dropdown v-if="!activeBook || activeBook.writable" trigger="click" placement="bottom-end" @command="addEntry">
							<el-button type="primary" circle class="panel-add plus-button" title="Hinzufügen" aria-label="Hinzufügen">
								<el-icon><Plus /></el-icon>
							</el-button>
							<template #dropdown>
								<el-dropdown-menu>
									<el-dropdown-item v-if="activeBook || can(PERM.RECIPE_EDIT)" command="recipe">Neues Rezept</el-dropdown-item>
									<el-dropdown-item command="folder">Neuer Ordner</el-dropdown-item>
								</el-dropdown-menu>
							</template>
						</el-dropdown>
					</div>

					<el-input
						v-model="search"
						class="mb-3"
						size="large"
						clearable
						placeholder="Rezepte und Ordner suchen…"
					/>

					<div class="recipe-scroll" v-loading="loading">
						<nav v-if="folderRows.length && !loadError" aria-label="Rezeptordner" class="recipe-list">
							<div v-if="filteredRecipes.length" class="group-label">Ordner</div>
							<button v-for="row in folderRows" :key="row.id + row.path" type="button"
								class="recipe-item folder-item" @click="changeScope(row.id, row.path)">
								<span class="overview-icon" aria-hidden="true"><el-icon :size="18"><Folder /></el-icon></span>
								<span class="recipe-item-title">{{ row.name }}</span>
								<el-icon aria-hidden="true" color="#675e69"><ArrowRight /></el-icon>
							</button>
						</nav>
						<div v-if="folderRows.length && filteredRecipes.length && !loadError" class="group-label recipe-divider">Rezepte</div>
						<div v-if="!loading && loadError" class="g-empty">
							<div class="g-empty-title">Laden fehlgeschlagen</div>
							<div class="g-empty-text">{{ loadError }}</div>
							<el-button
								class="mt-4"
								type="primary"
								round
								@click="loadRecipes"
							>
								Erneut versuchen
							</el-button>
						</div>

						<div
							v-else-if="!loading && !folderRows.length && filteredRecipes.length === 0"
							class="g-empty"
							:class="{ 'g-empty--fairy': recipes.length === 0 && !search.trim() }"
						>
							<div class="g-empty-title">{{ search.trim() ? "Keine Treffer" : "Noch keine Rezepte" }}</div>
							<div class="g-empty-text">
								{{ search.trim() ? 'Versuche einen anderen Suchbegriff.' : activeBook ? 'Hier sind noch keine Rezepte abgelegt.' : 'Im Haushalt „' + householdStore.activeHousehold?.name + '“ sind noch keine Rezepte gespeichert.' }}
							</div>
							<template v-if="!search.trim() && !activeBook">
								<div v-if="otherHouseholds.length" class="mt-4 text-sm font-semibold">Haushalt wechseln</div>
								<button v-for="home in otherHouseholds" :key="home.id" type="button"
									class="mt-2 flex w-full items-center justify-between gap-2 rounded-xl bg-primary-soft px-3 py-3 text-left text-sm text-primary"
									:disabled="switching" @click="switchHousehold(home.id)">
									<span class="min-w-0">{{ home.name }}</span>
									<span class="shrink-0">{{ home.recipeCount }} {{ home.recipeCount === 1 ? 'Rezept' : 'Rezepte' }}</span>
								</button>
								<RouterLink v-if="!otherHouseholds.length" to="/households" class="mt-3 inline-block text-sm text-primary">Haushalte ansehen</RouterLink>
							</template>
						</div>

						<ul v-else class="recipe-list">
							<li v-for="recipe in filteredRecipes" :key="recipe.id">
								<button
									type="button"
									class="recipe-item"
									:data-last-recipe="selectedRecipeId === recipe.id ? '' : undefined"
									:class="{ 'recipe-item--active': !isMobile && selectedRecipe?.id === recipe.id }"
									@click="selectRecipe(recipe.id)"
								>
									<span class="overview-icon" aria-hidden="true">
										<el-icon :size="18"><Dish /></el-icon>
									</span>
									<span class="flex min-w-0 flex-col gap-0.5">
										<span class="recipe-item-title">
											{{ recipe.title }}
										</span>
										<span class="recipe-item-meta flex w-full flex-wrap items-baseline justify-between gap-x-2">
											<span>
												{{ recipe.ingredients?.length ?? 0 }}
												{{ recipe.ingredients?.length === 1 ? "Zutat" : "Zutaten" }}
												<template v-if="recipe.prepTimeMinutes">
													· {{ recipe.prepTimeMinutes }} Min.
												</template>
											</span>
											<CreatedAt v-if="!recipe.collectionId" :value="recipe.createdAt" />
										</span>
									</span>
								</button>
							</li>
						</ul>
					</div>
				</section>

				<section v-show="!isMobile || showingRecipe" class="g-panel md:col-span-2">
					<div v-if="!selectedRecipe" class="g-empty recipe-scroll">
						<template v-if="routeId">
							<div class="g-empty-title">{{ loading ? "Rezept wird geladen …" : loadError || "Rezept nicht gefunden" }}</div>
							<el-button round class="mt-3" @click="showSelection">Zur Rezeptauswahl</el-button>
						</template>
						<div v-else class="g-empty-title">Wähle ein Rezept</div>
						<div v-if="!routeId" class="g-empty-text">
							Danach kannst du die Zutaten zur Einkaufsliste
							hinzufügen.
						</div>
					</div>

					<template v-else>
						<div
							class="panel-heading grid grid-cols-[minmax(0,1fr)_auto] items-start gap-2"
						>
							<div class="flex min-w-0 items-center gap-2">
								<el-button v-if="showingRecipe" circle plain class="shrink-0"
									title="Zur Rezeptauswahl" aria-label="Zur Rezeptauswahl" @click="showSelection">
									<el-icon><ArrowLeft /></el-icon>
								</el-button>
								<h2 ref="recipeHeading" tabindex="-1" :title="selectedName"
									:class="showingRecipe ? 'line-clamp-2 break-words' : 'truncate'">
									{{ selectedName }}
								</h2>
							</div>

							<div v-if="selectedRecipe.collectionId ? writable.some(b => b.id === selectedRecipe?.collectionId) : can(PERM.RECIPE_EDIT)" class="flex items-center justify-end">
								<el-button
									circle
									plain
									title="Rezept bearbeiten"
									@click="goToRecipeEdit(selectedRecipe.id)"
								>
									<el-icon>
										<Edit />
									</el-icon>
								</el-button>

								<el-button
									circle
									plain
									class="!ml-1"
									title="Rezept löschen"
									:loading="deleting"
									@click="deleteSelectedRecipe"
								>
									<el-icon class="text-danger">
										<Delete />
									</el-icon>
								</el-button>

							</div>
						</div>

						<el-button v-if="writable.length || (selectedRecipe.collectionId && can(PERM.RECIPE_EDIT))"
							class="mb-2" plain @click="openTransfer">Kopieren oder einordnen</el-button>
						<div class="cta-bar">
							<span v-if="!useQuantityFactor" class="text-sm text-muted">
								{{ selectedRecipe.baseServings }} {{ selectedRecipe.baseServings === 1 ? "Person" : "Personen" }}
							</span>
							<el-button
								type="primary"
								round
								class="shrink-0"
								:disabled="selectedIngredients.length === 0"
								@click="openAddToListDialog"
							>
								<el-icon class="mr-1"><ShoppingCart /></el-icon>
								Zur Einkaufsliste
							</el-button>
						</div>

						<div class="segmented" role="tablist">
							<button
								type="button"
								role="tab"
								class="segment"
								:class="{
									'segment--active':
										contentTab === 'ingredients'
								}"
								:aria-selected="contentTab === 'ingredients'"
								@click="contentTab = 'ingredients'"
							>
								Zutaten ({{ selectedIngredients.length }})
							</button>
							<button
								type="button"
								role="tab"
								class="segment"
								:class="{
									'segment--active': contentTab === 'steps'
								}"
								:aria-selected="contentTab === 'steps'"
								@click="contentTab = 'steps'"
							>
								Zubereitung ({{ selectedSteps.length }})
							</button>
						</div>

						<div class="recipe-scroll" :key="selectedRecipe.id + contentTab">
						<p v-if="!selectedRecipe.collectionId && selectedRecipe.description" class="mb-3 text-sm text-muted">{{ selectedRecipe.description }}</p>
						<div
							v-if="contentTab === 'ingredients'"
						>
							<div
								v-if="selectedIngredients.length === 0"
								class="g-empty"
							>
								<div class="g-empty-title">Keine Zutaten</div>
							</div>

							<ul v-else class="ingredient-list">
								<li
									v-for="ingredient in selectedIngredients"
									:key="
										ingredient.id ?? ingredient.sortIndex
									"
									class="ingredient-row"
								>
									<span class="ingredient-name">
										{{ ingredient.name }}
									</span>
									<span class="ingredient-qty">
										<template
											v-if="
												ingredient.quantity !== null ||
												ingredient.unitText
											"
										>
											{{ ingredient.quantity }}
											{{ ingredient.unitText }}
										</template>
									</span>
								</li>
							</ul>
						</div>

						<div v-else>
							<div
								v-if="selectedSteps.length === 0"
								class="g-empty"
							>
								<div class="g-empty-title">Keine Schritte</div>
							</div>

							<ol v-else class="space-y-3">
								<li
									v-for="(step, index) in selectedSteps"
									:key="step.id ?? step.sortIndex"
									class="grid grid-cols-[auto_minmax(0,1fr)] gap-3 rounded-xl border border-border bg-bg p-3"
								>
									<span
										class="flex h-7 w-7 items-center justify-center rounded-full bg-primary-soft text-sm font-semibold text-primary-deep"
									>
										{{ index + 1 }}
									</span>
									<p class="text-sm leading-6 text-ink">
										{{ step.instruction }}
									</p>
								</li>
							</ol>
						</div>
					</div>
					</template>
				</section>
			</div>

			<el-dialog v-model="transferOpen" title="Rezept ablegen" width="min(420px, 92vw)" append-to-body>
				<el-select v-model="destination" aria-label="Ziel" @change="targetFolder = ''">
					<el-option v-if="selectedRecipe?.collectionId && can(PERM.RECIPE_EDIT)" label="Aktueller Haushalt" value="" />
					<el-option v-for="b in writable" :key="b.id" :label="b.name" :value="b.id" />
				</el-select>
				<el-select v-if="targetBook?.folders.length" class="mt-3" v-model="targetFolder" aria-label="Unterordner">
					<el-option label="Direkt hier" value="" />
					<el-option v-for="path in targetBook.folders" :key="path" :value="path" />
				</el-select>
				<p v-if="!targetBook?.personal" class="mt-3">Alle mit Zugriff auf das Ziel können das Rezept lesen.</p>
				<template #footer>
					<el-button type="primary" :loading="saving" @click="transfer">
						{{ destination === selectedRecipe?.collectionId ? "Verschieben" : "Kopie erstellen" }}
					</el-button>
				</template>
			</el-dialog>
			<el-dialog
				v-model="addDialogOpen"
				title="Zur Einkaufsliste hinzufügen"
				width="92%"
				class="max-w-[420px]"
				align-center
			>
				<p v-if="selectedRecipe" class="mb-4 text-sm text-muted">
					Zutaten aus „{{ selectedRecipe.title }}“<template v-if="!useQuantityFactor">
						für {{ targetServings }} {{ targetServings === 1 ? "Person" : "Personen" }}</template>.
					<span v-if="selectedRecipe.collectionId">Nur Zahlenmengen werden skaliert. Alle mit Zugriff auf die Liste sehen die übernommenen Zutaten und den Rezeptnamen.</span>
				</p>

				<el-form label-position="top" v-loading="listsLoading">
					<el-form-item label="Einkaufsliste">
						<el-select
							v-model="selectedListId"
							size="large"
							class="!w-full"
							placeholder="Liste auswählen"
						>
							<el-option
								v-for="list in lists"
								:key="list.id"
								:label="list.title"
								:value="list.id"
							/>
						</el-select>
					</el-form-item>

					<el-form-item :label="useQuantityFactor ? 'Mengenfaktor (1 = Originalmenge)' : 'Personen'">
						<el-input-number
							v-model="targetServings"
							:min="1"
							size="large"
							class="!w-full"
						/>
					</el-form-item>
				</el-form>

				<template #footer>
					<el-button @click="addDialogOpen = false">
						Abbrechen
					</el-button>
					<el-button
						type="primary"
						:loading="addingToList"
						:disabled="!selectedListId"
						@click="addToShoppingList"
					>
						Zutaten hinzufügen
					</el-button>
				</template>
			</el-dialog>
		</div>
	</div>
</template>

<style scoped>
.recipe-list {
	margin: 0;
	padding: 0;
	list-style: none;
	display: flex;
	flex-direction: column;
	gap: 8px;
}

.recipe-item {
	display: grid;
	grid-template-columns: 40px minmax(0, 1fr);
	width: 100%;
	align-items: center;
	gap: 12px;
	padding: 12px 14px;
	border: 1px solid rgba(38, 33, 42, 0.06);
	border-radius: 0.9rem;
	background: #faf7f8;
	text-align: left;
	cursor: pointer;
	transition:
		background 0.15s ease,
		border-color 0.15s ease;
}

.folder-item {
	grid-template-columns: 40px minmax(0, 1fr) auto;
	background: transparent;
	border-color: #dac8d3;
}

.group-label {
	padding: 2px 4px;
	font-size: 0.75rem;
	font-weight: 600;
	color: #675e69;
}

.recipe-divider {
	margin: 14px 0 6px;
	border-top: 1px solid #dac8d3;
	padding-top: 12px;
}

@media (min-width: 768px) and (hover: hover) and (pointer: fine) {
	.recipe-item:hover {
		background: #f4ebf0;
		border-color: #dac8d3;
	}
}

.recipe-item--active {
	background: rgba(233, 220, 228, 0.8);
	border-color: #c3a9ba;
}

.recipe-item-title {
	font-weight: 600;
	color: #26212a;
}

.recipe-item--active .recipe-item-title {
	color: #583149;
}

.recipe-item-meta {
	font-size: 0.75rem;
	color: #675e69;
}

.recipes-page, .recipe-layout, .recipe-panels {
	height: 100%;
	min-height: 0;
}
.recipe-panels { grid-template-rows: minmax(0, 1fr); }
.recipe-panels > section {
	display: flex;
	flex-direction: column;
	min-height: 0;
	min-width: 0;
}
.recipe-panels > section > * { flex-shrink: 0; }
.recipe-panels > section > .recipe-scroll {
	flex: 1 1 0;
	min-height: 0;
	overflow-y: auto;
	overscroll-behavior: contain;
	overflow-wrap: anywhere;
	padding: 2px;
}
.cta-bar {
	display: flex;
	align-items: center;
	gap: 4px;
	margin-bottom: 12px;
}
.cta-bar > .el-button {
	margin-left: auto;
}
.segmented {
	margin-bottom: 10px;
	display: grid;
	grid-template-columns: 1fr 1fr;
	gap: 4px;
	padding: 4px;
	border-radius: 9999px;
	background: #f1ebef;
}

.segment {
	padding: 10px 12px;
	border: none;
	border-radius: 9999px;
	background: transparent;
	font-size: 0.875rem;
	font-weight: 600;
	color: #675e69;
	cursor: pointer;
}

.segment--active {
	background: #fff;
	color: #583149;
	box-shadow: 0 1px 3px rgba(38, 33, 42, 0.08);
}

.ingredient-list {
	margin: 0;
	padding: 0;
	list-style: none;
}

.ingredient-row {
	display: grid;
	grid-template-columns: minmax(0, 1fr) auto;
	gap: 12px;
	align-items: baseline;
	padding: 12px 0;
	border-bottom: 1px solid #f1ebef;
}

.ingredient-row:last-child {
	border-bottom: none;
}

.ingredient-name {
	color: #26212a;
	font-weight: 500;
}

.ingredient-qty {
	font-size: 0.9rem;
	font-variant-numeric: tabular-nums;
	font-weight: 600;
	color: #574e58;
	white-space: nowrap;
}
@media (max-width: 767px) {
	.recipe-panels { grid-template: minmax(0, 1fr) / minmax(0, 1fr); }
	.recipe-panels > section { padding: 8px 12px; }
	.cta-bar, .segmented, .recipe-panels .mb-3 { margin-bottom: 6px; }
	.recipe-item { min-height: 48px; padding: 6px 10px; }
	.recipe-list { gap: 4px; }
	.segment { font-size: 0.8rem; padding: 6px 2px; }
}
@media (max-height: 540px) {
	.recipe-panels > section > .recipe-scroll { min-height: 48px; }
	.recipe-panels > section { overflow-y: auto; }
}
</style>
