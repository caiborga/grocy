<template>
    <h1 class="g-page-title">
        <button type="button" class="switch-trigger" aria-haspopup="dialog"
            :aria-expanded="open" :aria-label="'Liste wechseln, aktuell ' + current.title"
            title="Liste wechseln" @click="show">
            <span class="truncate">{{ current.title }}</span>
            <svg class="switch-chevron" width="20" height="20" viewBox="0 0 20 20"
                fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
                stroke-linejoin="round" aria-hidden="true">
                <path d="M5 7.5 10 12.5 15 7.5" />
            </svg>
        </button>
    </h1>

    <el-dialog v-model="open" title="Liste wechseln" class="list-switcher"
        align-center append-to-body destroy-on-close @closed="query = ''">
        <p class="mb-2 flex-none text-sm leading-5 text-muted [overflow-wrap:anywhere]">{{ householdName }}</p>
        <el-tabs v-model="activeTab" stretch class="switch-tabs" :data-tab="activeTab" @tab-change="query = ''">
            <el-tab-pane v-for="group in groups" :key="group.key" :name="group.key">
                <template #label>
                    <span class="flex items-center gap-1.5">
                        <el-icon><Checked v-if="group.todo" /><ShoppingCart v-else /></el-icon>
                        {{ group.label }}
                        <span class="rounded-full count px-2 text-xs leading-5">{{ group.count }}</span>
                    </span>
                </template>
                <el-input v-if="group.count > 6 || query" v-model="query" clearable size="large"
                    placeholder="Liste suchen" aria-label="Liste suchen" class="mb-3 flex-none">
                    <template #prefix><el-icon><Search /></el-icon></template>
                </el-input>
                <div :key="activeTab" class="switch-options" :aria-busy="loading">
                    <div v-if="failed" role="alert" class="py-2 text-center">
                        Listen konnten nicht geladen werden.
                        <el-button link type="primary" @click="show">Erneut versuchen</el-button>
                    </div>
                    <p v-else-if="!group.entries.length" role="status" class="py-5 text-center text-muted">
                        {{ loading ? "Listen werden geladen …" : query ? "Keine passende Liste" :
                            group.todo ? "Noch keine To-do-Listen" : "Noch keine Einkaufslisten" }}
                    </p>
                    <button v-for="entry in group.entries" :key="entry.id" type="button"
                        class="switch-option" :aria-current="entry.id === current.id ? 'page' : undefined"
                        @click="select(entry)">
                        <span class="min-w-0 break-words font-medium">{{ entry.title }}</span>
                        <el-icon v-if="entry.isDefault" class="shrink-0 text-amber-500" aria-label="Standardliste">
                            <StarFilled />
                        </el-icon>
                        <span class="ml-auto shrink-0 text-xs tabular-nums text-muted">
                            {{ entry.stats.total - entry.stats.checked }} offen
                        </span>
                        <el-icon v-if="entry.id === current.id" class="shrink-0 text-primary"><Check /></el-icon>
                    </button>
                </div>
            </el-tab-pane>
        </el-tabs>
    </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import { useRouter } from "vue-router";
import type { List } from "@/models/List";
import { useHouseholdStore } from "@/stores/householdStore";
import { householdService } from "@/services/householdService";

const props = defineProps<{ current: List }>();
const household = useHouseholdStore();
const router = useRouter();
const open = ref(false);
const loading = ref(false);
const failed = ref(false);
const query = ref("");
const activeTab = ref("shopping");
const sameHousehold = props.current.householdId === household.activeHousehold?.id;
const householdName = ref(sameHousehold ? household.activeHousehold?.name : "");
const source = ref<List[]>(sameHousehold ? household.householdlists : []);
const lists = computed(() => source.value.filter(list => !list.archived)
    .sort((a, b) => a.title.localeCompare(b.title, "de", { numeric: true })));

const groups = computed(() => {
    const term = query.value.trim().toLocaleLowerCase("de");
    return [false, true].map(todo => {
        const entries = lists.value.filter(list => !!list.todo === todo);
        return {
            todo,
            key: todo ? "todos" : "shopping",
            label: todo ? "To-dos" : "Einkauf",
            count: entries.length,
            entries: entries.filter(list => list.title.toLocaleLowerCase("de").includes(term))
        };
    });
});

async function show() {
    if (!open.value) {
        activeTab.value = props.current.todo ? "todos" : "shopping";
        query.value = "";
    }
    open.value = true;
    if (loading.value) return;
    const id = props.current.householdId ?? household.activeHousehold?.id;
    failed.value = !id;
    if (!id) return;
    loading.value = true;
    try {
        const { data } = await householdService.getById(id);
        householdName.value = data.name;
        source.value = data.lists ?? [];
    } catch {
        source.value = [];
        failed.value = true;
    } finally {
        loading.value = false;
    }
}

function select(entry: List) {
    open.value = false;
    if (entry.id !== props.current.id) void router.push(`/lists/${entry.id}`);
}
</script>

<style scoped>
.switch-trigger {
    @apply flex min-h-11 max-w-full items-center gap-2 rounded-xl text-left;
    margin-inline-start: -8px;
    padding: 4px 10px 4px 8px;
    font: inherit;
    letter-spacing: inherit;
    transition: background-color 150ms, color 150ms;
}

.switch-trigger:is(:hover, :focus-visible, :active, [aria-expanded="true"]) {
    @apply bg-primary-soft text-primary-deep;
}

.switch-chevron {
    @apply block shrink-0;
    color: var(--g-primary);
}

.switch-trigger[aria-expanded="true"] .switch-chevron {
    transform: rotate(180deg);
}

@media (prefers-reduced-motion: no-preference) {
    .switch-chevron {
        transition: transform 160ms ease;
    }
}

.switch-option {
    @apply flex min-h-12 w-full items-center gap-2 rounded-xl px-3 py-2 text-left text-base text-ink hover:bg-bg;
}

.switch-option[aria-current] {
    @apply bg-primary-soft text-primary-deep;
}

.switch-tabs,
.switch-tabs :deep(#tab-shopping) { --tab-accent: var(--shopping-accent); }
.switch-tabs[data-tab="todos"],
.switch-tabs :deep(#tab-todos) { --tab-accent: var(--todo-accent); }

.switch-tabs :deep(.el-tabs__active-bar) { background: var(--tab-accent); }
.switch-tabs :deep(.el-tabs__item) {
    color: var(--tab-accent);
    background: color-mix(in srgb, var(--tab-accent) 2%, white);
}
.switch-tabs :deep(.el-tabs__item.is-active),
.switch-tabs .count, .switch-tabs .switch-option[aria-current] {
    color: var(--tab-accent);
    background: color-mix(in srgb, var(--tab-accent) 9%, white);
}
.switch-tabs .switch-option .text-primary { color: inherit; }

.switch-tabs,
.switch-tabs :deep(.el-tabs__content),
.switch-tabs :deep(.el-tab-pane) {
    display: flex;
    flex-direction: column;
    min-height: 0;
    flex: 1 1 auto;
}

.switch-tabs :deep(.el-tabs__header) {
    flex: none;
    margin-bottom: 12px;
}

.switch-tabs :deep(.el-tabs__item) {
    height: 44px;
    padding: 0 4px;
}

.switch-options {
    min-height: 0;
    flex: 1 1 auto;
    overflow-y: auto;
    overscroll-behavior: contain;
}

:global(.el-dialog.list-switcher) {
    display: flex;
    flex-direction: column;
    width: min(440px, 94vw);
    max-height: 80dvh;
}

:global(.list-switcher .el-dialog__body) {
    display: flex;
    flex-direction: column;
    min-height: 0;
}

@media (max-width: 640px) {
    :global(.el-dialog.list-switcher) {
        align-self: flex-end;
        width: 100%;
        margin: 0;
        padding-bottom: max(16px, env(safe-area-inset-bottom));
        border-radius: 22px 22px 0 0 !important;
    }
}
</style>
