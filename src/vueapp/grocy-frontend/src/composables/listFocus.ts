import { ref, watch } from "vue";

export const compactHeader = ref(sessionStorage.getItem("listfairy.compactHeader") === "true");
watch(compactHeader, active => sessionStorage.setItem("listfairy.compactHeader", String(active)));
