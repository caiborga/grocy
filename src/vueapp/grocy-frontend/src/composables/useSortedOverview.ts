import { computed, ref, watch, type Ref } from "vue";

const collator = new Intl.Collator("de", { numeric: true, sensitivity: "base" });

export function useSortedOverview<T extends { createdAt?: string | Date }>(
	key: string, entries: Ref<T[]>, title: (entry: T) => string
) {
	const order = ref(sessionStorage.getItem(key) || "created_desc");
	watch(order, value => sessionStorage.setItem(key, value));
	const sorted = computed(() => {
		const direction = order.value.endsWith("_desc") ? -1 : 1;
		const byDate = order.value.startsWith("created");
		return [...entries.value].sort((a, b) => {
			if (byDate) {
				const timeA = Date.parse(String(a.createdAt ?? "")) || 0;
				const timeB = Date.parse(String(b.createdAt ?? "")) || 0;
				if (timeA !== timeB) return direction * (timeA - timeB);
			}
			return (byDate ? 1 : direction) * collator.compare(title(a), title(b));
		});
	});
	return { order, sorted };
}
