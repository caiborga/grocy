<template>
	<main class="landing">
		<header class="topbar">
			<div class="topbar-inner">
				<a href="#top" class="brand-link" aria-label="NoteFairy">
					<BrandMark class="topbar-logo" />
				</a>

				<nav class="topbar-nav">
					<router-link to="/login" class="topbar-link">
						Einloggen
					</router-link>
					<router-link
						v-if="registrationEnabled"
						to="/register"
						class="topbar-cta"
					>
						Registrieren
					</router-link>
				</nav>
			</div>
		</header>

		<section id="top" class="hero">
			<div class="hero-content">
				<h1>
					Gemeinsam einkaufen. Einfach organisiert.
				</h1>
				<p class="hero-text">
					Teilt Einkaufslisten im Haushalt und übernehmt Zutaten aus euren
					Rezepten direkt auf die Liste.
				</p>
				<div class="hero-actions">
					<router-link
						v-if="registrationEnabled"
						to="/register"
						class="btn-primary"
					>
						Jetzt loslegen
					</router-link>
					<router-link v-else to="/login" class="btn-primary">
						Einloggen
					</router-link>
					<button
						type="button"
						class="btn-ghost"
						@click="scrollToFeatures"
					>
						Features ansehen
					</button>
				</div>
			</div>
			<figure class="hero-comic">
				<img
					:src="comicUrl"
					:class="{ 'is-ready': comicReady }"
					alt="Ein ratloser Einkäufer tauscht seine losen Zettel gegen die NoteFairy-Einkaufsliste und füllt entspannt seinen Wagen."
					width="1440"
					height="960"
					fetchpriority="high"
					decoding="async"
					@load="revealComic"
				/>
			</figure>
		</section>

		<section ref="featuresSection" class="features">
			<div class="section-heading">
				<h2>Alles für den Einkauf im Haushalt.</h2>
				<p>
					Listen teilen, Rollen vergeben, Rezepte in den Einkauf
					übernehmen — ohne Umwege.
				</p>
			</div>

			<div class="feature-grid">
				<article
					v-for="feature in features"
					:key="feature.title"
					class="feature-item"
				>
					<div class="feature-icon">
						<el-icon :size="22">
							<component :is="feature.icon" />
						</el-icon>
					</div>
					<h3>{{ feature.title }}</h3>
					<p>{{ feature.text }}</p>
				</article>
			</div>
		</section>

		<section class="cta">
			<div class="cta-inner">
				<h2>Bereit für einen aufgeräumten Einkauf?</h2>
				<p>
					Öffne NoteFairy, teile Listen mit deinem Haushalt und vergiss
					das Zettelchaos.
				</p>
				<router-link
					v-if="registrationEnabled"
					to="/register"
					class="btn-primary btn-primary--light"
				>
					Jetzt loslegen
				</router-link>
				<router-link
					v-else
					to="/login"
					class="btn-primary btn-primary--light"
				>
					Einloggen
				</router-link>
			</div>
		</section>

		<footer class="landing-footer">
			<LegalFooter />
		</footer>
	</main>
</template>

<script setup lang="ts">
import BrandMark from "@/components/BrandMark.vue";
import comicUrl from "@/assets/notefairy-comic.jpg";
import {
	List,
	User,
	Lock,
	House,
	Message,
	Star,
	Plus,
	Share
} from "@element-plus/icons-vue";
import LegalFooter from "@/components/LegalFooter.vue";
import { onMounted, ref } from "vue";
import { usePublicConfig } from "@/services/publicConfig";

const { registrationEnabled, loadPublicConfig } = usePublicConfig();
onMounted(() => {
	loadPublicConfig();
});

const comicReady = ref(false);

async function revealComic(event: Event) {
	const image = event.currentTarget as HTMLImageElement;
	await image.decode().catch(() => undefined);
	comicReady.value = image.naturalWidth > 0;
}

const featuresSection = ref<HTMLElement | null>(null);

const scrollToFeatures = () => {
	featuresSection.value?.scrollIntoView({
		behavior: "smooth",
		block: "start"
	});
};

const features = [
	{
		icon: List,
		title: "Einkaufslisten verwalten",
		text: "Erstelle und bearbeite Listen genau so, wie du sie im Alltag brauchst."
	},
	{
		icon: Share,
		title: "Gemeinsam einkaufen",
		text: "Listen können von mehreren Personen im Haushalt geöffnet und bearbeitet werden."
	},
	{
		icon: House,
		title: "Haushalte & Rollen",
		text: "Jeder arbeitet im aktiven Haushalt — mit klaren Rechten für Besitzer, Bearbeiter und Betrachter."
	},
	{
		icon: Message,
		title: "Einladungen",
		text: "Lade andere per Link ein, um Listen gemeinsam anzusehen oder zu bearbeiten."
	},
	{
		icon: Plus,
		title: "Rezepte nutzen",
		text: "Lege Rezepte an und übernimm Zutaten direkt in deine Einkaufsliste."
	},
	{
		icon: Star,
		title: "Standardliste",
		text: "Lege eine Standardliste fest und starte schneller mit dem Einkauf."
	},
	{
		icon: Lock,
		title: "Sicherer Login",
		text: "Accounts mit E-Mail-Bestätigung und Passwort-Zurücksetzen."
	},
	{
		icon: User,
		title: "Mehrere Nutzer",
		text: "Organisiere Einkäufe gemeinsam mit allen, die zu deinem Haushalt gehören."
	}
];
</script>

<style scoped>
.landing {
	min-height: 100vh;
	color: #26212a;
	background: #f7f3ef;
}

.topbar {
	position: sticky;
	top: 0;
	z-index: 20;
	border-bottom: 1px solid rgba(38, 33, 42, 0.06);
	background: rgba(255, 255, 255, 0.86);
	backdrop-filter: blur(12px);
}

.topbar-inner {
	display: flex;
	align-items: center;
	justify-content: space-between;
	width: min(1180px, calc(100% - 32px));
	height: 68px;
	margin: 0 auto;
}

.brand-link {
	display: inline-flex;
	align-items: center;
	gap: 10px;
	text-decoration: none;
}

.topbar-logo {
	font-size: 1.25rem;
}

.topbar-nav {
	display: flex;
	align-items: center;
	gap: 18px;
}

.topbar-link {
	color: #574e58;
	font-weight: 600;
	text-decoration: none;
	transition: color 0.2s ease;
}

.topbar-link:hover {
	color: #704660;
}

.topbar-cta {
	padding: 8px 14px;
	border-radius: 0.625rem;
	background: #704660;
	color: #fff;
	font-weight: 600;
	text-decoration: none;
	box-shadow: 0 8px 18px rgba(112, 70, 96, 0.22);
	transition: background 0.2s ease, transform 0.2s ease;
}

.topbar-cta:hover {
	background: #583149;
	transform: translateY(-1px);
}

.hero {
	display: grid;
	grid-template-columns: minmax(0, 1fr) minmax(0, 0.9fr);
	align-items: center;
	gap: clamp(24px, 6vw, 88px);
	width: min(1180px, calc(100% - 32px));
	min-height: min(620px, calc(100svh - 68px));
	margin: 0 auto;
	padding: clamp(48px, 8vw, 112px) 0;
	scroll-margin-top: 68px;
}

.topbar .brand-link {
	position: relative;
	isolation: isolate;
}

.topbar .brand-link::after {
	--fairy-width: clamp(198px, 23vw, 288px);
	position: absolute;
	z-index: -1;
	/* Anchor the wand tip at (92, 49) just below the logo. */
	inset-inline-start: calc(32px - 0.5 * var(--fairy-width));
	inset-block-start: calc(40px - 0.2663 * var(--fairy-width));
	width: var(--fairy-width);
	aspect-ratio: 184 / 124;
	background: url("../assets/notefairy-landing-fairy.svg") center / contain no-repeat;
	opacity: 0.32;
	pointer-events: none;
	content: "";
}

.hero-comic {
	margin: 0;
	overflow: hidden;
	aspect-ratio: 3 / 2;
	border: 1px solid var(--g-border);
	border-radius: 0.875rem;
	background: var(--g-primary-soft);
	box-shadow: 0 16px 40px rgb(38 33 42 / 12%);
}

.hero-comic img {
	display: block;
	width: 100%;
	height: 100%;
	object-fit: contain;
	opacity: 0;
}

.hero-comic img.is-ready {
	opacity: 1;
}

.hero-content h1 {
	margin: 0;
	max-width: 16ch;
	font-family: Figtree, ui-sans-serif, system-ui, sans-serif;
	font-size: clamp(2.4rem, 5.2vw, 4.65rem);
	font-weight: 700;
	letter-spacing: -0.04em;
	line-height: 1.2;
}

.hero-text {
	max-width: 38rem;
	margin: 18px 0 0;
	font-size: 1.1rem;
	line-height: 1.65;
	color: var(--g-muted);
}

.hero-actions {
	display: flex;
	flex-wrap: wrap;
	gap: 12px;
	margin-top: 28px;
}

.btn-primary,
.btn-ghost {
	display: inline-flex;
	align-items: center;
	justify-content: center;
	min-width: 160px;
	padding: 12px 20px;
	border-radius: 0.625rem;
	font-weight: 700;
	text-decoration: none;
	border: none;
	cursor: pointer;
	transition:
		transform 0.2s ease,
		background 0.2s ease,
		box-shadow 0.2s ease;
}

.btn-primary {
	background: var(--g-primary);
	color: #fff;
}

.btn-primary:hover {
	background: var(--g-primary-hover);
}

.btn-primary--light,
.btn-primary--light:hover {
	background: var(--g-surface);
	color: var(--g-primary-deep);
}

.btn-ghost {
	background: transparent;
	color: var(--g-primary-deep);
	border: 1px solid var(--g-border);
}

.btn-ghost:hover {
	background: var(--g-primary-soft);
}

.features {
	width: min(1180px, calc(100% - 32px));
	margin: 0 auto;
	scroll-margin-top: 68px;
	padding: 72px 0 40px;
}

.section-heading {
	max-width: 640px;
	margin: 0 auto 36px;
	text-align: center;
}

.section-heading h2,
.cta h2 {
	margin: 14px 0 0;
	font-family: Figtree, ui-sans-serif, system-ui, sans-serif;
	font-size: clamp(1.8rem, 3.5vw, 2.8rem);
	font-weight: 700;
	letter-spacing: -0.04em;
	line-height: 1.2;
}

.section-heading p,
.cta p {
	margin: 14px auto 0;
	color: #675e69;
	font-size: 1.05rem;
	line-height: 1.65;
}

.feature-grid {
	display: grid;
	grid-template-columns: repeat(4, 1fr);
	gap: 18px;
}

.feature-item {
	padding: 22px 20px;
	border-radius: 1.35rem;
	border: 1px solid rgba(38, 33, 42, 0.06);
	background: rgba(255, 255, 255, 0.8);
	box-shadow: 0 8px 24px rgba(112, 70, 96, 0.05);
	transition:
		transform 0.2s ease,
		box-shadow 0.2s ease;
}

.feature-item:hover {
	transform: translateY(-2px);
	box-shadow: 0 14px 32px rgba(112, 70, 96, 0.1);
}

.feature-icon {
	display: grid;
	place-items: center;
	width: 48px;
	height: 48px;
	margin-bottom: 16px;
	border-radius: 14px;
	color: #704660;
	background: linear-gradient(
		135deg,
		rgba(112, 70, 96, 0.14),
		rgba(195, 169, 186, 0.18)
	);
	border: 1px solid rgba(112, 70, 96, 0.1);
}

.feature-item h3 {
	margin: 0;
	font-family: Figtree, ui-sans-serif, system-ui, sans-serif;
	font-size: 1.1rem;
	letter-spacing: -0.02em;
}

.feature-item p {
	margin: 8px 0 0;
	color: #675e69;
	line-height: 1.55;
	font-size: 0.95rem;
}

.cta {
	width: min(1180px, calc(100% - 32px));
	margin: 24px auto 70px;
}

.cta-inner {
	padding: 56px 24px;
	border-radius: 2rem;
	text-align: center;
	color: #fff;
	background: var(--g-primary-deep);
	box-shadow: 0 22px 55px rgba(112, 70, 96, 0.22);
}

.cta p {
	max-width: 560px;
	color: rgba(255, 255, 255, 0.84);
}

.cta .btn-primary {
	margin-top: 26px;
}

@media (max-width: 1100px) {
	.feature-grid {
		grid-template-columns: repeat(2, 1fr);
	}
}

@media (max-width: 760px) {
	.hero {
		grid-template-columns: 1fr;
		min-height: 0;
		padding-top: 58px;
	}
}

@media (max-width: 640px) {
	.feature-grid {
		grid-template-columns: 1fr;
	}

	.topbar-nav {
		gap: 10px;
	}

	.topbar-link {
		font-size: 0.9rem;
	}
}

.landing-footer {
	padding: 24px 16px 32px;
}
</style>
