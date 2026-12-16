<template>
	<el-button circle plain :aria-pressed="active" :title="label" :aria-label="label" @click="active = !active">
		<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
			stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
			<path v-if="active" d="M3 8h5V3m8 0v5h5m0 8h-5v5M8 21v-5H3" />
			<path v-else d="M3 8V3h5m8 0h5v5m0 8v5h-5M8 21H3v-5" />
			<circle cx="12" cy="12" r="2" fill="currentColor" stroke="none" />
		</svg>
	</el-button>
</template>

<script setup>
import { computed } from "vue";

const active = defineModel({ type: Boolean, required: true });
const props = defineProps({ enabledLabel: { type: String, default: "Fokusmodus aktivieren" } });
const label = computed(() => active.value ? "Fokusmodus beenden" : props.enabledLabel);
</script>
