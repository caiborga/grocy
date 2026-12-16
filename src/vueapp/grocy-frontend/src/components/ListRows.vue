<template>
    <ul v-if="!list.todo" class="divide-y divide-border">
        <li v-for="item in items" :key="item.id"><slot :item="item" /></li>
    </ul>
    <div v-else ref="board" class="space-y-3" @keydown.esc="cancelDrag">
        <p v-if="!sections.length" class="g-empty text-sm text-muted">
            {{ list.stats.total ? "Keine Aufgaben für diesen Filter" : "Füge oben deine erste Aufgabe hinzu." }}
        </p>
        <section v-for="section in sections" :key="section.name" :data-group="section.name"
            class="rounded-xl" :class="{ 'drop-target': target?.name === section.name && !target?.pair }">
            <div class="group-heading">
                <button type="button" class="flex min-h-11 min-w-0 flex-1 items-center gap-2 text-left"
                    :aria-expanded="!folded.has(section.name)" @click="fold(section.name)">
                    <el-icon class="shrink-0"><ArrowRight v-if="folded.has(section.name)" /><ArrowDown v-else /></el-icon>
                    <span class="font-semibold [overflow-wrap:anywhere]">{{ section.name || "Ohne Gruppe" }}</span>
                    <span class="text-xs tabular-nums text-muted">{{ section.rows.length }}</span>
                </button>
                <button v-if="editable && section.name" class="g-icon-btn" type="button"
                    :aria-label="'Gruppennotiz bearbeiten: ' + section.name" title="Gruppennotiz bearbeiten"
                    @click="editGroup(section.name)">
                    <el-icon><EditPen /></el-icon>
                </button>
            </div>
            <template v-if="!folded.has(section.name)">
                <p v-if="section.note" class="mx-3 my-2 whitespace-pre-wrap text-sm text-muted [overflow-wrap:anywhere]">{{ section.note }}</p>
                <ul :class="{ 'nested-tasks': section.name }" class="divide-y divide-border">
                    <li v-for="item in section.rows" :key="item.id" :data-item="item.id"
                        class="flex items-center" :class="{ 'drop-target': target?.pair === item.id, 'opacity-50': drag?.id === item.id }">
                        <button v-if="editable" type="button" class="grip" :disabled="saving"
                            :aria-label="'Aufgabe verschieben: ' + item.title" title="Ziehen oder Gruppe auswählen"
                            @pointerdown="startDrag($event, item)" @click="pick($event, item)">
                            <svg width="16" height="22" viewBox="0 0 16 22" fill="currentColor" aria-hidden="true">
                                <circle v-for="i in 6" :key="i" :cx="i % 2 ? 5 : 11" :cy="5 + 6 * Math.floor((i - 1) / 2)" r="1.6" />
                            </svg>
                        </button>
                        <slot :item="item" />
                    </li>
                </ul>
                <p v-if="!section.rows.length" class="px-4 py-3 text-sm text-muted">
                    {{ drag ? "Hier ablegen" : "Keine sichtbaren Aufgaben" }}
                </p>
            </template>
        </section>
        <Teleport v-if="editable && groupToolbar" :to="groupToolbar">
            <el-button circle plain data-new-group
                title="Neue Gruppe" aria-label="Neue Gruppe"
                :class="{ 'ring-2 ring-primary ring-offset-2': target?.create }" @click="createGroup([])">
                <el-icon :size="16"><FolderAdd /></el-icon>
            </el-button>
        </Teleport>
        <Teleport to="body">
            <div v-if="drag" class="drag-preview" :style="{ left: previewX + 'px', top: drag.y + 'px' }">
                {{ target?.pair || target?.create ? "Neue Gruppe" : target ? target.name || "Ohne Gruppe" : drag.title }}
            </div>
        </Teleport>
        <el-dialog v-model="dialog" :title="moving ? 'Aufgabe verschieben' : editing ? 'Gruppe bearbeiten' : 'Neue Gruppe'"
            width="92%" class="max-w-[420px]" align-center append-to-body>
            <template v-if="moving">
                <p class="mb-3 truncate font-semibold">{{ moving.title }}</p>
                <p class="mb-2 text-sm text-muted">Ziehe zwei Aufgaben ohne Gruppe am Griff aufeinander, um sie zu gruppieren.</p>
                <button type="button" class="choice" @click="createGroup([moving.id])">＋ Neue Gruppe</button>
                <div class="max-h-[45dvh] overflow-y-auto">
                    <button v-for="name in ['', ...groups]" :key="name" type="button" class="choice"
                        :disabled="saving || name === (moving.todo.groupName || '')" @click="move(moving.id, name)">
                        {{ name || "Ohne Gruppe" }}
                    </button>
                </div>
            </template>
            <form v-else class="space-y-4" @submit.prevent="saveGroup">
                <label class="block">Gruppenname
                    <el-input v-model="title" maxlength="80" size="large" :disabled="editing" placeholder="z. B. Anreise" />
                </label>
                <label class="block">Gruppennotiz (optional)
                    <el-input v-model="note" type="textarea" :rows="4" maxlength="2000"
                        placeholder="Was gilt für alle Aufgaben dieser Gruppe?" />
                </label>
                <div class="flex flex-wrap justify-between gap-2">
                    <el-button v-if="editing" type="danger" text :disabled="saving" @click="remove">Gruppe auflösen</el-button>
                    <el-button native-type="submit" class="!ml-auto" type="primary" :loading="saving"
                        :disabled="!title.trim()">Speichern</el-button>
                </div>
            </form>
        </el-dialog>
    </div>
</template>

<script setup>
import { computed, onBeforeUnmount, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { listService } from "@/services/listService";

const props = defineProps(["list", "items", "groups", "filter", "status", "editable", "groupToolbar"]);
const emit = defineEmits(["updated"]);
const folded = ref(new Set());
const board = ref(null);
const dialog = ref(false);
const editing = ref(false);
const moving = ref(null);
const title = ref("");
const note = ref("");
const ids = ref([]);
const saving = ref(false);
const drag = ref(null);
const target = ref(null);

const sections = computed(() => {
    const byName = new Map();
    for (const item of props.items) {
        const name = item.todo?.groupName || "";
        if (!byName.has(name)) byName.set(name, []);
        byName.get(name).push(item);
    }
    const names = ["", ...props.groups];
    const visible = names.filter(name => {
        if (byName.has(name)) return true;
        if (props.filter !== "*") return props.filter === (name ? "g:" + name : "-");
        return name && props.status === "all";
    });
    // Append hidden destinations so the rows under the pointer stay in place.
    if (drag.value) visible.push(...names.filter(name => !visible.includes(name)));
    return visible.map(name => ({
        name, rows: byName.get(name) || [],
        note: Object.hasOwn(props.list.groupNotes ?? {}, name) ? props.list.groupNotes[name] : ""
    }));
});

function fold(name) {
    if (!folded.value.delete(name)) folded.value.add(name);
}

function createGroup(itemIds) {
    ids.value = itemIds;
    title.value = note.value = "";
    editing.value = false;
    moving.value = null;
    dialog.value = true;
}

function editGroup(name) {
    createGroup([]);
    editing.value = true;
    title.value = name;
    note.value = Object.hasOwn(props.list.groupNotes ?? {}, name) ? props.list.groupNotes[name] : "";
}

function saveGroup() {
    const name = title.value.trim();
    if (!name) return;
    if (!editing.value && props.groups.includes(name)) {
        ElMessage.warning("Diese Gruppe gibt es bereits.");
        return;
    }
    save({ name, note: note.value, itemIds: ids.value });
}

async function remove() {
    try {
        await ElMessageBox.confirm("Die Aufgaben bleiben ohne Gruppe erhalten. Die Gruppennotiz wird gelöscht.",
            "Gruppe auflösen?", { confirmButtonText: "Auflösen", cancelButtonText: "Abbrechen" });
    } catch { return; }
    save({ name: title.value, remove: true });
}

function move(id, name) {
    save({ name, itemIds: [id] });
}

async function save(change) {
    if (saving.value) return;
    saving.value = true;
    try {
        const { data } = await listService.updateGroup(props.list.id, change);
        emit("updated", change, data);
        folded.value.delete(change.remove ? "" : change.name);
        dialog.value = false;
        ElMessage.success(change.remove ? "Gruppe aufgelöst" : change.note != null ? "Gruppe gespeichert"
            : change.name ? "Verschoben nach „" + change.name + "“" : "Aus Gruppe entfernt");
    } catch {
        ElMessage.error("Änderung konnte nicht gespeichert werden.");
    } finally {
        saving.value = false;
    }
}

let pointer;
let frame;
let suppressClick = false;
const previewX = computed(() => Math.max(12, Math.min(drag.value.x - 80, window.innerWidth - 200)));

function pick(event, item) {
    if (event.detail && suppressClick) return;
    moving.value = item;
    dialog.value = true;
}

function startDrag(event, item) {
    if (!event.isPrimary || event.button !== 0 || pointer) return;
    suppressClick = false;
    pointer = { id: event.pointerId, x: event.clientX, y: event.clientY, item };
    event.currentTarget.setPointerCapture(event.pointerId);
    window.addEventListener("pointermove", track);
    window.addEventListener("pointerup", drop);
    window.addEventListener("pointercancel", cancelDrag);
    window.addEventListener("blur", cancelDrag);
}

function track(event) {
    if (event.pointerId !== pointer.id) return;
    const x = event.clientX, y = event.clientY;
    if (!drag.value && Math.hypot(x - pointer.x, y - pointer.y) < 7) return;
    if (!drag.value) {
        frame = requestAnimationFrame(scroll);
        window.addEventListener("keydown", onKey);
    }
    suppressClick = true;
    drag.value = { id: pointer.item.id, title: pointer.item.title, x, y };
    hitTest(x, y);
}

function hitTest(x, y) {
    const el = document.elementFromPoint(x, y);
    target.value = null;
    if (props.groupToolbar?.contains(el) && el.closest("[data-new-group]")) {
        target.value = { create: true };
        return;
    }
    if (!el || !board.value?.contains(el)) return;
    const name = el.closest("[data-group]")?.dataset.group;
    if (name == null) return;
    const other = el.closest("[data-item]")?.dataset.item;
    if (!name && other && other !== pointer.item.id && !pointer.item.todo.groupName) {
        target.value = { pair: other };
    } else if (name !== (pointer.item.todo.groupName || "")) {
        target.value = { name };
    }
}

function scroll() {
    const { x, y } = drag.value;
    const scroller = board.value?.closest(".list-scroll");
    if (!scroller) return;
    const { top, bottom } = scroller.getBoundingClientRect();
    const edge = Math.min(60, (bottom - top) / 4);
    const speed = y < top + edge ? -9 : y > bottom - edge ? 9 : 0;
    if (speed) {
        scroller.scrollBy(0, speed);
        hitTest(x, y);
    }
    frame = requestAnimationFrame(scroll);
}

function drop(event) {
    if (event.pointerId !== pointer.id) return;
    if (drag.value) hitTest(event.clientX, event.clientY);
    const destination = target.value;
    const id = pointer.item.id;
    cancelDrag();
    if (!destination) return;
    if (destination.pair) createGroup([id, destination.pair]);
    else if (destination.create) createGroup([id]);
    else move(id, destination.name);
}

function onKey(event) {
    if (event.key === "Escape") cancelDrag();
}

function cancelDrag() {
    cancelAnimationFrame(frame);
    pointer = null;
    drag.value = target.value = null;
    window.removeEventListener("pointermove", track);
    window.removeEventListener("pointerup", drop);
    window.removeEventListener("pointercancel", cancelDrag);
    window.removeEventListener("blur", cancelDrag);
    window.removeEventListener("keydown", onKey);
}
onBeforeUnmount(cancelDrag);
</script>

<style scoped>
.choice {
    @apply flex min-h-11 w-full items-center gap-2 rounded-xl px-3 text-left font-semibold text-primary hover:bg-primary-soft disabled:opacity-50;
}
.group-heading {
    @apply flex items-center gap-2 rounded-xl bg-primary-soft px-3 text-primary-deep;
}
.nested-tasks {
    @apply ml-3 border-l-2 border-primary/20 pl-1 sm:ml-5 sm:pl-2;
}
.grip {
    @apply flex min-h-12 w-8 shrink-0 touch-none select-none items-center justify-center text-muted hover:text-primary;
    cursor: grab;
}
.drop-target {
    @apply rounded-xl bg-primary-soft ring-2 ring-primary;
}
.drag-preview {
    @apply pointer-events-none fixed z-[4000] max-w-[180px] truncate rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-white shadow-lift;
    transform: translateY(-130%);
}
</style>
