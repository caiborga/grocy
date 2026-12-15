<template>
	<section class="preview" aria-label="Interaktive Listenvorschau">
		<div class="flex items-center justify-between gap-2">
			<h3 class="font-display text-xl font-bold tracking-tight">Grillabend</h3>
			<button type="button" class="reset" @click="reset">
				<el-icon aria-hidden="true"><RefreshLeft /></el-icon>
				Zurücksetzen
			</button>
		</div>
		<div class="my-3 flex rounded-xl bg-primary-soft p-1" role="group" aria-label="Liste auswählen">
			<button v-for="option in options" :key="option.key" type="button"
				class="list-choice" :aria-pressed="active === option.key" @click="active = option.key">
				<el-icon aria-hidden="true"><component :is="option.icon" /></el-icon>
				{{ option.label }}
			</button>
		</div>
		<p class="flex justify-between text-sm text-muted" role="status">
			<span>{{ count }} von {{ rows.length }} erledigt</span>
			<strong class="text-primary">{{ percent }} %</strong>
		</p>
		<div class="mb-4 mt-2 h-2 overflow-hidden rounded-full bg-primary-soft">
			<div class="h-full rounded-full bg-primary motion-safe:transition-all" :style="{ width: percent + '%' }" />
		</div>
		<template v-if="active === 'todos'">
			<button type="button" class="flex min-h-11 w-full items-center gap-2 rounded-xl bg-primary-soft px-3 text-left font-semibold text-primary-deep"
				:aria-expanded="expanded" @click="expanded = !expanded">
				<el-icon aria-hidden="true"><ArrowDown v-if="expanded" /><ArrowRight v-else /></el-icon>
				Vorbereitung
			</button>
			<p v-if="expanded" class="mx-3 my-2 text-sm text-muted">
				Die Gäste kommen um 18 Uhr. Bei Regen decken wir im Wohnzimmer.
			</p>
		</template>
		<ul v-if="active === 'shopping' || expanded" class="divide-y divide-border" :class="{ nested: active === 'todos' }">
			<li v-for="row in rows" :key="row.title">
				<label class="flex min-h-14 cursor-pointer items-center gap-3 py-2">
					<span class="relative inline-flex shrink-0">
						<input v-model="checked" type="checkbox" :value="row.title"
							class="h-5 w-5 cursor-pointer accent-primary" @change="celebrate(row.title)" />
						<MagicDust v-if="spark === row.title" flight @finished="spark = ''" />
					</span>
					<span class="min-w-0">
						<span class="block font-medium" :class="{ 'line-through text-muted': checked.includes(row.title) }">
							{{ row.title }}
						</span>
						<span class="block text-xs text-muted">
							<strong v-if="row.priority" :class="{ 'text-danger': row.priority === 'Hoch' }">{{ row.priority }} · </strong>
							{{ row.detail }}
						</span>
					</span>
				</label>
			</li>
		</ul>
		<p class="mt-3 border-t border-border pt-3 text-center text-xs text-muted">
			Beispieldaten · Änderungen bleiben nur in dieser Vorschau.
		</p>
	</section>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import { ArrowDown, ArrowRight, Checked, RefreshLeft, ShoppingCart } from "@element-plus/icons-vue";
import MagicDust from "@/components/MagicDust.vue";

const options = [
	{ key: "shopping", label: "Einkauf", icon: ShoppingCart },
	{ key: "todos", label: "To-dos", icon: Checked }
] as const;
type View = (typeof options)[number]["key"];
type Row = { title: string; detail: string; priority?: string };
const examples: Record<View, Row[]> = {
	todos: [
		{ title: "Getränke kalt stellen", priority: "Hoch", detail: "Samstag, 14 Uhr" },
		{ title: "Nudelsalat vorbereiten", priority: "Normal", detail: "Samstag, 16 Uhr" },
		{ title: "Stühle ausleihen", priority: "Niedrig", detail: "Freitag" }
	],
	shopping: [
		{ title: "Fusilli", detail: "500 g · Nudelsalat" },
		{ title: "Kirschtomaten", detail: "300 g · Nudelsalat" },
		{ title: "Grillkäse", detail: "4 Stück" },
		{ title: "Apfelschorle", detail: "6 Flaschen" }
	]
};
const active = ref<View>("todos");
const expanded = ref(true);
const initial = ["Stühle ausleihen", "Grillkäse"];
const checked = ref([...initial]);
const spark = ref("");
const rows = computed(() => examples[active.value]);
const count = computed(() => rows.value.filter(row => checked.value.includes(row.title)).length);
const percent = computed(() => Math.round(count.value / rows.value.length * 100));

function celebrate(title: string) {
	spark.value = checked.value.includes(title) && !window.matchMedia("(prefers-reduced-motion: reduce)").matches
		? title : "";
}

function reset() {
	checked.value = [...initial];
	spark.value = "";
	expanded.value = true;
}
</script>

<style scoped>
.preview {
	@apply mx-auto w-full max-w-md rounded-panel border border-border bg-white shadow-lift;
	padding: clamp(14px, 2.4vw, 28px);
}
.list-choice, .reset {
	@apply inline-flex min-h-11 items-center justify-center gap-1.5 text-sm font-semibold text-primary;
}
.list-choice {
	@apply flex-1 rounded-lg;
}
.list-choice[aria-pressed="true"] {
	@apply bg-white text-primary-deep shadow-sm;
}
.nested {
	@apply ml-2 border-l-2 border-primary/20 pl-3;
}
</style>
