<template>
	<div class="auth-shell">
		<div class="auth-frame">
			<RouterLink to="/" class="auth-brand" aria-label="ListFairy Startseite">
				<BrandMark class="auth-logo" />
			</RouterLink>

			<div class="auth-panel">
				<header v-if="title || subtitle" class="auth-header">
					<h1 v-if="title" class="auth-title">{{ title }}</h1>
					<p v-if="subtitle" class="auth-subtitle">{{ subtitle }}</p>
				</header>

				<slot />
			</div>

			<p v-if="footerHint" class="auth-hint">{{ footerHint }}</p>
			<LegalFooter />
		</div>
	</div>
</template>

<script setup>
import BrandMark from "@/components/BrandMark.vue";
import LegalFooter from "@/components/LegalFooter.vue";

defineProps({
	title: { type: String, default: "" },
	subtitle: { type: String, default: "" },
	footerHint: { type: String, default: "" }
});
</script>

<style scoped>
.auth-shell {
	position: relative;
	display: flex;
	min-height: 100vh;
	align-items: center;
	justify-content: center;
	overflow: hidden;
	padding: 24px 16px;
	background: linear-gradient(155deg, var(--g-primary-soft), var(--g-bg) 65%);
}

.auth-frame {
	position: relative;
	z-index: 1;
	width: min(100%, 420px);
}

.auth-brand {
	display: inline-flex;
	align-items: center;
	gap: 10px;
	margin-bottom: 20px;
	text-decoration: none;
	transition: opacity 0.2s ease;
}

.auth-brand:hover {
	opacity: 0.85;
}

.auth-logo {
	font-size: 1.25rem;
}

.auth-panel {
	padding: 28px 24px;
	border-radius: 1rem;
	border: 1px solid rgba(38, 33, 42, 0.08);
	background: #ffffff;
	box-shadow: 0 16px 40px rgba(112, 70, 96, 0.1);
}

.auth-header {
	margin-bottom: 22px;
	text-align: center;
}

.auth-title {
	margin: 0;
	font-family: Figtree, ui-sans-serif, system-ui, sans-serif;
	font-size: 1.65rem;
	font-weight: 700;
	letter-spacing: -0.02em;
	line-height: 1.3;
	color: #26212a;
}

.auth-subtitle {
	margin: 8px 0 0;
	font-size: 0.95rem;
	line-height: 1.5;
	color: #675e69;
}

.auth-hint {
	margin: 16px 0 0;
	text-align: center;
	font-size: 0.8rem;
	color: #827783;
}

</style>
