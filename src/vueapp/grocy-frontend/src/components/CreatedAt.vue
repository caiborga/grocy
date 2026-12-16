<template>
	<time v-if="date" :datetime="date.toISOString()" :title="description"
		class="whitespace-nowrap text-[11px] font-normal tabular-nums text-muted">
		{{ detailed ? description : "Erstellt " + shortDate.format(date) }}
	</time>
</template>

<script lang="ts">
const shortDate = new Intl.DateTimeFormat("de-DE", { dateStyle: "short" });
const fullDate = new Intl.DateTimeFormat("de-DE", { dateStyle: "medium", timeStyle: "short" });
</script>

<script setup lang="ts">
import { computed } from "vue";

const props = defineProps<{ value?: string | Date | null; detailed?: boolean }>();
const date = computed(() => {
	if (!props.value) return null;
	const parsed = new Date(props.value);
	return Number.isFinite(parsed.getTime()) ? parsed : null;
});
const description = computed(() => date.value ? "Erstellt am " + fullDate.format(date.value) + " Uhr" : "");
</script>
