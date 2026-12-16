<template>
    <div class="g-page workspace-page households-page">
        <div class="g-page-inner household-layout">
            <div class="household-panels grid grid-cols-1 md:grid-cols-3 gap-[var(--panel-gap)]">
                <section v-show="!showingHousehold" ref="overview" class="g-panel md:col-span-1">
                    <div class="household-heading panel-heading flex items-center gap-1">
                        <h1 class="mr-auto">Haushalte</h1>
                        <span class="g-chip g-chip-success">{{ visibleHouseholds.length }}</span>
                        <SortMenu v-model="order" />
                        <el-button type="primary" circle class="panel-add plus-button" title="Neuer Haushalt"
                            aria-label="Neuer Haushalt" @click="openCreate = true">
                            <el-icon><Plus /></el-icon>
                        </el-button>
                    </div>

                    <el-alert v-if="error && !activeHouseholds.length" type="error" :title="error" :closable="false" />
                    <div v-else-if="activeHouseholds.length === 0" class="g-empty">
                        <div class="g-empty-title">
                            Keine Haushalte
                        </div>

                        <div class="g-empty-text">
                            Erstelle oben rechts deinen ersten Haushalt.
                        </div>
                    </div>

                    <template v-else>
                        <el-input v-if="isMobile" v-model="search" class="mb-2 shrink-0" size="large"
                            clearable placeholder="Haushalte suchen…" aria-label="Haushalte suchen" />
                        <div v-if="!visibleHouseholds.length" class="g-empty">Keine passenden Haushalte</div>
                        <ul v-else class="household-list">
                            <li v-for="h in visibleHouseholds" :key="h.id">
                                <button
                                    type="button"
                                    class="household-item"
                                    :data-last-household="selected?.id === h.id ? '' : undefined"
                                    :class="{
                                        'household-item--active': !isMobile && selected?.id === h.id
                                    }"
                                    @click="selectHouseholdById(h.id)"
                                >
                                    <span class="overview-icon" aria-hidden="true">
                                        <el-icon :size="18"><House /></el-icon>
                                    </span>

                                    <span class="household-copy">
                                        <span class="household-item-title">
                                            {{ householdName(h) }}
                                        </span>
                                        <span class="household-item-meta flex flex-wrap items-baseline justify-between gap-x-2">
                                            <span>{{ householdMeta(h) }}</span>
                                            <CreatedAt :value="h.createdAt" />
                                        </span>
                                    </span>

                                    <span
                                        v-if="!isMobile && selected?.id === h.id"
                                        class="household-check"
                                        aria-hidden="true"
                                    >
                                        <el-icon :size="16"><Check /></el-icon>
                                    </span>
                                </button>
                            </li>
                        </ul>
                    </template>
                </section>

                <section v-show="!isMobile || showingHousehold" class="g-panel md:col-span-2">
                    <div class="panel-heading grid grid-cols-[minmax(0,1fr)_auto] items-start gap-2">
                        <div class="flex min-w-0 items-center gap-2">
                            <el-button v-if="showingHousehold" circle plain class="shrink-0" title="Zur Haushaltsauswahl"
                                aria-label="Zur Haushaltsauswahl" @click="showOverview">
                                <el-icon><ArrowLeft /></el-icon>
                            </el-button>
                            <div class="min-w-0">
                                <h2 ref="householdHeading" tabindex="-1" :title="selectedName" class="line-clamp-2 break-words">
                                    {{ selectedName }}
                                </h2>
                                <p v-if="selected && !isMobile" class="g-page-sub">Haushalt verwalten</p>
                            </div>
                        </div>

                        <div class="flex items-center justify-end">
                            <el-button v-if="can(PERM.HOUSEHOLD_RENAME)" circle plain :disabled="!selected"
                                title="Haushalt umbenennen" @click="openRenameDialog">
                                <el-icon>
                                    <Edit />
                                </el-icon>
                            </el-button>

                            <el-button v-if="can(PERM.HOUSEHOLD_DELETE)" circle size="default" plain
                                title="Haushalt löschen" class="!ml-1" @click="deleteHousehold"
                                :disabled="!selected || activeHouseholds.length === 1">
                                <el-icon class="text-danger">
                                    <Delete />
                                </el-icon>
                            </el-button>
                        </div>
                    </div>

                    <div v-if="!selected" class="g-empty">
                        <div class="g-empty-title">
                            Wähle einen Haushalt
                        </div>
                    </div>

                    <div v-else class="household-management">
                        <el-tabs :class="{ 'has-action': actionLabel }" v-model="activeTab" stretch type="border-card" class="household-tabs">
                            <!-- Lists -->
                            <el-tab-pane v-for="tab in listTabs" :key="tab.name" :name="tab.name">
                                <template #label>
                                    <span class="custom-tabs-label">
                                        <el-icon>
                                            <component :is="tab.icon" />
                                        </el-icon>
                                        <span>{{ tab.label }}</span>
                                    </span>
                                </template>

                                <div v-if="tab.lists.length === 0" class="g-empty">
                                    <div class="g-empty-title">
                                        {{ tab.empty }}
                                    </div>

                                    <div class="g-empty-text">
                                        {{ tab.name === 'todos' ? 'Hier findest du die Aufgabenlisten deines Haushalts.' : 'Hier findest du die Einkaufslisten deines Haushalts.' }}
                                    </div>
                                </div>

                                <div v-else class="space-y-1.5 md:space-y-3">
                                    <el-card v-for="l in tab.lists" :key="l.id" shadow="never" class="list-card"
                                        @click="goToList(l.id)">
                                        <div class="grid grid-cols-[1fr_auto] items-center gap-3">
                                            <div class="min-w-0">
                                                <div class="flex items-center gap-2 min-w-0">
                                                    <span class="font-semibold truncate text-ink">
                                                        {{ l.title ?? 'Liste' }}
                                                    </span>

                                                    <el-icon v-if="l.isDefault" :size="18" class="text-amber-500"
                                                        title="Standardliste">
                                                        <StarFilled />
                                                    </el-icon>
                                                </div>

                                                <p v-if="l.stats" class="text-xs text-muted md:mt-1 md:text-sm">
                                                    {{ l.stats.checked }} / {{ l.stats.total }} erledigt
                                                </p>
                                            </div>

                                            <el-dropdown v-if="can(PERM.LIST_EDIT)" trigger="click" @click.stop>
                                                <el-button text title="Optionen" @click.stop>
                                                    <el-icon>
                                                        <MoreFilled />
                                                    </el-icon>
                                                </el-button>

                                                <template #dropdown>
                                                    <el-dropdown-menu>
                                                        <el-dropdown-item @click="openEditList(l)">
                                                            Bearbeiten
                                                        </el-dropdown-item>

                                                        <el-dropdown-item class="text-danger" :disabled="l.isDefault"
                                                            @click="confirmDeleteList(l)">
                                                            Löschen
                                                        </el-dropdown-item>
                                                    </el-dropdown-menu>
                                                </template>
                                            </el-dropdown>
                                        </div>
                                    </el-card>
                                </div>

                            </el-tab-pane>

                            <!-- Members -->
                            <el-tab-pane name="members">
                                <template #label>
                                    <span class="custom-tabs-label">
                                        <el-icon>
                                            <User />
                                        </el-icon>
                                        <span>Mitglieder</span>
                                    </span>
                                </template>

                                <div v-if="members.length === 0" class="g-empty">
                                    <div class="g-empty-title">
                                        Keine Mitglieder
                                    </div>

                                    <div class="g-empty-text">
                                        Noch keine Mitglieder gefunden.
                                    </div>
                                </div>

                                <ul v-else class="members divide-y divide-border">
                                    <li v-for="row in members" :key="row.id" class="member-row">
                                        <span class="member-name font-medium [overflow-wrap:anywhere]">
                                            {{ row.displayName ?? 'User' }}
                                        </span>
                                        <el-select v-model="row.role" :aria-label="'Rolle von ' + row.displayName"
                                            :disabled="!can(PERM.MEMBER_INVITE) || userIsOwner(row.role)"
                                            @change="(val) => updateRole(row, val)">
                                            <el-option v-if="row.role === 'OWNER'" label="Besitzer" value="OWNER" />

                                            <el-option v-for="r in selectableRoles" :key="r.value" :label="r.label"
                                                :value="r.value" />
                                        </el-select>
                                        <div class="flex justify-end gap-1">
                                            <el-button
                                                v-if="can(PERM.HOUSEHOLD_TRANSFER) && !userIsOwner(row.role)"
                                                circle
                                                plain
                                                class="!ml-0"
                                                title="Eigentum übertragen"
                                                @click="transferOwnership(row)"
                                            >
                                                <el-icon>
                                                    <StarFilled />
                                                </el-icon>
                                            </el-button>
                                            <el-button
                                                v-if="can(PERM.MEMBER_DELETE)"
                                                circle
                                                plain
                                                class="!ml-0"
                                                title="Mitglied entfernen"
                                                :disabled="userIsOwner(row.role)"
                                                @click="removeMember(row)"
                                            >
                                                <el-icon class="text-red-500">
                                                    <Delete />
                                                </el-icon>
                                            </el-button>
                                        </div>
                                    </li>
                                </ul>

                            </el-tab-pane>
                        </el-tabs>
                        <el-button v-if="actionLabel" type="primary" circle class="panel-add plus-button" :data-tab="activeTab"
                            :aria-label="actionLabel" :title="actionLabel" @click="openTabAction">
                            <el-icon><Plus /></el-icon>
                        </el-button>
                    </div>

                    <el-alert v-if="error" class="mt-4" type="error" :title="error" show-icon :closable="false" />
                </section>
            </div>

            <!-- Create household dialog -->
            <el-dialog v-model="openCreate" title="Neuer Haushalt" width="92%" class="max-w-[420px]" align-center>
                <el-form label-position="top">
                    <el-form-item label="Name">
                        <el-input v-model="createName" placeholder="z. B. Zuhause" size="large"
                            @keyup.enter="createHousehold" />
                    </el-form-item>
                </el-form>

                <template #footer>
                    <el-button @click="openCreate = false">
                        Abbrechen
                    </el-button>

                    <el-button type="primary" :loading="createLoading" :disabled="isBlank(createName)"
                        @click="createHousehold">
                        Erstellen
                    </el-button>
                </template>
            </el-dialog>

            <!-- Rename household dialog -->
            <el-dialog v-model="openRename" title="Haushalt umbenennen" width="92%" class="max-w-[420px]" align-center>
                <el-form label-position="top">
                    <el-form-item label="Neuer Name">
                        <el-input v-model="renameName" placeholder="Neuer Name" size="large"
                            @keyup.enter="renameHousehold" />
                    </el-form-item>
                </el-form>

                <template #footer>
                    <el-button @click="openRename = false">
                        Abbrechen
                    </el-button>

                    <el-button type="primary" :loading="renameLoading" :disabled="isBlank(renameName)"
                        @click="renameHousehold">
                        Speichern
                    </el-button>
                </template>
            </el-dialog>

            <!-- Invite dialog -->
            <el-dialog v-model="openInvite" title="Mitglied hinzufügen" width="92%" class="max-w-[480px]" align-center>
                <p class="text-sm text-muted mb-3">
                    Erstelle einen Einladungslink. Der Link ist einmalig nutzbar und 2 Stunden gültig.
                </p>

                <el-form label-position="top">
                    <el-form-item label="Rolle">
                        <el-select v-model="inviteRole" size="large" class="!w-full">
                            <el-option label="Kann bearbeiten (Editor)" value="EDITOR" />
                            <el-option label="Nur ansehen (Betrachter)" value="VIEWER" />
                        </el-select>
                    </el-form-item>

                    <el-form-item v-if="inviteUrl" label="Einladungslink">
                        <el-input v-model="inviteUrl" readonly size="large" />
                        <p class="text-xs text-muted mt-1">
                            Gültig bis: {{ inviteExpiresAt }}
                        </p>
                    </el-form-item>
                </el-form>

                <template #footer>
                    <el-button @click="closeInviteDialog">
                        Schließen
                    </el-button>

                    <el-button v-if="!inviteUrl" type="primary" :loading="inviteLoading" @click="createInviteLink">
                        Link erstellen
                    </el-button>

                    <el-button v-else type="primary" @click="copyInviteLink">
                        Link kopieren
                    </el-button>
                </template>
            </el-dialog>

            <!-- Create list dialog -->
            <el-dialog v-model="openCreateList" :title="createTodo ? 'Neue To-do-Liste' : 'Neue Einkaufsliste'" width="92%" class="max-w-[420px]" align-center>
                <el-form label-position="top">
                    <el-form-item label="Name der Liste">
                        <el-input v-model="createListName" :placeholder="createTodo ? 'z. B. Umzug' : 'z. B. Wocheneinkauf'" size="large"
                            @keyup.enter="createList" />
                    </el-form-item>
                </el-form>

                <template #footer>
                    <el-button @click="openCreateList = false">
                        Abbrechen
                    </el-button>

                    <el-button type="primary" :loading="createListLoading" :disabled="isBlank(createListName)"
                        @click="createList">
                        Erstellen
                    </el-button>
                </template>
            </el-dialog>

            <!-- Edit list dialog -->
            <el-dialog v-model="openEditListDialog" title="Liste bearbeiten" width="92%" class="max-w-[420px]"
                align-center>
                <el-form label-position="top">
                    <el-form-item label="Name">
                        <el-input v-model="editListTitle" size="large" @keyup.enter="saveListEdit" />
                    </el-form-item>
                </el-form>

                <template #footer>
                    <el-button @click="openEditListDialog = false">
                        Abbrechen
                    </el-button>

                    <el-button type="primary" :loading="editListLoading" :disabled="isBlank(editListTitle)"
                        @click="saveListEdit">
                        Speichern
                    </el-button>
                </template>
            </el-dialog>
        </div>
    </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, watch } from "vue";
import { useMobileLayout } from "@/composables/useMobileLayout";
import SortMenu from "@/components/SortMenu.vue";
import CreatedAt from "@/components/CreatedAt.vue";
import { useSortedOverview } from "@/composables/useSortedOverview";
import { ElLoading, ElMessage, ElMessageBox } from "element-plus";
import { useRoute, useRouter } from "vue-router";
import { useUserStore } from "@/stores/userStore";
import { useHouseholdStore } from "@/stores/householdStore";
import { usePermissions } from "@/composables/permissionComp";
import { PERM } from "@/auth/perms";
import { householdService } from "@/services/householdService";
import { householdMemberService } from "@/services/householdMemberService";
import { inviteService } from "@/services/inviteService";
import { listService } from "@/services/listService";

const { can, userIsOwner } = usePermissions();
const router = useRouter();
const householdStore = useHouseholdStore();
const userStore = useUserStore();

const loading = ref(false);
let loadingInstance = null;

const error = ref("");
const route = useRoute();
const activeTab = computed({
    get: () => ["todos", "members"].includes(route.query.tab) ? route.query.tab : "lists",
    set: tab => router.replace({ query: { ...route.query, tab: tab === "lists" ? undefined : tab } })
});

const households = ref([]);
const activeHouseholds = ref([]);
const selected = ref(null);
const isMobile = useMobileLayout();
const routeId = computed(() => route.params.id || "");
const showingHousehold = computed(() => isMobile.value && !!routeId.value);
const search = ref("");
const overview = ref(null);
const householdHeading = ref(null);
const { order, sorted } = useSortedOverview("listfairy.householdOrder", activeHouseholds, householdName);
const visibleHouseholds = computed(() => {
    const query = isMobile.value ? search.value.trim().toLowerCase() : "";
    return sorted.value.filter(h => householdName(h).toLowerCase().includes(query));
});

const members = ref([]);
const lists = ref([]);
const listTabs = computed(() => [
    {
        name: "lists", label: "Einkauf", icon: "ShoppingCart",
        empty: "Noch keine Einkaufslisten", createLabel: "Neue Einkaufsliste",
        lists: lists.value.filter(list => !list.todo)
    },
    {
        name: "todos", label: "To-dos", icon: "Checked",
        empty: "Noch keine To-do-Listen", createLabel: "Neue To-do-Liste",
        lists: lists.value.filter(list => list.todo)
    }
]);

const openCreate = ref(false);
const createName = ref("");
const createLoading = ref(false);

const openRename = ref(false);
const renameName = ref("");
const renameLoading = ref(false);

const openInvite = ref(false);
const inviteLoading = ref(false);
const inviteRole = ref("EDITOR");
const inviteUrl = ref("");
const inviteExpiresAt = ref("");

const openCreateList = ref(false);
const createTodo = computed(() => activeTab.value === "todos");
const createListName = ref("");
const actionLabel = computed(() => {
    if (activeTab.value === "members") return can(PERM.MEMBER_INVITE) ? "Mitglied einladen" : "";
    if (!can(PERM.LIST_CREATE)) return "";
    return listTabs.value.find(tab => tab.name === activeTab.value)?.createLabel;
});

function openTabAction() {
    if (activeTab.value === "members") {
        openInvite.value = true;
    } else {
        createListName.value = "";
        openCreateList.value = true;
    }
}

const createListLoading = ref(false);

const openEditListDialog = ref(false);
const editListLoading = ref(false);
const editListId = ref(null);
const editListTitle = ref("");

const selectableRoles = computed(() => [
    { label: "Bearbeiter", value: "EDITOR" },
    { label: "Betrachter", value: "VIEWER" }
]);

const selectedName = computed(() => {
    if (!selected.value) return "Kein Haushalt ausgewählt";
    return householdName(selected.value);
});

onMounted(async () => {
    await getHouseholds();
    await syncHousehold();
});

watch([routeId, isMobile], syncHousehold);

async function syncHousehold() {
    if (!activeHouseholds.value.length) {
        if (routeId.value && !loading.value) await router.replace("/households");
        return;
    }
    if (isMobile.value && !routeId.value) {
        await nextTick();
        overview.value?.querySelector("[data-last-household]")?.focus({ preventScroll: true });
        return;
    }
    const id = routeId.value || householdStore.activeHousehold?.id;
    const match = activeHouseholds.value.find(h => h.id === id);
    if (!match && routeId.value) {
        ElMessage.warning("Haushalt nicht gefunden.");
        await router.replace("/households");
        return;
    }
    const household = match ?? activeHouseholds.value[0];
    if (selected.value?.id !== household.id || householdStore.activeHousehold?.id !== household.id) {
        await selectHousehold(household);
    }
    if (showingHousehold.value) {
        await nextTick();
        householdHeading.value?.focus({ preventScroll: true });
    }
}

function showOverview() {
    if (window.history.state?.back === "/households") router.back();
    else router.replace("/households");
}

function goToList(id) {
    router.push(`/lists/${id}`);
}

function toggleLoading() {
    loading.value = !loading.value;

    if (loading.value) {
        loadingInstance = ElLoading.service({
            lock: true,
            text: "Lade Haushalte..."
        });
    } else {
        loadingInstance?.close();
        loadingInstance = null;
    }
}

function isBlank(value) {
    return !value || value.trim().length === 0;
}

function householdName(household) {
    return household?.name ?? household?.title ?? "Haushalt";
}

function householdMeta(household) {
    const listCount =
        household?.listCount ?? household?.lists?.length ?? 0;
    const recipeCount = household?.recipeCount ?? 0;
    const listsLabel = listCount === 1 ? "1 Liste" : `${listCount} Listen`;
    const recipesLabel =
        recipeCount === 1 ? "1 Rezept" : `${recipeCount} Rezepte`;

    return `${listsLabel} · ${recipesLabel}`;
}

function getActiveHouseholds(value) {
    return (value ?? []).filter((hh) => hh && !hh.archived);
}

function selectHouseholdById(id) {
    const household = activeHouseholds.value.find((h) => h.id === id);
    if (!household) return;
    if (isMobile.value) router.push({ name: "households", params: { id } });
    else if (routeId.value) router.replace({ name: "households", params: { id }, query: route.query });
    else selectHousehold(household);
}

async function selectHousehold(household) {
    if (!household?.id) return;

    toggleLoading();

    inviteUrl.value = "";
    inviteExpiresAt.value = "";
    selected.value = household;
    lists.value = [];
    members.value = [];

    try {
        await householdStore.selectHousehold(household.id);
        await userStore.loadMe();
        const active = householdStore.activeHousehold;
        if (active?.id === household.id) {
            lists.value = active.lists ?? [];
            members.value = active.members ?? [];
            error.value = "";
        }
    } catch (e) {
        console.error(e);
        ElMessage.error("Haushalt konnte nicht ausgewählt werden.");
        selected.value = null;
        if (routeId.value) await router.replace("/households");
    } finally {
        toggleLoading();
    }
}

async function getHouseholds() {
    toggleLoading();
    error.value = "";

    try {
        const response = await householdService.getAll();
        households.value = Array.isArray(response.data)
            ? response.data
            : (response.data ?? []);
        activeHouseholds.value = getActiveHouseholds(households.value);
    } catch (e) {
        console.error(e);
        error.value = "Haushalte konnten nicht geladen werden.";
    } finally {
        toggleLoading();
    }
}

async function getHousehold(household) {
    if (!household?.id) return;

    error.value = "";

    try {
        const response = await householdService.getById(household.id);
        members.value = Array.isArray(response.data?.members)
            ? response.data.members
            : [];
        lists.value = Array.isArray(response.data?.lists)
            ? response.data.lists
            : [];
    } catch (e) {
        console.error(e);
        error.value = "Haushalt konnte nicht geladen werden.";
    }
}

async function createHousehold() {
    const name = createName.value.trim();
    if (!name) return;

    toggleLoading();
    createLoading.value = true;

    try {
        const response = await householdService.create({ name });
        const created = response.data?.data ?? response.data;

        households.value.unshift(created);
        activeHouseholds.value = getActiveHouseholds(households.value);

        openCreate.value = false;
        createName.value = "";

        await getHouseholds();
        search.value = "";
        if (isMobile.value || routeId.value) selectHouseholdById(created.id);
        else await selectHousehold(created);

        ElMessage.success("Haushalt erstellt");
    } catch (e) {
        console.error(e);
        ElMessage.error("Haushalt konnte nicht erstellt werden. Bitte Namen prüfen und erneut versuchen.");
    } finally {
        createLoading.value = false;
        toggleLoading();
    }
}

function openRenameDialog() {
    if (!selected.value) return;
    renameName.value = householdName(selected.value);
    openRename.value = true;
}

async function renameHousehold() {
    const id = selected.value?.id;
    const name = renameName.value.trim();
    if (!id || !name) return;

    toggleLoading();
    renameLoading.value = true;

    try {
        const response = await householdService.rename(id, {
            name,
            archived: selected.value.archived
        });

        const updated = response.data?.data ?? response.data;
        const idx = households.value.findIndex((h) => h?.id === id);

        if (idx !== -1) {
            households.value[idx] = { ...households.value[idx], ...updated };
        }

        selected.value = { ...selected.value, ...updated };
        activeHouseholds.value = getActiveHouseholds(households.value);

        if (householdStore.activeHouseholdId === id && householdStore.activeHousehold) {
            householdStore.activeHousehold = {
                ...householdStore.activeHousehold,
                ...updated
            };
        }

        openRename.value = false;
        ElMessage.success("Umbenannt");
    } catch (e) {
        console.error(e);
        ElMessage.error("Haushalt konnte nicht umbenannt werden. Bitte erneut versuchen.");
    } finally {
        renameLoading.value = false;
        toggleLoading();
    }
}

async function deleteHousehold() {
    if (!selected.value?.id) return;

    const id = selected.value.id;
    const name = householdName(selected.value);

    try {
        await ElMessageBox.confirm(
            `"${name}" wirklich löschen?`,
            "Haushalt löschen",
            {
                confirmButtonText: "Löschen",
                cancelButtonText: "Abbrechen",
                type: "warning"
            }
        );
    } catch {
        return;
    }

    toggleLoading();

    try {
        await householdService.archive(id, {
            name,
            archived: true
        });

        households.value = households.value.filter((h) => h?.id !== id);
        activeHouseholds.value = getActiveHouseholds(households.value);

        selected.value = null;
        members.value = [];
        lists.value = [];

        const nextHousehold = activeHouseholds.value[activeHouseholds.value.length - 1];
        if (nextHousehold) {
            await selectHousehold(nextHousehold);
        }

        if (routeId.value) await router.replace("/households");
        ElMessage.success("Gelöscht");
    } catch (e) {
        console.error(e);
        ElMessage.error("Löschen fehlgeschlagen. Bitte erneut versuchen.");
    } finally {
        toggleLoading();
    }
}

async function createList() {
    const title = createListName.value.trim();
    if (!selected.value?.id || !title) return;

    toggleLoading();
    createListLoading.value = true;

    try {
        await householdService.createList(selected.value.id, { title, todo: createTodo.value });

        openCreateList.value = false;
        createListName.value = "";

        await getHousehold(selected.value);
        ElMessage.success("Liste erstellt");
    } catch (e) {
        console.error(e);
        ElMessage.error("Liste konnte nicht erstellt werden. Bitte Namen prüfen und erneut versuchen.");
    } finally {
        createListLoading.value = false;
        toggleLoading();
    }
}

function openEditList(list) {
    editListId.value = list.id;
    editListTitle.value = (list.title ?? list.name ?? "").toString();
    openEditListDialog.value = true;
}

async function saveListEdit() {
    const title = editListTitle.value.trim();
    if (!editListId.value || !title) return;

    toggleLoading();
    editListLoading.value = true;

    try {
        await listService.patchList(editListId.value, { title });
        openEditListDialog.value = false;
        await getHousehold(selected.value);
        ElMessage.success("Liste gespeichert");
    } catch (e) {
        console.error(e);
        ElMessage.error("Änderungen konnten nicht gespeichert werden. Bitte erneut versuchen.");
    } finally {
        editListLoading.value = false;
        toggleLoading();
    }
}

async function confirmDeleteList(list) {
    try {
        await ElMessageBox.confirm(
            `"${list.title ?? list.name ?? 'Liste'}" wirklich löschen?`,
            "Liste löschen",
            {
                confirmButtonText: "Löschen",
                cancelButtonText: "Abbrechen",
                type: "warning"
            }
        );
    } catch {
        return;
    }

    toggleLoading();

    try {
        await listService.deleteList(list.id);
        await getHousehold(selected.value);
        ElMessage.success("Liste gelöscht");
    } catch (e) {
        console.error(e);
        ElMessage.error("Löschen fehlgeschlagen. Bitte erneut versuchen.");
    } finally {
        toggleLoading();
    }
}

async function updateRole(row, newRole) {
    if (!selected.value?.id || !row?.id) return;

    const oldRole = row.role;
    row.role = newRole;

    toggleLoading();

    try {
        await householdMemberService.updateRole(selected.value.id, row.userId, {
            role: newRole,
            actingUserId: userStore.me.id
        });

        ElMessage.success("Rolle aktualisiert");
    } catch (e) {
        console.error(e);
        row.role = oldRole;
        ElMessage.error("Rolle konnte nicht gespeichert werden. Prüfe deine Berechtigung.");
    } finally {
        toggleLoading();
    }
}

async function transferOwnership(row) {
    if (!selected.value?.id || !row?.userId) return;

    try {
        await ElMessageBox.confirm(
            `Eigentum an ${row.displayName ?? "dieses Mitglied"} übertragen? Du wirst Bearbeiter.`,
            "Eigentum übertragen",
            {
                confirmButtonText: "Übertragen",
                cancelButtonText: "Abbrechen",
                type: "warning"
            }
        );
    } catch {
        return;
    }

    toggleLoading();
    try {
        await householdService.transferOwnership(selected.value.id, row.userId);
        await getHousehold(selected.value);
        ElMessage.success("Eigentum übertragen");
    } catch (e) {
        console.error(e);
        ElMessage.error("Eigentum konnte nicht übertragen werden.");
    } finally {
        toggleLoading();
    }
}

async function removeMember(row) {
    if (!selected.value?.id || !row?.id) return;

    try {
        await ElMessageBox.confirm(
            "Mitglied wirklich entfernen?",
            "Mitglied entfernen",
            {
                confirmButtonText: "Entfernen",
                cancelButtonText: "Abbrechen",
                type: "warning"
            }
        );
    } catch {
        return;
    }

    const before = [...members.value];
    members.value = members.value.filter((m) => m?.id !== row.id);

    toggleLoading();

    try {
        await householdMemberService.remove(selected.value.id, row.id);
        ElMessage.success("Mitglied entfernt");
    } catch (e) {
        console.error(e);
        members.value = before;
        ElMessage.error("Mitglied konnte nicht entfernt werden. Bitte erneut versuchen.");
    } finally {
        toggleLoading();
    }
}

async function createInviteLink() {
    const householdId = householdStore.activeHousehold?.id;

    if (!householdId) {
        ElMessage.error("Kein Haushalt ausgewählt.");
        return;
    }

    toggleLoading();
    inviteLoading.value = true;

    try {
        const res = await inviteService.create(householdId, {
            role: inviteRole.value
        });

        inviteUrl.value = res.data.url;
        inviteExpiresAt.value = formatExpires(res.data.expiresAt);

        ElMessage.success("Einladungslink erstellt.");
    } catch (e) {
        console.error(e);
        ElMessage.error("Einladungslink konnte nicht erstellt werden. Bitte erneut versuchen.");
    } finally {
        inviteLoading.value = false;
        toggleLoading();
    }
}

async function copyInviteLink() {
    try {
        await navigator.clipboard.writeText(inviteUrl.value);
        ElMessage.success("Link kopiert.");
    } catch (e) {
        console.error(e);
        ElMessage.error("Kopieren nicht möglich. Bitte den Link manuell markieren und kopieren.");
    }
}

function closeInviteDialog() {
    openInvite.value = false;
    inviteRole.value = "EDITOR";
    inviteUrl.value = "";
    inviteExpiresAt.value = "";
}

function formatExpires(expiresAtIso) {
    try {
        return new Date(expiresAtIso).toLocaleString();
    } catch {
        return expiresAtIso;
    }
}
</script>

<style scoped>
.households-page,
.household-layout {
    height: 100%;
    min-height: 0;
}

.household-layout {
    display: flex;
    flex-direction: column;
    gap: 1rem;
}

.household-panels {
    flex: 1;
    min-height: 0;
    grid-template-rows: minmax(0, 1fr);
}

.household-panels > section {
    display: flex;
    flex-direction: column;
    min-width: 0;
    min-height: 0;
}

.household-list,
.household-tabs :deep(.el-tab-pane) {
    overflow-y: auto;
    overscroll-behavior: contain;
    scrollbar-width: thin;
    scrollbar-color: #c3a9ba transparent;
}

.household-tabs :deep(.el-tabs__content) {
    flex: 1;
    min-height: 0;
    padding: 0;
}

.household-tabs :deep(.el-tab-pane) {
    height: 100%;
    padding: 12px;
}

.household-panels .g-empty {
    padding-block: 1rem;
    overflow-y: auto;
}

.household-list {
    margin: 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.household-item {
    display: grid;
    grid-template-columns: auto minmax(0, 1fr) auto;
    align-items: center;
    gap: 12px;
    width: 100%;
    padding: 12px 12px;
    border: 1px solid rgba(38, 33, 42, 0.07);
    border-radius: 1rem;
    background: linear-gradient(180deg, #ffffff 0%, #faf7f8 100%);
    text-align: left;
    cursor: pointer;
}

.household-item--active {
    border-color: #c3a9ba;
    background: linear-gradient(135deg, #f4ebf0 0%, #e9dce4 100%);
    box-shadow: 0 10px 22px rgba(112, 70, 96, 0.12);
}

.household-copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 2px;
}

.household-item-title {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-family: Figtree, ui-sans-serif, system-ui, sans-serif;
    font-size: 0.98rem;
    font-weight: 700;
    letter-spacing: -0.02em;
    line-height: 1.3;
    color: #26212a;
}

.household-item--active .household-item-title {
    color: #583149;
}

.household-item-meta {
    font-size: 0.75rem;
    font-weight: 500;
    color: #675e69;
}

.household-item--active .household-item-meta {
    color: #895974;
}

.household-check {
    display: grid;
    place-items: center;
    width: 28px;
    height: 28px;
    border-radius: 9999px;
    color: #583149;
    background: rgba(255, 255, 255, 0.85);
    border: 1px solid #dac8d3;
}

.members {
    container-type: inline-size;
}

.member-row {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 135px 70px;
    align-items: center;
    gap: 8px;
    padding: 10px 0;
}

@container (max-width: 395px) {
    .member-row {
        grid-template-columns: minmax(0, 1fr) auto;
    }

    .member-name {
        grid-column: 1 / -1;
    }
}

.household-management {
    flex: 1;
    min-height: 0;
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    grid-template-rows: minmax(0, 1fr);
}

.household-tabs {
    grid-area: 1 / 1;
    min-width: 0;
    min-height: 0;
    border-radius: 1rem;
    overflow: clip;
}

.household-tabs :deep(.el-tabs__header) {
    flex: none;
}

.household-tabs.has-action :deep(.el-tabs__header) {
    padding-right: 46px;
}

.household-tabs :deep(#tab-lists),
.panel-add[data-tab="lists"] {
    --tab-accent: var(--shopping-accent);
}

.household-tabs :deep(#tab-todos),
.panel-add[data-tab="todos"] {
    --tab-accent: var(--todo-accent);
}

.household-tabs :deep(#tab-members),
.panel-add[data-tab="members"] {
    --tab-accent: var(--member-accent);
}

.household-tabs :deep(.el-tabs__header .el-tabs__item) {
    height: 46px;
    color: var(--tab-accent);
    background: color-mix(in srgb, var(--tab-accent) 2%, white);
}

.household-tabs :deep(.el-tabs__header .el-tabs__item:hover) {
    color: var(--tab-accent);
    background: color-mix(in srgb, var(--tab-accent) 6%, white);
}

.household-tabs :deep(.el-tabs__header .el-tabs__item.is-active) {
    color: var(--tab-accent);
    background: color-mix(in srgb, var(--tab-accent) 9%, white);
    box-shadow: inset 0 -2px var(--tab-accent);
    font-weight: 700;
}

.household-management > .panel-add {
    grid-area: 1 / 1;
    place-self: start end;
    position: relative;
    z-index: 5;
    margin: 8px 7px 0 0;
}


@media (max-width: 767px) {
    .household-panels {
        grid-template-rows: minmax(0, 1fr);
    }



    .household-layout .g-panel {
        padding: 10px;
    }

    .household-panels .mb-4 {
        margin-bottom: 8px;
    }

    .list-card :deep(.el-card__body) {
        padding: 6px 10px;
    }

    .list-card :deep(.el-dropdown .el-button) {
        width: 44px;
        height: 44px;
    }

    .household-tabs :deep(.el-tab-pane) {
        padding: 8px;
    }


    .household-list { gap: 5px; }
    .household-item { padding: 6px 10px; }
    .household-heading { flex-shrink: 0; }
}

@media (max-height: 700px) {
    .household-layout .g-page-sub {
        display: none;
    }


    .household-layout .g-panel {
        padding: 8px;
    }

    .household-panels .mb-4 {
        margin-bottom: 4px;
    }
}

@media (max-height: 500px) and (max-width: 767px) {


    .household-panels h2 {
        -webkit-line-clamp: 1;
    }
}

@media (max-width: 900px) {
    .household-tabs :deep(.el-tabs__header .el-tabs__item) {
        padding-inline: 3px !important;
        font-size: 12px;
    }

    .custom-tabs-label {
        flex-direction: column;
        line-height: 1.1;
    }
}

.list-card:hover {
    background-color: #f4ebf0;
}

.custom-tabs-label {
    display: inline-flex;
    align-items: center;
    gap: 0.35rem;
}

.list-card {
    cursor: pointer;
    border-radius: 1rem;
    border-color: rgba(38, 33, 42, 0.06);
    transition: background-color 0.15s ease, border-color 0.15s ease, box-shadow 0.15s ease;
}

.list-card:hover {
    box-shadow: 0 8px 20px rgba(112, 70, 96, 0.08);
}
</style>
