<template>
	<AuthLayout
		title="E-Mail prüfen"
		:subtitle="localMode ? 'Entwicklermodus · Lokaler Mailversand deaktiviert' : 'Wir haben dir einen Bestätigungslink gesendet.'"
	>
		<p class="mb-6 text-center text-sm leading-relaxed text-muted">
			{{ localMode ? 'Du kannst deinen Account hier direkt aktivieren.' : 'Öffne den Link in deiner Mail, um deinen Account zu aktivieren.' }}
			<span v-if="email" class="mt-2 block font-medium text-ink">
				{{ email }}
			</span>
		</p>

		<el-button v-if="localMode" type="primary" round class="mb-4 w-full"
            :disabled="loading || !email" @click="confirmDirectly">
            E-Mail direkt bestätigen
        </el-button>

        <el-button
            :class="{ '!ml-0': localMode }"
            :type="localMode ? 'default' : 'primary'"
			class="w-full"
			round
			:loading="loading"
			:disabled="loading"
			@click="resend()"
		>
			{{ localMode ? 'Neuen Link anfordern' : 'E-Mail erneut senden' }}
		</el-button>

		<div class="mt-6 text-center text-sm">
			<router-link
				to="/login"
				class="font-semibold text-primary hover:underline"
			>
				Zurück zum Login
			</router-link>
		</div>
	</AuthLayout>
</template>

<script setup>
import { computed, ref, watch } from "vue";
import { usePublicConfig } from "@/services/publicConfig";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { authService } from "@/services/authService";
import AuthLayout from "@/components/AuthLayout.vue";

const route = useRoute();
const router = useRouter();
const { directVerification, loadPublicConfig } = usePublicConfig();
loadPublicConfig();
const loading = ref(false);

const email = computed(() => {
	const value = route.query.email;
	return typeof value === "string" ? value : "";
});

const link = ref(authService.takeVerificationLink(email.value));
watch(email, value => { link.value = authService.takeVerificationLink(value); });

const localMode = computed(() => directVerification.value || !!link.value);

async function confirmDirectly() {
    if (!link.value) await resend(true);
    if (link.value) await router.push(link.value);
}

async function resend(confirm = false) {
	if (!email.value) {
		ElMessage.error("Keine E-Mail-Adresse gefunden.");
		return;
	}

	loading.value = true;
	try {
		const requestedEmail = email.value;
        const { data } = await authService.resendVerification(requestedEmail);
        if (email.value !== requestedEmail) return;
        link.value = data.devVerificationLink;
        if (data.alreadyVerified) {
            ElMessage.info(data.message);
            await router.replace("/login");
            return;
        }
        if (directVerification.value && !link.value) {
            ElMessage.info("Für diese Adresse gibt es kein Konto. Prüfe die Adresse oder registriere dich.");
        } else if (!confirm) {
            ElMessage.success(link.value ? "Neuer Bestätigungslink erstellt." : data.message);
        }
	} catch (e) {
		console.error(e);
		ElMessage.error("E-Mail konnte nicht angefordert werden.");
	} finally {
		loading.value = false;
	}
}
</script>
