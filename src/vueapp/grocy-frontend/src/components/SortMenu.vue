<template>
	<el-dropdown trigger="click" @command="order = $event">
		<el-button circle plain title="Sortieren" aria-label="Sortieren">
			<el-icon><Sort /></el-icon>
		</el-button>
		<template #dropdown>
			<el-dropdown-menu>
				<el-dropdown-item v-for="(label, value) in options" :key="value" :command="value">
					<span class="flex w-full items-center justify-between gap-3">
						{{ label }} <el-icon v-if="order === value"><Check /></el-icon>
					</span>
				</el-dropdown-item>
			</el-dropdown-menu>
		</template>
	</el-dropdown>
</template>

<script setup>
const order = defineModel({ type: String, required: true });
const options = {
	created_desc: "Neueste zuerst",
	created_asc: "Älteste zuerst",
	title_asc: "A–Z",
	title_desc: "Z–A"
};
</script>
