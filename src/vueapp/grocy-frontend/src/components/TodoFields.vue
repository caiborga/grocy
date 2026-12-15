<script setup lang="ts">
import { useId } from "vue";
import type { TodoDetails } from "@/models/Item";

const groupListId = useId();
const details = defineModel<TodoDetails>({ required: true });
defineProps<{ groups: string[] }>();
</script>

<template>
    <div class="space-y-3 pb-2 text-sm text-ink">
        <label class="block">Priorität
            <el-select v-model="details.priority" size="large" aria-label="Priorität">
                <el-option label="Hoch" value="HIGH" />
                <el-option label="Normal" value="NORMAL" />
                <el-option label="Niedrig" value="LOW" />
            </el-select>
        </label>
        <label class="block">Gruppe
            <input v-model="details.groupName" :list="groupListId" maxlength="80"
                placeholder="Auswählen oder neu eingeben"
                class="block h-10 w-full rounded-lg border border-border bg-transparent px-2" />
            <datalist :id="groupListId">
                <option v-for="group in groups" :key="group" :value="group" />
            </datalist>
        </label>
        <label class="block">Fällig am (optional)
            <input type="datetime-local" :value="details.dueAt"
                @input="details.dueAt = ($event.target as HTMLInputElement).value || null"
                class="block h-10 w-full min-w-0 rounded-lg border border-border bg-transparent px-2" />
        </label>
    </div>
</template>
