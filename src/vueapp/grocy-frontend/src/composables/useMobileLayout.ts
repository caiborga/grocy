import { onBeforeUnmount, onMounted, ref } from "vue";

export function useMobileLayout() {
	const media = window.matchMedia("(max-width: 767px)");
	const isMobile = ref(media.matches);
	const update = () => { isMobile.value = media.matches; };
	onMounted(() => media.addEventListener("change", update));
	onBeforeUnmount(() => media.removeEventListener("change", update));
	return isMobile;
}
