<template>
	<main class="landing">
		<header class="topbar">
			<div class="topbar-inner">
				<a href="#top" class="brand-link" aria-label="ListFairy">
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
					Einkäufe planen. To-dos teilen.
				</h1>
				<p class="hero-text">
					Was fehlt im Kühlschrank? Was steht heute an? Mit ListFairy teilt ihr
					Einkaufslisten, Aufgaben und Rezepte im Haushalt. Eure Listen bleiben auf allen
					Geräten auf dem gleichen Stand.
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
						Listen ausprobieren
					</button>
				</div>
			</div>
			<figure class="hero-comic">
				<img
					:src="comicUrl"
					:class="{ 'is-ready': comicReady }"
					alt="Ein geflügeltes ListFairy-Häkchen bündelt die losen Einkaufszettel auf dem Handy. Mit der Liste füllt der Einkäufer seinen Wagen."
					width="1536"
					height="1024"
					fetchpriority="high"
					decoding="async"
					@load="revealComic"
				/>
			</figure>
		</section>

		<section ref="featuresSection" class="features">
			<div class="showcase">
				<div class="showcase-copy">
					<p class="eyebrow">Zum Ausprobieren</p>
					<h2>Samstag wird gegrillt.</h2>
					<p>Was fehlt für den Nudelsalat? Wann müssen die Getränke in den Kühlschrank?
						Wechsle die Liste und hake in der Vorschau ein paar Einträge ab.</p>
					<ul>
						<li><strong>Prioritäten und Termine</strong>
							Markiere Aufgaben mit hoher, normaler oder niedriger Priorität.
							Bei Bedarf ergänzt du Datum und Uhrzeit.</li>
						<li><strong>Gruppen mit gemeinsamer Notiz</strong>
							Ziehe eine Aufgabe am Griff auf eine andere, um beide zu gruppieren.
							Auf dem Handy kannst du den Griff auch antippen. Klappe Gruppen ein oder
							löse sie auf, ohne Aufgaben zu verlieren.</li>
						<li><strong>Listen direkt wechseln</strong>
							Tippe in der App auf den Listennamen. Die Reiter Einkauf und To-dos
							zeigen dir, wie viele Listen es gibt. Bei vielen Listen hilft die Suche.</li>
					</ul>
				</div>
				<LandingPreview />
			</div>

			<div class="section-heading">
				<h2>Was euren Alltag leichter macht</h2>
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
				<h2>Was steht bei euch an?</h2>
				<p>
					Lege eine Liste an und lade die Menschen ein, mit denen du deinen Alltag teilst.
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
import comicUrl from "@/assets/listfairy-comic-story.png";
import LandingPreview from "@/components/LandingPreview.vue";
import { ShoppingCart, House, Bell, MagicStick, Star, Notebook, Connection, User } from "@element-plus/icons-vue";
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
		behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "instant" : "smooth",
		block: "start"
	});
};

const features = [
	{
		icon: ShoppingCart,
		title: "Einkauf mit Details",
		text: "Ergänze Menge, Einheit und Marke. Sortiere die Liste oder zeige nur offene Einträge. Versehentlich gelöscht? Mach es direkt rückgängig."
	},
	{
		icon: Notebook,
		title: "Vom Rezept zum Einkauf",
		text: "Speichere Zutaten und Zubereitungsschritte. Wähle die Personenzahl und übernimm die passenden Mengen in deine Einkaufsliste."
	},
	{
		icon: Connection,
		title: "Gemeinsam live abhaken",
		text: "Sieh, wer gerade dieselbe Liste geöffnet hat. Änderungen erscheinen live und der Fortschrittsbalken zeigt, wie viel schon erledigt ist."
	},
	{
		icon: Bell,
		title: "Änderungen nachlesen",
		text: "Die Glocke zeigt neue Aktivitäten im Haushalt. Sieh nach, wer etwas hinzugefügt oder abgehakt hat, und öffne die Liste direkt von dort."
	},
	{
		icon: House,
		title: "Mehrere Haushalte",
		text: "Halte Familie und WG getrennt. Lade Mitglieder per Link ein und lege fest, wer Listen bearbeiten oder nur ansehen darf."
	},
	{
		icon: Star,
		title: "Deine Standardliste",
		text: "Markiere die wichtigste Liste im Haushalt mit dem Stern. So öffnet sich beim Einstieg gleich der Wocheneinkauf oder eure To-do-Liste."
	},
	{
		icon: MagicStick,
		title: "Magic Mode",
		text: "Lass beim Abhaken eine Fee vorbeifliegen. Feenstaub, Mausspur und Hintergrund lassen sich für dein Konto einzeln ein- und ausschalten."
	},
	{
		icon: User,
		title: "Dein Konto",
		text: "Bestätige deine E-Mail-Adresse und setze bei Bedarf dein Passwort zurück. In den Einstellungen kannst du deine Daten exportieren oder dein Konto löschen."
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
	background: url("../assets/listfairy-landing-fairy.svg") center / contain no-repeat;
	opacity: 0.32;
	pointer-events: none;
	content: "";
}

.hero-comic {
	margin: 0;
	aspect-ratio: 3 / 2;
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

.showcase {
	display: grid;
	grid-template-columns: minmax(0, 1fr) minmax(0, 0.9fr);
	gap: clamp(24px, 6vw, 88px);
	align-items: center;
	background: linear-gradient(120deg, #f3e7ed, #efe6dd);
	border-radius: 2rem;
	padding: clamp(20px, 4vw, 56px);
	margin-bottom: clamp(42px, 6vw, 80px);
}

.eyebrow {
	color: var(--g-primary);
	font-size: 0.8rem;
	font-weight: 700;
	letter-spacing: 0.09em;
	text-transform: uppercase;
}

.showcase-copy ul {
	display: grid;
	gap: 16px;
	margin-top: 24px;
	color: var(--g-muted);
	line-height: 1.55;
}

.showcase-copy strong {
	display: block;
	color: var(--g-primary-deep);
}

.section-heading {
	max-width: 640px;
	margin: 0 auto 36px;
	text-align: center;
}

.showcase h2,
.section-heading h2,
.cta h2 {
	margin: 14px 0 0;
	font-family: Figtree, ui-sans-serif, system-ui, sans-serif;
	font-size: clamp(1.8rem, 3.5vw, 2.8rem);
	font-weight: 700;
	letter-spacing: -0.04em;
	line-height: 1.2;
}

.showcase-copy > h2 + p,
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
	font-weight: 700;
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

@media (max-width: 880px) {
	.showcase {
		grid-template-columns: minmax(0, 1fr);
		gap: 16px;
	}

	.showcase-copy {
		display: contents;
	}

	.showcase-copy ul {
		grid-row: 5;
		margin: 0;
	}

	.showcase h2, .showcase-copy > h2 + p {
		margin: 0;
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
	.hero-actions > * {
		flex: 1 1 130px;
		min-width: 0;
		padding-inline: 8px;
	}

	.topbar-logo {
		font-size: 1.05rem;
	}

	.topbar-cta {
		padding: 9px;
		font-size: 0.875rem;
	}

	.features {
		padding-top: 12px;
	}

	.showcase {
		padding: 16px;
		border-radius: 1.5rem;
	}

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
