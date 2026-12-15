<script setup lang="ts">
import type { TodoDetails } from "@/models/Item";

defineProps<{ todo: TodoDetails }>();
const priorities = { HIGH: "Hoch", NORMAL: "Normal", LOW: "Niedrig" };
const dueFormat = new Intl.DateTimeFormat("de-DE", { dateStyle: "medium", timeStyle: "short" });
</script>

<template>
    <div class="mt-1 flex flex-wrap gap-x-2 gap-y-1 text-xs text-muted">
        <strong :class="{ 'text-danger': todo.priority === 'HIGH' }">
            {{ priorities[todo.priority] }}
        </strong>
        <time v-if="todo.dueAt" :datetime="todo.dueAt">
            {{ dueFormat.format(new Date(todo.dueAt)) }}
        </time>
    </div>
</template>
