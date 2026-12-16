<template>
	<div class="g-page">
		<div class="g-page-inner-narrow">
			<section class="g-panel">
				<h1 class="g-page-title">Statistik</h1>
				<p class="g-page-sub mb-4">
					{{ stats?.activeUserDefinition }}
				</p>
				<div v-if="loading" class="g-page-sub">Lade Statistik…</div>
				<div v-else-if="error" class="g-page-sub">{{ error }}</div>
				<dl v-else class="stats-grid">
					<div>
						<dt>Nutzer insgesamt</dt>
						<dd>{{ stats.usersTotal }}</dd>
					</div>
					<div>
						<dt>Neue Nutzer 7 Tage</dt>
						<dd>{{ stats.usersCreatedLast7Days }}</dd>
					</div>
					<div>
						<dt>Neue Nutzer 30 Tage</dt>
						<dd>{{ stats.usersCreatedLast30Days }}</dd>
					</div>
					<div>
						<dt>Aktive Nutzer 7 Tage</dt>
						<dd>{{ stats.usersActiveLast7Days }}</dd>
					</div>
					<div>
						<dt>Aktive Nutzer 30 Tage</dt>
						<dd>{{ stats.usersActiveLast30Days }}</dd>
					</div>
					<div>
						<dt>Haushalte</dt>
						<dd>{{ stats.householdsTotal }}</dd>
					</div>
					<div>
						<dt>Aktive Einladungen</dt>
						<dd>{{ stats.invitesActive }}</dd>
					</div>
					<div>
						<dt>Accountlöschungen</dt>
						<dd>{{ stats.accountDeletionsTotal }}</dd>
					</div>
				</dl>
			</section>
			<section class="g-panel mt-4">
				<h2 class="g-page-title">Rezeptsammlungen</h2>
				<p v-if="bookError" role="alert">{{ bookError }}</p>
				<form class="flex gap-2 my-3" @submit.prevent="createBook">
					<el-input v-model="name" maxlength="120" placeholder="Neue zentrale Sammlung" />
					<el-button native-type="submit" :disabled="busy || !name.trim()">Anlegen</el-button>
				</form>
				<article v-for="book in books" :key="book.id" class="mt-4 border-t pt-3">
					<h3>{{ book.name }}</h3>
					<p class="g-page-sub mb-3">{{ book.count }} Rezepte geladen</p>
					<p v-if="book.local">Lokal sehen alle mit Rezeptzugriff das Kochbuch. Die Freigaben gelten hier nicht.</p>
					<template v-else>
						<p class="g-page-sub mb-3">Nur Konten mit einer hier freigegebenen, bestätigten E-Mail-Adresse erhalten Zugriff.</p>
						<form class="flex gap-2" @submit.prevent="changeAccess(book.id, emails[book.id], true)">
							<el-input v-model.trim="emails[book.id]" type="email" required maxlength="254"
								placeholder="E-Mail-Adresse" aria-label="E-Mail-Adresse" />
							<el-button native-type="submit" type="primary" :disabled="busy || !emails[book.id]">Freigeben</el-button>
						</form>
						<p v-if="!book.emails.length" class="mt-3">Keine Freigaben</p>
						<ul>
							<li v-for="address in book.emails" :key="address" class="flex items-center justify-between gap-2 mt-3">
								<span class="break-all">{{ address }}</span>
								<el-button :disabled="busy" @click="changeAccess(book.id, address, false)">Entziehen</el-button>
							</li>
						</ul>
					</template>
				</article>
			</section>
		</div>
	</div>
</template>

<script setup>
import { onMounted, ref } from "vue";
import api from "@/services/api";

const books = ref([]);
const emails = ref({});
const name = ref("");
const busy = ref(false);
const bookError = ref("");
const endpoint = "/collections/admin";

async function loadBook() {
	try {
		books.value = (await api.get(endpoint)).data;
	} catch {
		books.value = [];
		bookError.value = "Kochbuchdaten konnten nicht geladen werden. Bitte Seite neu laden.";
	}
}

async function save(change) {
	busy.value = true;
	bookError.value = "";
	try {
		await change();
		await loadBook();
	} catch {
		bookError.value = "Änderung konnte nicht gespeichert werden.";
	} finally {
		busy.value = false;
	}
}

function createBook() {
	return save(async () => {
		await api.post("/collections", { name: name.value, central: true });
		name.value = "";
	});
}

function changeAccess(id, email, allow) {
	return save(async () => {
		await api.put(`/collections/${id}/access`, { email, allow });
		emails.value[id] = "";
	});
}

onMounted(loadBook);

const loading = ref(true);
const error = ref("");
const stats = ref(null);

onMounted(async () => {
	try {
		const res = await api.get("/admin/stats");
		stats.value = res.data;
	} catch (e) {
		error.value = "Statistik nicht verfügbar.";
	} finally {
		loading.value = false;
	}
});
</script>

<style scoped>
.stats-grid {
	display: grid;
	grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
	gap: 12px;
	margin: 0;
}

.stats-grid div {
	padding: 14px;
	border-radius: 1rem;
	background: #faf7f8;
}

dt {
	font-size: 0.75rem;
	color: #675e69;
}

dd {
	margin: 6px 0 0;
	font-size: 1.4rem;
	font-weight: 700;
	color: #26212a;
}
</style>
