<template>
	<div class="g-page workspace-page list-page" :class="{ 'is-todo': list?.todo, 'is-compact': compactHeader }">
        <ListPresence v-if="list" :users="otherPresentUsers" :connected="liveConnected" />
		<div class="g-page-inner md:max-w-xl list-panels" v-loading="pageLoading">
			<header class="g-panel">
				<div class="grid grid-cols-[minmax(0,1fr)_auto] items-center gap-3">
					<div class="min-w-0">
						<ListSwitcher v-if="list" :current="list" />
						<h1 v-else class="g-panel-title">Liste</h1>

						<p class="g-page-sub" v-if="list">
							{{ list.todo ? "To-dos" : "Einkauf" }}{{ list.isDefault ? " · Standardliste" : "" }}

							<span
								v-if="list.archived"
								class="g-chip ml-2 !h-6 !px-2 text-xs"
							>
								Archiviert
							</span>
						</p>
					</div>

					<div class="flex items-center justify-end gap-1">
						<el-button
							v-if="list && can(PERM.LIST_EDIT)"
							circle
							plain
							title="Liste umbenennen"
							@click="openRenameListModal()"
						>
							<el-icon :size="18">
								<Edit />
							</el-icon>
						</el-button>

						<el-button
							v-if="list"
							circle
							plain
							class="!ml-0"
							:disabled="list.isDefault"
							@click="toggleDefault(list)"
							:title="
								list.isDefault
									? 'Standardliste'
									: 'Als Standardliste setzen'
							"
						>
							<el-icon
								:size="18"
								:class="
									list.isDefault
										? 'text-amber-500'
										: 'text-muted'
								"
							>
								<StarFilled v-if="list.isDefault" />
								<Star v-else />
							</el-icon>
						</el-button>
						<FocusToggle v-if="list" v-model="compactHeader" class="!ml-0 summary-toggle" aria-controls="list-summary" />
					</div>
				</div>

				<div v-if="list" id="list-summary" class="list-summary">
					<div
						class="mb-2 flex items-center justify-between text-sm text-muted"
					>
						<span>
							{{ list.stats.checked }} /
							{{ list.stats.total }} erledigt
						</span>

						<span v-if="list.stats.total > 0" class="font-semibold text-primary">
							{{ progressPercent }}%
						</span>
					</div>

					<div
						class="list-progress h-2 w-full overflow-hidden rounded-full"
						role="progressbar"
						aria-label="Erledigte Einträge"
						:aria-valuenow="progressPercent"
					>
						<div
							class="list-progress-fill h-2 rounded-full transition-[width] duration-300"
							:style="{ width: progressPercent + '%' }"
						/>
					</div>

					<div class="list-stats mt-3 grid grid-cols-2 gap-2">
						<div class="rounded-xl open-stat px-3 py-3">
							<div class="text-xs font-medium text-muted">
								Offen
							</div>
							<div class="font-display text-xl font-bold text-ink">
								{{ openCount }}
							</div>
						</div>

						<div class="rounded-xl bg-bg px-3 py-3">
							<div class="text-xs font-medium text-muted">
								Erledigt
							</div>
							<div class="font-display text-xl font-bold text-ink">
								{{ doneCount }}
							</div>
						</div>
					</div>

				</div>
			</header>

			<div class="g-panel list-body">
				<div v-if="can(PERM.LIST_EDIT)" class="list-entry mb-4 space-y-2">
					<div class="flex gap-2">
						<el-input
							v-model="newItem"
							:placeholder="list?.todo ? 'Neue Aufgabe …' : 'Neues Item hinzufügen…'"
							clearable
							size="large"
							class="!w-full"
							@keyup.enter="addItem"
						/>

						<el-button
							circle
							plain
							size="large"
							:title="list?.todo ? 'Priorität, Gruppe und Termin' : 'Menge, Einheit & Marke'"
							class="!m-0"
							@click="showAddDetails = !showAddDetails"
						>
							<el-icon>
								<MoreFilled />
							</el-icon>
						</el-button>

						<el-button
							type="primary"
							circle
							size="large"
							class="!m-0 plus-button"
							:disabled="
								!list ||
								!newItem.trim() ||
								adding ||
								hasQuantityUnitMismatch(newQuantity, newUnitText)
							"
							:loading="adding"
							title="Hinzufügen"
							@click="addItem"
						>
							<el-icon>
								<Plus />
							</el-icon>
						</el-button>
					</div>

					<TodoFields v-if="list?.todo && showAddDetails" v-model="newTodo" :groups="groups" />
                    <transition v-if="!list?.todo" name="details">
						<div
							v-if="showAddDetails"
							class="grid grid-cols-2 gap-2"
						>
							<el-input
								v-model="newQuantity"
								type="number"
								placeholder="Menge"
								clearable
								size="large"
								class="!w-full"
							/>

							<el-autocomplete
								v-model="newUnitText"
								:fetch-suggestions="queryUnits"
								placeholder="Einheit"
								clearable
								size="large"
								class="!w-full"
							/>

							<el-input
								v-model="newBrand"
								placeholder="Marke / Hersteller (optional)"
								clearable
								size="large"
								class="col-span-2 !w-full"
							/>
						</div>
					</transition>
				</div>

				<div class="list-toolbar mb-2 flex shrink-0 items-center gap-2">
					<h2 class="min-w-0 flex-1 truncate text-sm font-semibold text-muted" :title="filterSummary">
						{{ filterSummary }} ({{ visibleItems.length }})
					</h2>
					<div v-if="list?.todo && can(PERM.LIST_EDIT) && can(PERM.ITEM_RENAME)" ref="groupToolbar" class="flex"></div>
					<el-button circle class="!m-0" :type="hasFilters ? 'primary' : 'default'"
						:aria-label="hasFilters ? 'Filter ändern: ' + filterSummary : 'Filtern'"
						:title="hasFilters ? 'Filter ändern' : 'Filtern'" aria-haspopup="dialog"
						@click="filterOpen = true">
						<el-icon :size="16"><Filter /></el-icon>
					</el-button>
					<SortMenu v-model="selectedSort" />
				</div>

				<el-dialog v-model="filterOpen" title="Liste filtern" class="list-menu"
					append-to-body align-center destroy-on-close @closed="groupQuery = ''">
					<h3 class="mb-2 text-sm font-semibold text-muted">Status</h3>
					<div class="flex shrink-0 gap-1">
						<button v-for="option in filterOptions" :key="option.value" type="button"
							class="filter-chip min-h-11 flex-1" :aria-pressed="selectedFilter === option.value"
							:class="{ 'filter-chip--active': selectedFilter === option.value }"
							@click="selectStatus(option.value)">
							{{ option.label }}
						</button>
					</div>
					<template v-if="list?.todo">
						<h3 class="mb-2 mt-4 text-sm font-semibold text-muted">Gruppe</h3>
						<el-input v-if="groups.length > 6" v-model="groupQuery" clearable
							class="mb-2 shrink-0" placeholder="Gruppe suchen" aria-label="Gruppe suchen" />
						<div class="min-h-0 overflow-y-auto overscroll-contain">
							<button v-for="option in groupOptions" :key="option.value" type="button"
								class="flex min-h-11 w-full items-center justify-between gap-2 rounded-xl px-3 py-2 text-left hover:bg-bg"
								:class="{ 'bg-primary-soft text-primary': groupFilter === option.value }"
								:aria-pressed="groupFilter === option.value"
								@click="groupFilter = option.value">
								<span class="[overflow-wrap:anywhere]">{{ option.label }}</span>
								<el-icon v-if="groupFilter === option.value"><Check /></el-icon>
							</button>
							<p v-if="!groupOptions.length" class="p-3 text-sm text-muted">Keine Gruppe gefunden</p>
						</div>
					</template>
					<template #footer>
						<el-button round :disabled="!hasFilters && !groupQuery" @click="resetFilters">Zurücksetzen</el-button>
						<el-button round type="primary" @click="filterOpen = false">Fertig</el-button>
					</template>
				</el-dialog>

				<div ref="rowScroller" class="list-scroll" tabindex="0" role="region"
                    aria-label="Listeneinträge">
                <div
                    v-if="!list?.todo && !openItems.length && !doneItems.length"
					class="g-empty"
					:class="{ 'g-empty--fairy': list && !pageLoading && selectedFilter === 'all' && list.stats.total === 0 }"
				>
					<div class="g-empty-title">
						{{
							selectedFilter === "all"
								&& groupFilter === "*" ? "Noch keine Einträge"
								: "Keine Einträge für diesen Filter"
						}}
					</div>
					<div v-if="can(PERM.LIST_EDIT) && selectedFilter === 'all'" class="g-empty-text">
						{{ groupFilter === '*' ? 'Füge oben deinen ersten Eintrag hinzu.' : 'Wähle eine andere Gruppe oder füge eine Aufgabe hinzu.' }}
					</div>
					<div v-else-if="selectedFilter !== 'all'" class="g-empty-text">
						Wechsle den Filter oder füge neue Items hinzu.
					</div>
				</div>

				<div v-else>
					<section v-if="list?.todo || openItems.length">
						<ListRows :list="list" :items="displayedRows" :groups="groups" :group-toolbar="groupToolbar"
                            :filter="groupFilter" :status="selectedFilter" :editable="can(PERM.LIST_EDIT) && can(PERM.ITEM_RENAME)"
                            @updated="applyGroupChange" v-slot="{ item }">
                            <div
								class="group grid min-w-0 flex-1 grid-cols-[auto_minmax(0,1fr)_auto] items-center py-2.5"
                                :class="item.todo ? 'gap-2' : 'gap-3 sm:grid-cols-[auto_minmax(0,1fr)_90px_auto]'"
							>
								<span class="relative inline-flex">
									<input
										type="checkbox"
                                        :aria-label="item.title"
                                        :class="item.todo ? 'h-6 w-6' : 'h-4 w-4'"
                                        class="cursor-pointer accent-primary disabled:opacity-50"
										v-model="item.checked"
										:disabled="togglingIds.has(item.id) || heldRows.has(item.id)"
										@change="toggle(item, $event)"
									/>
									<MagicDust
										v-if="heldRows.get(item.id)?.flight || heldRows.get(item.id)?.dust"
										:flight="heldRows.get(item.id).flight"
										:dust="heldRows.get(item.id).dust"
										@finished="releaseCheckedRow(item.id)"
									/>
								</span>

								<div class="min-w-0">
									<div class="flex min-w-0 items-center gap-1.5">
										<span class="text-ink" :class="item.todo ? ['[overflow-wrap:anywhere]', { 'line-through text-muted': item.checked }] : 'truncate'">
											{{ item.title }}
										</span>

										<el-tooltip
											v-if="item.sourceRecipeId"
											placement="top"
											:content="sourceRecipeTooltip(item)"
										>
											<el-icon
												:size="14"
												class="shrink-0 text-primary"
											>
												<InfoFilled />
											</el-icon>
										</el-tooltip>
									</div>

									<TodoMeta v-if="item.todo" :todo="item.todo" />
                                    <span v-else-if="itemMeta(item)"
										class="mt-0.5 block text-xs text-muted sm:hidden"
									>
										{{ itemMeta(item) }}
									</span>
								</div>

								<div
									v-if="!item.todo" class="hidden max-w-[140px] truncate whitespace-nowrap text-right text-sm tabular-nums text-muted sm:block"
									:title="itemMeta(item) || undefined"
								>
									{{ itemMeta(item) }}
								</div>

								<el-dropdown
									v-if="can(PERM.LIST_EDIT)"
									trigger="click"
								>
									<button class="g-icon-btn" type="button" title="Optionen">
										<el-icon>
											<MoreFilled />
										</el-icon>
									</button>

									<template #dropdown>
										<el-dropdown-menu>
											<el-dropdown-item
												@click="openRenameItemModal(item)"
											>
												Bearbeiten
											</el-dropdown-item>
											<el-dropdown-item
												class="text-danger"
												@click="removeItem(item)"
											>
												Löschen
											</el-dropdown-item>
										</el-dropdown-menu>
									</template>
								</el-dropdown>
							</div>
                        </ListRows>
                        <el-button v-if="list?.todo && doneCount && groupFilter === '*' && selectedFilter !== 'open' && can(PERM.ITEM_DELETE)"
                            class="mt-4" text type="danger" @click="clearDone">
                            Erledigte löschen ({{ doneCount }})
                        </el-button>
                    </section>

                    <section v-if="!list?.todo && doneItems.length"  :class="{ 'mt-6': openItems.length }">
						<div
							class="mb-3 flex items-center justify-between gap-3"
						>
							<h2
								class="text-sm font-semibold uppercase tracking-wide text-muted"
							>
								Erledigt
							</h2>

							<div class="flex items-center gap-3">
								<button
									class="text-sm font-medium text-muted transition-colors hover:text-ink"
									type="button"
									@click="showDone = !showDone"
								>
									{{ showDone ? "Verbergen" : "Anzeigen" }}
									({{ doneItems.length }})
								</button>

								<el-button
									v-if="doneCount > 0 && groupFilter === '*'"
									circle
									size="default"
									plain
									title="Erledigte löschen"
									class="!ml-0"
									@click="clearDone"
								>
									<el-icon :size="14" class="text-danger">
										<Delete />
									</el-icon>
								</el-button>
							</div>
						</div>

						<ul
							v-if="showDone"
							class="divide-y divide-border opacity-80"
						>
							<li
								v-for="item in doneItems"
								:key="item.id"
								class="group grid grid-cols-[auto_minmax(0,1fr)_auto] items-center gap-3 py-2.5" :class="{ 'sm:grid-cols-[auto_minmax(0,1fr)_90px_auto]': !item.todo }"
							>
								<input
									type="checkbox"
                                        :aria-label="item.title"
                                        :class="item.todo ? 'h-6 w-6' : 'h-4 w-4'"
                                        class="cursor-pointer accent-primary disabled:opacity-50"
									v-model="item.checked"
									:disabled="togglingIds.has(item.id)"
									@change="toggle(item)"
								/>

								<div class="min-w-0">
									<div class="flex min-w-0 items-center gap-1.5">
										<span
											class="truncate text-muted line-through"
										>
											{{ item.title }}
										</span>

										<el-tooltip
											v-if="item.sourceRecipeId"
											placement="top"
											:content="sourceRecipeTooltip(item)"
										>
											<el-icon
												:size="14"
												class="shrink-0 text-primary"
											>
												<InfoFilled />
											</el-icon>
										</el-tooltip>
									</div>

									<TodoMeta v-if="item.todo" :todo="item.todo" />
                                    <span v-else-if="itemMeta(item)"
										class="mt-0.5 block text-xs text-muted line-through sm:hidden"
									>
										{{ itemMeta(item) }}
									</span>
								</div>

								<div
									v-if="!item.todo" class="hidden max-w-[140px] truncate whitespace-nowrap text-right text-sm tabular-nums text-muted line-through sm:block"
									:title="itemMeta(item) || undefined"
								>
									{{ itemMeta(item) }}
								</div>

								<el-dropdown
									v-if="can(PERM.LIST_EDIT)"
									trigger="click"
								>
									<button class="g-icon-btn" type="button" title="Optionen">
										<el-icon>
											<MoreFilled />
										</el-icon>
									</button>

									<template #dropdown>
										<el-dropdown-menu>
											<el-dropdown-item
												@click="openRenameItemModal(item)"
											>
												Bearbeiten
											</el-dropdown-item>
											<el-dropdown-item
												class="text-danger"
												@click="removeItem(item)"
											>
												Löschen
											</el-dropdown-item>
										</el-dropdown-menu>
									</template>
								</el-dropdown>
							</li>
						</ul>
					</section>
				</div>

				</div>

                <el-dialog
					v-model="openRenameList"
					title="Liste umbenennen"
					width="92%"
					class="max-w-[420px]"
					align-center
				>
					<el-form label-position="top">
						<el-form-item label="Neuer Name">
							<el-input
								v-model="renameListTitle"
								placeholder="z. B. Wocheneinkauf"
								@keyup.enter="saveRenameList"
							/>
						</el-form-item>
					</el-form>

					<template #footer>
						<el-button @click="openRenameList = false">
							Abbrechen
						</el-button>
						<el-button
							type="primary"
							:loading="renameLoading"
							:disabled="!renameListTitle"
							@click="saveRenameList"
						>
							Speichern
						</el-button>
					</template>
				</el-dialog>

				<el-dialog
					v-model="openRenameItem"
					:title="list?.todo ? 'Aufgabe bearbeiten' : 'Item bearbeiten'"
					width="92%"
					class="max-w-[420px]"
					align-center
				>
					<CreatedAt :value="item?.createdAt" detailed class="mb-2 block" />
					<el-form label-position="top">
						<el-form-item label="Bezeichnung">
							<el-input
								v-model="renameItemTitle"
								size="large"
								@keyup.enter="saveRenameItem"
							/>
						</el-form-item>

						<TodoFields v-if="list?.todo" v-model="editTodo" :groups="groups" />
                        <div v-else class="grid grid-cols-2 gap-2">
							<el-form-item label="Menge">
								<el-input
									v-model="renameItemQuantity"
									type="number"
									placeholder="Menge"
									clearable
									size="large"
									class="w-full"
								/>
							</el-form-item>

							<el-form-item label="Einheit">
								<el-autocomplete
									v-model="renameItemUnitText"
									:fetch-suggestions="queryUnits"
									placeholder="Einheit"
									clearable
									size="large"
									class="w-full"
								/>
							</el-form-item>
						</div>

						<el-form-item v-if="!list?.todo" label="Marke / Hersteller">
							<el-input
								v-model="renameItemBrand"
								placeholder="optional"
								clearable
								size="large"
							/>
						</el-form-item>
					</el-form>

					<template #footer>
						<el-button @click="openRenameItem = false">
							Abbrechen
						</el-button>
						<el-button
							type="primary"
							:loading="renameLoading"
							:disabled="
								!renameItemTitle ||
								hasQuantityUnitMismatch(
									renameItemQuantity,
									renameItemUnitText
								)
							"
							@click="saveRenameItem"
						>
							Speichern
						</el-button>
					</template>
				</el-dialog>
			</div>
		</div>
	</div>

</template>

<style scoped>
.list-page {
    --g-primary: var(--shopping-accent);
    --g-primary-hover: color-mix(in srgb, var(--g-primary) 88%, black);
    --g-primary-deep: color-mix(in srgb, var(--g-primary) 75%, black);
    --g-primary-soft: color-mix(in srgb, var(--g-primary) 9%, white);
    --el-color-primary: var(--g-primary);
    --el-color-primary-light-3: color-mix(in srgb, var(--g-primary) 85%, white);
    --el-color-primary-light-5: color-mix(in srgb, var(--g-primary) 46%, white);
    --el-color-primary-dark-2: color-mix(in srgb, var(--g-primary) 85%, black);
}
.list-page.is-todo { --g-primary: var(--todo-accent); }
.list-page :deep(input[type="checkbox"]) { accent-color: var(--g-primary); }
.list-page .text-primary { color: var(--g-primary); }
.open-stat { background: var(--g-primary-soft); }
.list-page, .list-panels { height: 100%; min-height: 0; }
.list-panels, .list-body { display: flex; flex-direction: column; }
.list-panels { gap: var(--panel-gap); }
.list-body, .list-scroll { min-height: 0; flex: 1 1 0; }
.list-entry { max-height: 48%; overflow-y: auto; flex: none; }

.list-scroll {
    overflow-y: auto;
    overscroll-behavior: contain;
    overflow-anchor: none;
    padding-inline: 4px;
    margin-inline: -4px;
}
.list-summary { margin-top: 16px; }
.is-compact header { padding-block: 6px; }
.is-compact .list-summary { margin-top: 4px; }
.is-compact .list-summary > :first-child,
.is-compact .list-stats, .is-compact .g-page-sub { display: none; }
.is-compact .list-progress { height: 4px; }
@media (prefers-reduced-motion: no-preference) {
    .list-panels header { transition: padding 160ms ease; }
    .list-summary { transition: margin-top 160ms ease; }
    .list-stats { max-height: 100px; overflow: hidden; transition: max-height 160ms ease, margin 160ms ease; }
    .is-compact .list-stats { display: grid; max-height: 0; margin-top: 0; }
}
@media (max-width: 640px), (max-height: 760px) {
    .list-panels .g-panel { padding: 10px 12px; }
    .list-summary, .list-stats { margin-top: 8px; }
    .list-stats > div { padding-block: 5px; }
    .list-body > .mb-4 { margin-bottom: 8px; }
}
@media (max-height: 560px) {
    .list-page header { padding-block: 2px; }
    .summary-toggle, .list-summary > :first-child, .list-stats, .is-compact .list-stats, .g-page-sub { display: none; }
    .list-summary { margin-top: 0; }
    .list-body { display: grid; grid-template-rows: auto minmax(0, 1fr); grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 4px; }
    .list-toolbar { grid-column: 2; }
    .list-entry { max-height: 22dvh; min-width: 0; }
    .list-scroll { grid-row: 2; grid-column: 1 / -1; }
    .filter-chip { padding-inline: 5px; }
}
.list-progress {
	background-color: var(--g-primary-soft);
}

.list-progress-fill {
	background-color: var(--g-primary);
}

.details-enter-active,
.details-leave-active {
	transition: all 0.2s ease;
}

.details-enter-from,
.details-leave-to {
	opacity: 0;
	transform: translateY(-4px);
}

.filter-chip {
	padding: 6px 12px;
	border-radius: 9999px;
	border: 1px solid rgba(38, 33, 42, 0.08);
	background: #faf7f8;
	font-size: 0.8rem;
	font-weight: 600;
	color: #675e69;
	cursor: pointer;
	transition:
		background 0.15s ease,
		color 0.15s ease,
		border-color 0.15s ease;
}

.filter-chip:hover {
	border-color: #dac8d3;
	color: #583149;
}

.filter-chip--active {
	background: var(--g-primary-soft);
    border-color: color-mix(in srgb, var(--g-primary) 30%, white);
    color: var(--g-primary);
}
</style>

<script setup>
import TodoMeta from "@/components/TodoMeta.vue";
import { compactHeader } from "@/composables/listFocus";
import FocusToggle from "@/components/FocusToggle.vue";
import SortMenu from "@/components/SortMenu.vue";
import CreatedAt from "@/components/CreatedAt.vue";
import ListRows from "@/components/ListRows.vue";
import TodoFields from "@/components/TodoFields.vue";
import { ref, computed, onMounted, onBeforeUnmount, watch } from "vue";
import { useRoute } from "vue-router";
import { listService, listWriteState } from "@/services/listService";
import { subscribeToList } from "@/services/listLive";
import ListPresence from "@/components/ListPresence.vue";
import ListSwitcher from "@/components/ListSwitcher.vue";
import MagicDust from "@/components/MagicDust.vue";
import { useUserStore } from "@/stores/userStore";
import { useActivityStore } from "@/stores/activityStore";
import { ElMessage, ElMessageBox } from "element-plus";
import { PERM } from "@/auth/perms";
import { usePermissions } from "@/composables/permissionComp";

const { can } = usePermissions();
const route = useRoute();

const heldRows = ref(new Map());

function releaseCheckedRow(itemId) {
	window.clearTimeout(heldRows.value.get(itemId)?.timeout);
	heldRows.value.delete(itemId);
}

function clearHeldRows() {
	for (const itemId of heldRows.value.keys()) releaseCheckedRow(itemId);
}

const pageLoading = ref(false);
const presentUsers = ref([]);
const userStore = useUserStore();
watch(() => userStore.magicModeEnabled, (enabled) => {
	if (enabled) return;
	for (const [itemId, row] of heldRows.value) {
		if (row.flight || row.dust) releaseCheckedRow(itemId);
	}
});
const activityStore = useActivityStore();
const otherPresentUsers = computed(() => {
    const currentUserId = userStore.me?.id;
    return currentUserId ? presentUsers.value.filter(user => user.id !== currentUserId) : [];
});
const liveConnected = ref(false);
let stopLive = () => {};
let refreshTimer;
let liveGeneration = 0;

function stopLiveUpdates() {
    liveGeneration++;
    stopLive();
    clearTimeout(refreshTimer);
    presentUsers.value = [];
    liveConnected.value = false;
}

function startLiveUpdates(id) {
    const generation = liveGeneration;
    let refreshing = false;
    let dirty = false;

    function scheduleRefresh() {
        dirty = true;
        clearTimeout(refreshTimer);
        refreshTimer = setTimeout(refresh, 100);
    }

    async function refresh() {
        if (generation !== liveGeneration || refreshing || !dirty) return;
        if (listWriteState.pending > 0 || heldRows.value.size > 0) {
            refreshTimer = setTimeout(refresh, 100);
            return;
        }
        refreshing = true;
        dirty = false;
        const revision = listWriteState.revision;
        const filter = selectedFilter.value;
        const sort = selectedSort.value;
        try {
            const [listResponse, itemsResponse] = await Promise.all([
                listService.getList(id), listService.getItems(id, list.value?.todo ? "all" : filter, sort)
            ]);
            if (generation !== liveGeneration) return;
            // A response started before a local edit must not overwrite that edit.
            if (revision !== listWriteState.revision || listWriteState.pending > 0 || heldRows.value.size > 0
                || filter !== selectedFilter.value || sort !== selectedSort.value) {
                dirty = true;
            } else {
                list.value = listResponse.data;
                items.value = itemsResponse.data;
            }
        } catch (error) {
            if (generation !== liveGeneration) return;
            if ([403, 404].includes(error.response?.status)) {
                stopLiveUpdates();
                list.value = null;
                items.value = [];
                ElMessage.warning("Diese Liste ist nicht mehr verfügbar.");
            } else {
                dirty = true;
            }
        } finally {
            refreshing = false;
            if (dirty && generation === liveGeneration) refreshTimer = setTimeout(refresh, 1500);
        }
    }

    stopLive = subscribeToList(id, (event, data) => {
        if (generation !== liveGeneration) return;
        if (event === "connected") {
            liveConnected.value = true;
            void activityStore.refreshUnread();
            // Reload on every connection to recover changes missed while offline.
            scheduleRefresh();
        } else if (event === "presence") {
            presentUsers.value = data;
        } else if (event === "list-changed") {
            scheduleRefresh();
            void activityStore.refreshUnread();
        }
    }, () => {
        if (generation !== liveGeneration) return;
        liveConnected.value = false;
        presentUsers.value = [];
    });
}

function restoreLiveUpdates(event) {
    if (event.persisted) void getList();
}

window.addEventListener("pagehide", stopLiveUpdates);
window.addEventListener("pageshow", restoreLiveUpdates);
onBeforeUnmount(() => {
    clearHeldRows();
    stopLiveUpdates();
    window.removeEventListener("pagehide", stopLiveUpdates);
    window.removeEventListener("pageshow", restoreLiveUpdates);
});
const togglingIds = ref(new Set());

const list = ref(null);
const item = ref(null);
const items = ref([]);
const newItem = ref("");
const adding = ref(false);
const showDone = ref(false);

const openRenameList = ref(false);
const openRenameItem = ref(false);

const renameListTitle = ref("");
const renameItemTitle = ref("");
const renameLoading = ref(false);

const groupToolbar = ref(null);
const groupFilter = ref("*");
const groups = computed(() => [...new Set([
    ...Object.keys(list.value?.groupNotes ?? {}),
    ...items.value.map(i => i.todo?.groupName).filter(Boolean)
])]
    .sort((a, b) => a.localeCompare(b, "de")));
function emptyTodo() {
    return { priority: "NORMAL", dueAt: null, groupName: groupFilter.value.startsWith("g:") ? groupFilter.value.slice(2) : null };
}
const newTodo = ref(emptyTodo());
const editTodo = ref(emptyTodo());
watch(groupFilter, () => { newTodo.value.groupName = emptyTodo().groupName; });
watch(groups, names => {
    if (groupFilter.value.startsWith("g:") && !names.includes(groupFilter.value.slice(2))) groupFilter.value = "*";
});
const visibleItems = computed(() => {
    if (!list.value?.todo) return items.value;
    return items.value.filter(i => {
        const group = i.todo?.groupName;
        return (groupFilter.value === "*" || groupFilter.value === (group ? "g:" + group : "-"))
            && (selectedFilter.value === "all" || (selectedFilter.value === "checked") === i.checked || heldRows.value.has(i.id));
    });
});

const doneItems = computed(() =>
	visibleItems.value.filter((i) => i && i.checked === true && !heldRows.value.has(i.id))
);

const openItems = computed(() =>
	visibleItems.value.filter((i) => i && (i.checked !== true || heldRows.value.has(i.id)))
);

const displayedRows = computed(() => list.value?.todo
    ? [...openItems.value, ...doneItems.value] : openItems.value);

function applyGroupChange(change, notes) {
    list.value.groupNotes = notes;
    for (const item of items.value) {
        if (change.remove ? item.todo.groupName === change.name : change.itemIds?.includes(item.id)) {
            item.todo.groupName = change.remove ? null : change.name || null;
        }
    }
    if (groupFilter.value !== "*") {
        groupFilter.value = change.remove ? "*" : change.name ? "g:" + change.name : "-";
    }
}

const openCount = computed(() => items.value.filter((i) => i && i.checked !== true).length);
const doneCount = computed(() => items.value.filter((i) => i?.checked === true).length);

const progressPercent = computed(() => {
	const total = list.value?.stats?.total ?? items.value.length;
	const checked = list.value?.stats?.checked ?? doneCount.value;
	if (!total) return 0;
	return Math.round((checked / total) * 100);
});

const selectedFilter = ref("all");
const rowScroller = ref(null);

watch([groupFilter, selectedFilter], () => {
    if (rowScroller.value) rowScroller.value.scrollTop = 0;
});
const selectedSort = ref("created_desc");

const filterOptions = [
	{ label: "Alle", value: "all" },
	{ label: "Offen", value: "open" },
	{ label: "Erledigt", value: "checked" }
];

const filterOpen = ref(false);
const groupQuery = ref("");
const hasFilters = computed(() => selectedFilter.value !== "all" || groupFilter.value !== "*");
const groupOptions = computed(() => {
	const query = groupQuery.value.trim().toLowerCase();
	return [
		{ label: "Alle Gruppen", value: "*" },
		{ label: "Ohne Gruppe", value: "-" },
		...groups.value.map(label => ({ label, value: "g:" + label }))
	].filter(option => option.label.toLowerCase().includes(query));
});
const filterSummary = computed(() => {
	const status = selectedFilter.value === "all" ? "" : filterOptions.find(o => o.value === selectedFilter.value)?.label;
	const group = groupFilter.value === "-" ? "Ohne Gruppe" : groupFilter.value.slice(2);
	return [status, group].filter(Boolean).join(" · ") || (list.value?.todo ? "Aufgaben" : "Einträge");
});

function selectStatus(value) {
	selectedFilter.value = value;
	if (value === "checked") showDone.value = true;
	if (!list.value?.todo) filterOpen.value = false;
}

function resetFilters() {
	selectedFilter.value = "all";
	groupFilter.value = "*";
	groupQuery.value = "";
}

const showAddDetails = ref(false);

const newQuantity = ref(null);
const newUnitText = ref("");
const newBrand = ref("");

const renameItemQuantity = ref(null);
const renameItemUnitText = ref("");
const renameItemBrand = ref("");

const unitOptions = [
	"g",
	"kg",
	"ml",
	"l",
	"Stück",
	"Packung",
	"Dose",
	"Glas",
	"Flasche",
	"Bund",
	"EL",
	"TL",
	"Prise"
];

onMounted(async () => {
	await getList();
});

watch([selectedFilter, selectedSort], async ([, sort], [, previousSort]) => {
    if (list.value?.todo && sort === previousSort) return;
	if (!list.value?.id) return;
	clearHeldRows();
	pageLoading.value = true;
	try {
		await loadItems();
	} catch (e) {
		console.error(e);
		ElMessage.error(
			"Einträge konnten nicht geladen werden. Bitte erneut versuchen."
		);
	} finally {
		pageLoading.value = false;
	}
});

async function getList() {
    groupFilter.value = "*";
    newTodo.value = emptyTodo();
    showAddDetails.value = false;
    openRenameItem.value = false;
    newQuantity.value = null;
    newUnitText.value = newBrand.value = newItem.value = "";
    clearHeldRows();
    stopLiveUpdates();
    const generation = liveGeneration;
	const raw = route.params.id;
	const id = raw ? raw : "default";
	pageLoading.value = true;
	try {
		const res = await listService.getList(id);
		if (generation !== liveGeneration) return;
        list.value = res.data;
		await loadItems();
        if (generation === liveGeneration) startLiveUpdates(list.value.id);
	} catch (e) {
        if (generation !== liveGeneration) return;
		console.error(e);
		list.value = null;
		items.value = [];
		ElMessage.error(
			"Liste konnte nicht geladen werden. Prüfe den Link oder wähle eine Liste unter Haushalte."
		);
	} finally {
		pageLoading.value = false;
	}
}

async function loadItems() {
	const listId = list.value?.id;
	if (!listId) return;
	const filter = selectedFilter.value;
	const sort = selectedSort.value;
	const res = await listService.getItems(listId, list.value?.todo ? "all" : filter, sort);
	if (list.value?.id === listId && filter === selectedFilter.value && sort === selectedSort.value) items.value = res.data;
}

async function addItem() {
	if (!list.value?.id || adding.value) return;

	const title = newItem.value.trim();
	if (!title) return;

	if (hasQuantityUnitMismatch(newQuantity.value, newUnitText.value)) {
		ElMessage.warning("Bitte Menge und Einheit gemeinsam angeben.");
		return;
	}

	const quantity = normalizeQuantity(newQuantity.value);
	const unitText = normalizeUnitText(newUnitText.value);
	const brand = normalizeUnitText(newBrand.value);

	adding.value = true;

	try {
		const response = await listService.addItem(list.value.id, {
			title,
            todo: list.value.todo ? newTodo.value : undefined,
			quantity,
			unitText,
			brand
		});

		items.value.unshift(response.data);
		recomputeStatsFromItems();

		newItem.value = "";
        if (list.value.todo) {
            if (groupFilter.value !== "*") groupFilter.value = response.data.todo.groupName ? "g:" + response.data.todo.groupName : "-";
            newTodo.value = emptyTodo();
            if (selectedFilter.value === "checked") selectedFilter.value = "open";
        }
        newQuantity.value = null;
		newUnitText.value = "";
		newBrand.value = "";

		ElMessage.success(`${title} hinzugefügt`);
	} catch (e) {
		console.error(e);
		ElMessage.error(
			"Item konnte nicht hinzugefügt werden. Bitte Verbindung prüfen und erneut versuchen."
		);
	} finally {
		adding.value = false;
	}
}

async function removeItem(itemToRemove) {
	if (!list.value?.id) return;

	try {
		await ElMessageBox.confirm(
			`"${itemToRemove.title}" wirklich löschen?`,
			"Item löschen",
			{
				confirmButtonText: "Löschen",
				cancelButtonText: "Abbrechen",
				type: "warning"
			}
		);
	} catch {
		return;
	}

	const idx = items.value.findIndex((i) => i?.id === itemToRemove.id);
	if (idx === -1) return;
	const removed = items.value[idx];
	items.value.splice(idx, 1);
	recomputeStatsFromItems();

	try {
		await listService.deleteItem(list.value.id, itemToRemove.id);
		showUndoToast(removed);
	} catch (e) {
		console.error(e);
		items.value.splice(idx, 0, removed);
		recomputeStatsFromItems();
		ElMessage.error(
			"Item konnte nicht gelöscht werden. Bitte erneut versuchen."
		);
	}
}

function showUndoToast(removed) {
	const msg = ElMessage({
		dangerouslyUseHTMLString: true,
		type: "success",
		duration: 6000,
		showClose: true,
		message: `<span>"${escapeHtml(removed.title)}" gelöscht — <button type="button" class="undo-link" style="all:unset;cursor:pointer;font-weight:700;text-decoration:underline;color:inherit">Rückgängig</button></span>`
	});

	queueMicrotask(() => {
		const root = document.querySelector(
			".el-message:last-of-type .undo-link"
		);
		if (!root) return;
		const handler = async () => {
			msg.close();
			await restoreItem(removed);
			root.removeEventListener("click", handler);
		};
		root.addEventListener("click", handler);
	});
}

function escapeHtml(value) {
	return String(value)
		.replaceAll("&", "&amp;")
		.replaceAll("<", "&lt;")
		.replaceAll(">", "&gt;")
		.replaceAll('"', "&quot;");
}

async function restoreItem(removed) {
	if (!list.value?.id) return;

	try {
		const response = await listService.addItem(list.value.id, {
			title: removed.title,
            todo: removed.todo,
			quantity: removed.quantity ?? null,
			unitText: removed.unitText ?? null,
			brand: removed.brand ?? null,
			checked: removed.checked ?? false
		});
		items.value.unshift(response.data);
		recomputeStatsFromItems();
		ElMessage.success(`"${removed.title}" wiederhergestellt`);
	} catch (e) {
		console.error(e);
		ElMessage.error(
			"Wiederherstellen fehlgeschlagen. Bitte das Item erneut hinzufügen."
		);
	}
}

async function clearDone() {
	if (!list.value?.id) return;

	try {
		await ElMessageBox.confirm(
			`${doneCount.value} erledigte Items wirklich löschen?`,
			"Erledigte löschen",
			{
				confirmButtonText: "Löschen",
				cancelButtonText: "Abbrechen",
				type: "warning"
			}
		);
	} catch {
		return;
	}

	const before = items.value;
	items.value = (items.value ?? []).filter((i) => i && !i.checked);
	recomputeStatsFromItems();

	try {
		const response = await listService.clearChecked(list.value.id);
		ElMessage.success(
			`${response.data.deleted ?? doneCount.value} erledigte Einträge gelöscht`
		);
		await loadItems();
	} catch (e) {
		console.error(e);
		items.value = before;
		recomputeStatsFromItems();
		ElMessage.error(
			"Erledigte Einträge konnten nicht gelöscht werden. Bitte erneut versuchen."
		);
	}
}

async function toggle(itemToToggle, event) {
	const listId = list.value?.id;
	if (!listId) return;
	const checked = event?.currentTarget?.checked ?? itemToToggle.checked;
	if (checked) {
		const preferences = userStore.me;
		const flight = userStore.magicModeEnabled && preferences?.magicCheckFairy !== false
			&& !window.matchMedia("(prefers-reduced-motion: reduce)").matches;
		const dust = userStore.magicModeEnabled && preferences?.magicCheckDust !== false;
		heldRows.value.set(itemToToggle.id, {
			flight,
			dust,
			timeout: window.setTimeout(() => releaseCheckedRow(itemToToggle.id), flight || dust ? 1050 : 350)
		});
	}
	itemToToggle.checked = checked;

	const next = new Set(togglingIds.value);
	next.add(itemToToggle.id);
	togglingIds.value = next;
	recomputeStatsFromItems();

	try {
		await listService.patchItem(listId, itemToToggle.id, { checked });
	} catch (e) {
		console.error(e);
		releaseCheckedRow(itemToToggle.id);
		itemToToggle.checked = !checked;
		recomputeStatsFromItems();
		ElMessage.error(
			"Status konnte nicht gespeichert werden. Bitte erneut antippen."
		);
	} finally {
		const cleaned = new Set(togglingIds.value);
		cleaned.delete(itemToToggle.id);
		togglingIds.value = cleaned;
	}
}

async function toggleDefault(listObject) {
	if (!listObject.id) return;
	renameLoading.value = true;

	try {
		const response = await listService.patchList(listObject.id, {
			isDefault: true
		});
		list.value = response.data;
		ElMessage.success(`${listObject.title} ist deine neue Standardliste`);
	} catch (e) {
		console.error(e);
		ElMessage.error(
			"Standardliste konnte nicht geändert werden. Bitte erneut versuchen."
		);
	} finally {
		renameLoading.value = false;
	}
}

async function saveRenameList() {
	if (!list.value?.id) return;

	const title = renameListTitle.value.trim();
	if (!title) return;
	renameLoading.value = true;
	try {
		const response = await listService.patchList(list.value.id, { title });

		list.value = response.data;

		openRenameList.value = false;
		ElMessage.success("Liste umbenannt");
	} catch (e) {
		console.error(e);
		ElMessage.error(
			"Umbenennen fehlgeschlagen. Bitte Namen prüfen und erneut speichern."
		);
	} finally {
		renameLoading.value = false;
	}
}

async function saveRenameItem() {
	if (!list.value?.id || !item.value?.id) return;

	const title = renameItemTitle.value.trim();
	if (!title) return;

	if (
		hasQuantityUnitMismatch(
			renameItemQuantity.value,
			renameItemUnitText.value
		)
	) {
		ElMessage.warning("Bitte Menge und Einheit gemeinsam angeben.");
		return;
	}

	renameLoading.value = true;
	try {
		const response = await listService.patchItem(
			list.value.id,
			item.value.id,
			{
				title,
				todo: list.value.todo ? editTodo.value : undefined,
                quantity: normalizeQuantity(renameItemQuantity.value),
				unitText: normalizeUnitText(renameItemUnitText.value),
				brand: normalizeUnitText(renameItemBrand.value)
			}
		);

		const updated = response.data;
		const idx = items.value.findIndex((i) => i?.id === item.value.id);
		if (idx !== -1) {
			items.value[idx] = { ...items.value[idx], ...updated };
		} else {
			await loadItems();
		}

		recomputeStatsFromItems();

		openRenameItem.value = false;
		item.value = null;

		ElMessage.success("Item gespeichert");
	} catch (e) {
		console.error(e);
		ElMessage.error(
			"Speichern fehlgeschlagen. Bitte Eingaben prüfen und erneut versuchen."
		);
	} finally {
		renameLoading.value = false;
	}
}

function openRenameListModal() {
	if (!list.value) return;
	renameListTitle.value = (list.value.title ?? "").toString();
	openRenameList.value = true;
}

function openRenameItemModal(itemClicked) {
	if (!itemClicked) return;

	item.value = itemClicked;
    editTodo.value = { ...itemClicked.todo };
	renameItemTitle.value = (itemClicked.title ?? "").toString();
	renameItemQuantity.value = itemClicked.quantity ?? null;
	renameItemUnitText.value = itemClicked.unitText ?? "";
	renameItemBrand.value = itemClicked.brand ?? "";

	openRenameItem.value = true;
}

function normalizeQuantity(value) {
	if (value === null || value === undefined || value === "") return null;

	const numberValue = Number(value);
	if (Number.isNaN(numberValue)) return null;

	return numberValue;
}

function normalizeUnitText(value) {
	const normalized = (value ?? "").toString().trim();
	return normalized.length > 0 ? normalized : null;
}

function formatQuantity(value) {
	if (value === null || value === undefined) return "";

	const numberValue = Number(value);

	if (Number.isInteger(numberValue)) {
		return numberValue.toString();
	}

	return numberValue.toFixed(2).replace(/\.?0+$/, "");
}

function itemMeta(item) {
	const quantityPart = [formatQuantity(item?.quantity), item?.unitText]
		.filter(Boolean)
		.join(" ")
		.trim();
	const brand = (item?.brand ?? "").toString().trim();

	if (quantityPart && brand) return `${quantityPart} · ${brand}`;
	return quantityPart || brand || "";
}

function sourceRecipeTooltip(item) {
	return item.sourceRecipeTitle
		? `Aus Rezept: ${item.sourceRecipeTitle}`
		: "Aus einem Rezept hinzugefügt";
}

function queryUnits(queryString, callback) {
	const results = unitOptions
		.filter((u) => u.toLowerCase().includes(queryString.toLowerCase()))
		.map((u) => ({ value: u }));

	callback(results);
}

function hasQuantityUnitMismatch(quantity, unitText) {
	const hasQuantity =
		quantity !== null && quantity !== undefined && quantity !== "";
	const hasUnitText = !!(unitText ?? "").toString().trim();

	return hasQuantity !== hasUnitText;
}

function recomputeStatsFromItems() {
	if (!list.value?.stats) return;
	list.value.stats.total = items.value.length;
	list.value.stats.checked = items.value.filter((i) => i.checked).length;
}
</script>
