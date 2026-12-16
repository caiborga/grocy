<template>
	<div class="app-shell" :class="{ 'app-shell--authed': showNav, 'app-shell--panels': panelPage }">
		<header v-if="showNav" class="app-topbar">
			<div class="app-topbar-inner">
				<div class="topbar-left">
					<RouterLink to="/lists" class="brand-link" aria-label="ListFairy">
						<BrandMark class="brand-logo" />
					</RouterLink>

					<div class="context-rail" aria-hidden="true" />

					<div class="household-context">
						<div class="context-top">
							<span class="context-label">Haushalt</span>
							<span
								v-if="roleLabel"
								class="role-tag"
								:class="roleTone"
								:title="`Deine Rolle: ${roleLabel}`"
							>
								<el-icon :size="11">
									<component :is="roleIcon" />
								</el-icon>
								{{ roleLabel }}
							</span>
							<RouterLink
								v-else-if="!activeHousehold"
								to="/households"
								class="role-tag role-tag--action"
							>
								Auswählen
							</RouterLink>
						</div>

						<RouterLink
							to="/households"
							class="household-name"
							:title="
								activeHousehold?.name
									? 'Haushalt wechseln'
									: 'Haushalt auswählen'
							"
						>
							{{
								activeHousehold?.name ?? "Noch keiner gewählt"
							}}
						</RouterLink>
					</div>
				</div>

				<nav class="desktop-nav" aria-label="Hauptnavigation">
					<button
						v-if="activeHousehold"
						type="button"
						class="activity-btn"
						:title="activityLabel" :aria-label="activityLabel"
						@click="openActivity"
					>
						<el-icon :size="18">
							<Bell />
						</el-icon>
						<span
							v-if="hasUnread"
							class="activity-dot"
							aria-hidden="true"
						/>
					</button>

					<div class="nav-pills">
						<RouterLink
							v-for="item in navItems"
							:key="item.to"
							:to="item.to"
							class="nav-pill"
							:class="{ 'nav-pill--active': isActive(item.to) }"
						>
							{{ item.label }}
						</RouterLink>
					</div>

					<div v-if="me?.name" class="user-block" :title="me?.email">
						<span class="user-name">{{ me.name }}</span>
					</div>

					<RouterLink to="/settings" class="activity-btn" aria-label="Einstellungen, Impressum und Datenschutz" title="Einstellungen, Impressum und Datenschutz">
                        <el-icon :size="19"><Setting /></el-icon>
                    </RouterLink>

                    <RouterLink
                        v-if="me?.platformAdmin"
						to="/admin/stats"
						class="nav-pill"
					>
						Statistik
					</RouterLink>

					<button class="logout-btn" type="button" @click="logout">
						Abmelden
					</button>
				</nav>

				<button
					v-if="activeHousehold"
					type="button"
					class="activity-btn activity-btn--mobile-top"
					:title="activityLabel" :aria-label="activityLabel"
					@click="openActivity"
				>
					<el-icon :size="18">
						<Bell />
					</el-icon>
					<span
						v-if="hasUnread"
						class="activity-dot"
						aria-hidden="true"
					/>
				</button>
			</div>
		</header>

		<main
			class="app-main"
			:style="magicStyle"
			:class="{
				'app-main--nav': showNav,
				'app-main--magic': showMagicBackground
			}"
		>
			<div v-if="showMagicBackground" class="magic-background-stars" aria-hidden="true">
				<span
					v-for="(star, index) in backgroundStars"
					:key="index"
					:style="star"
				/>
			</div>
			<!-- Keep pending writes, undo actions and filters scoped to their original list. -->
			<RouterView :key="route.path.startsWith('/lists/') ? route.path : undefined" />
			<LegalFooter v-if="!showNav && !route.meta.hasLegalFooter" class="shell-footer" />
		</main>

		<nav
			v-if="showNav"
			class="mobile-nav"
			:class="{ 'labels-hidden': labelsHidden }"
			aria-label="Mobile Navigation"
		>
			<div class="mobile-nav-inner">
				<RouterLink
					v-for="item in navItemsMobile"
					:key="item.to"
					:to="item.to"
					class="mobile-link"
					:aria-label="item.to === '/settings' ? 'Konto, Einstellungen, Impressum und Datenschutz' : item.label"
					:aria-current="isActive(item.to) ? 'page' : undefined"
					:class="{ 'mobile-link--active': isActive(item.to) }"
				>
					<el-icon :size="22">
						<component :is="item.icon" />
					</el-icon>
					<span class="mobile-label">{{ item.label }}</span>
				</RouterLink>

				<button
					type="button"
					class="mobile-link mobile-link--danger"
					aria-label="Abmelden"
					@click="logout"
				>
					<el-icon :size="22">
						<SwitchButton />
					</el-icon>
					<span class="mobile-label">Abmelden</span>
				</button>
				<button type="button" class="label-toggle" :title="labelAction" :aria-label="labelAction"
					@click="labelsHidden = !labelsHidden">
					<el-icon :size="18"><ArrowUp v-if="labelsHidden" /><ArrowDown v-else /></el-icon>
				</button>
			</div>
		</nav>

		<div
			v-if="activityOpen"
			class="activity-backdrop"
			@click="closeActivity"
		/>

		<aside
			v-if="activityOpen"
			class="activity-panel"
			role="dialog"
			aria-modal="true"
			aria-labelledby="activity-title"
		>
			<header class="activity-header">
				<div>
					<h2 id="activity-title" class="activity-title">
						Änderungen
					</h2>
					<p class="activity-subtitle">
						Was andere Haushaltsmitglieder geändert haben
					</p>
				</div>
				<button
					type="button"
					class="activity-close"
					aria-label="Schließen"
					@click="closeActivity"
				>
					<el-icon :size="18">
						<Close />
					</el-icon>
				</button>
			</header>

			<div class="activity-body">
				<p v-if="activityLoading" class="activity-empty">
					Lade Änderungen…
				</p>
				<p v-else-if="events.length === 0" class="activity-empty">
					Keine Änderungen anderer Mitglieder in den letzten 7 Tagen.
				</p>
				<ul v-else class="activity-list">
					<li
						v-for="event in groupedEvents"
						:key="event.id"
						class="activity-item"
					>
						<p v-if="event.dayLabel" class="activity-day">{{ event.dayLabel }}</p>
						<button
							type="button"
							class="activity-item-btn"
							:class="{ 'activity-item-btn--unread': event.unread }"
							@click="goToList(event.listId)"
						>
							<span class="activity-item-text">
								<span v-if="event.unread" class="activity-new">Neu · </span>
								{{ formatEvent(event) }}
							</span>
							<span class="activity-item-meta">
								<span>{{ event.listTitle }}</span>
								<span aria-hidden="true">·</span>
								<span>{{ formatRelative(event.createdAt) }}</span>
							</span>
						</button>
					</li>
				</ul>
				<button v-if="hasMore && !activityLoading" class="activity-more" :disabled="loadingMore" @click="loadOlder">
					{{ loadingMore ? 'Lade ältere Änderungen…' : 'Ältere Änderungen laden' }}
				</button>
			</div>
		</aside>
		<MagicCursorTrail v-if="showNav && userStore.magicModeEnabled && userStore.me?.magicCursorTrail !== false" />
	</div>
</template>

<script setup>
import LegalFooter from "@/components/LegalFooter.vue";
import BrandMark from "@/components/BrandMark.vue";
import MagicCursorTrail from "@/components/MagicCursorTrail.vue";
import { computed, ref, watch, onMounted, onBeforeUnmount } from "vue";
import { useRoute, useRouter } from "vue-router";
import { storeToRefs } from "pinia";
import { ElMessage } from "element-plus";
import {
	Bell,
	Close,
	StarFilled,
	EditPen,
	View
} from "@element-plus/icons-vue";

import { compactHeader } from "@/composables/listFocus";
import { useHouseholdStore } from "@/stores/householdStore";
import { useUserStore } from "@/stores/userStore";
import { useActivityStore } from "@/stores/activityStore";
import { ACCESS_TOKEN_KEY } from "@/constants/auth";
import { authService } from "@/services/authService";
import { Role } from "@/models/Role";

const route = useRoute();
const panelPage = computed(() => route.name === 'recipes' || route.name === 'households' || route.path === '/lists' || route.path.startsWith('/lists/'));
const router = useRouter();

const userStore = useUserStore();
const householdStore = useHouseholdStore();
const activityStore = useActivityStore();

const { me, role } = storeToRefs(userStore);
const { activeHousehold } = storeToRefs(householdStore);
const { unreadCount, events, loading: activityLoading, hasUnread, hasMore, loadingMore } =
	storeToRefs(activityStore);

const activityLabel = computed(() => {
	const name = activeHousehold.value?.name ?? "Haushalt";
	return `Änderungen in ${name}${hasUnread.value ? ` (${unreadCount.value} neu)` : ""}`;
});
const activityOpen = ref(false);
watch(activityOpen, open => { activityStore.panelOpen = open; }, { flush: 'sync' });

let activityRefreshTimer;
function refreshActivityBadge() {
	if (showNav.value && document.visibilityState === 'visible') {
		void activityStore.refreshUnread();
	}
}
onMounted(() => {
	activityRefreshTimer = setInterval(refreshActivityBadge, 30000);
	document.addEventListener('visibilitychange', refreshActivityBadge);
	window.addEventListener('focus', refreshActivityBadge);
});
onBeforeUnmount(() => {
	activityStore.panelOpen = false;
	clearInterval(activityRefreshTimer);
	document.removeEventListener('visibilitychange', refreshActivityBadge);
	window.removeEventListener('focus', refreshActivityBadge);
});

const groupedEvents = computed(() => {
	const groups = [];
	for (const event of events.value) {
		const previous = groups[groups.length - 1];
		const date = new Date(event.createdAt).toLocaleDateString('de-DE');
		if (previous && event.type.startsWith('ITEM_') && previous.type === event.type
			&& previous.actorId === event.actorId && previous.listId === event.listId
			&& event.itemId && !previous.itemIds.includes(event.itemId)
			&& previous.unread === event.unread && previous.date === date
			&& new Date(previous.lastAt) - new Date(event.createdAt) <= 5 * 60 * 1000) {
			previous.count++;
			previous.itemIds.push(event.itemId);
			previous.lastAt = event.createdAt;
		} else {
			groups.push({ ...event, count: 1, date, lastAt: event.createdAt, itemIds: [event.itemId] });
		}
	}
	const today = new Date().toLocaleDateString('de-DE');
	const yesterdayDate = new Date();
	yesterdayDate.setDate(yesterdayDate.getDate() - 1);
	const yesterday = yesterdayDate.toLocaleDateString('de-DE');
	return groups.map((event, i) => ({ ...event, dayLabel: i === 0 || groups[i - 1].date !== event.date
		? (event.date === today ? 'Heute' : event.date === yesterday ? 'Gestern' : event.date) : '' }));
});

const showNav = computed(() => !!route.meta.requiresAuth);
const showMagicBackground = computed(
	() => showNav.value && userStore.magicModeEnabled && userStore.me?.magicBackground === true
);
const magicStyle = computed(() => {
	if (!showMagicBackground.value) return {};
	const strength = (userStore.backgroundPreview ?? me.value?.magicBackgroundIntensity ?? 100) / 100;
	// Keep the base color visible at low settings. Only extra stars and arcs start at 70%.
	const detail = Math.max(0, (strength - 0.7) / 0.3);
	const opacity = strength;
	const glow = 0.5 + 0.5 * strength;
	return {
		"--magic-opacity": opacity,
		"--magic-detail": detail,
		"--magic-glow": glow,
		"--magic-halo": opacity * glow
	};
});

// Distribute stars along both edges, including the narrow gutters on phones.
const backgroundStars = Array.from({ length: 48 }, (_, index) => {
	const distance = index % 6 < 2 ? 1 : 3 + (index * 13) % 35;
	const size = 5 + (index * 7) % 15;
	return {
		left: (index % 2 ? 100 - distance : distance) + "%",
		top: (index * 37 % 97) + "%",
		width: size + "px",
		animationDelay: -(index * 1.73) + "s",
		animationDuration: (5 + index % 8) + "s"
	};
});

const navItems = [
	{ label: "Liste", to: "/lists" },
	{ label: "Haushalte", to: "/households" },
	{ label: "Rezepte", to: "/recipes" }
];

const normalLabelsHidden = ref(sessionStorage.getItem("listfairy.hideNavLabels") === "true");
const focusLabelsHidden = ref(sessionStorage.getItem("listfairy.hideFocusLabels") !== "false");
const labelsHidden = computed({
	get: () => isActive("/lists") && compactHeader.value ? focusLabelsHidden.value : normalLabelsHidden.value,
	set: hidden => {
		if (isActive("/lists") && compactHeader.value) focusLabelsHidden.value = hidden;
		else normalLabelsHidden.value = hidden;
	}
});
const labelAction = computed(() => labelsHidden.value ? "Menübeschriftungen einblenden" : "Menübeschriftungen ausblenden");
watch(normalLabelsHidden, hidden => sessionStorage.setItem("listfairy.hideNavLabels", String(hidden)));
watch(focusLabelsHidden, hidden => sessionStorage.setItem("listfairy.hideFocusLabels", String(hidden)));

const navItemsMobile = [
	{ label: "Liste", to: "/lists", icon: "List" },
	{ label: "Haushalte", to: "/households", icon: "House" },
	{ label: "Rezepte", to: "/recipes", icon: "Dish" },
	{ label: "Konto", to: "/settings", icon: "Setting" }
];

const roleLabel = computed(() => {
	if (role.value === Role.OWNER) return "Besitzer";
	if (role.value === Role.EDITOR) return "Bearbeiter";
	if (role.value === Role.VIEWER) return "Betrachter";
	return "";
});

const roleIcon = computed(() => {
	if (role.value === Role.OWNER) return StarFilled;
	if (role.value === Role.EDITOR) return EditPen;
	if (role.value === Role.VIEWER) return View;
	return View;
});

const roleTone = computed(() => {
	if (role.value === Role.OWNER) return "role-tag--owner";
	if (role.value === Role.EDITOR) return "role-tag--editor";
	if (role.value === Role.VIEWER) return "role-tag--viewer";
	return "";
});

watch(
	() => [showNav.value, activeHousehold.value?.id],
	([authed, householdId]) => {
		if (authed && householdId) {
			activityStore.loadFeed(householdId).catch(() => ElMessage.error('Änderungen konnten nicht geladen werden.'));
		} else if (!householdId) {
			activityStore.reset();
		}
	},
	{ immediate: true }
);

function isActive(to) {
	return route.path === to || route.path.startsWith(to + "/");
}

async function openActivity() {
	activityOpen.value = true;
	try {
		if (activeHousehold.value?.id) {
			await activityStore.loadFeed(activeHousehold.value.id);
		}
		if (activityOpen.value) await activityStore.markRead();
	} catch {
		ElMessage.error('Änderungen konnten nicht geladen oder als gelesen markiert werden.');
	}
}

async function loadOlder() {
	try { await activityStore.loadMore(); }
	catch { ElMessage.error('Ältere Änderungen konnten nicht geladen oder als gelesen markiert werden.'); }
}

function closeActivity() {
	activityOpen.value = false;
}

function goToList(listId) {
	closeActivity();
	router.push(`/lists/${listId}`);
}

function formatEvent(event) {
	const name = event.actorName || "Jemand";
	const item = event.itemTitle ? `„${event.itemTitle}“` : null;
	if (event.count > 1) {
		const actions = { ITEM_ADDED: 'hinzugefügt', ITEM_CHECKED: 'abgehakt', ITEM_UNCHECKED: 'wieder geöffnet', ITEM_UPDATED: 'geändert', ITEM_DELETED: 'gelöscht' };
		return `${name} hat ${event.count} Artikel ${actions[event.type]}`;
	}

	switch (event.type) {
		case "ITEM_ADDED":
			return `${name} hat ${item ?? "einen Eintrag"} hinzugefügt`;
		case "ITEM_CHECKED":
			return `${name} hat ${item ?? "einen Eintrag"} abgehakt`;
		case "ITEM_UNCHECKED":
			return `${name} hat ${item ?? "einen Eintrag"} wieder geöffnet`;
		case "ITEM_UPDATED":
			return `${name} hat ${item ?? "einen Eintrag"} geändert`;
		case "ITEM_DELETED":
			return `${name} hat ${item ?? "einen Eintrag"} gelöscht`;
		case "CHECKED_CLEARED": {
			const count = event.metaCount ?? 0;
			return `${name} hat ${count} abgehakte Einträge entfernt`;
		}
		case "RECIPE_ADDED_TO_LIST": {
			const recipe = event.metaText ? `„${event.metaText}“` : "ein Rezept";
			const count = event.metaCount;
			const suffix =
				count != null ? ` (${count} Zutaten)` : "";
			return `${name} hat ${recipe} zur Liste hinzugefügt${suffix}`;
		}
		default:
			return `${name} hat etwas geändert`;
	}
}

function formatRelative(iso) {
	const date = new Date(iso);
	if (Number.isNaN(date.getTime())) return "";

	const diffSec = Math.round((date.getTime() - Date.now()) / 1000);
	const abs = Math.abs(diffSec);
	const rtf = new Intl.RelativeTimeFormat("de", { numeric: "auto" });

	if (abs < 60) return rtf.format(diffSec, "second");
	const diffMin = Math.round(diffSec / 60);
	if (Math.abs(diffMin) < 60) return rtf.format(diffMin, "minute");
	const diffHour = Math.round(diffMin / 60);
	if (Math.abs(diffHour) < 24) return rtf.format(diffHour, "hour");
	const diffDay = Math.round(diffHour / 24);
	if (Math.abs(diffDay) < 7) return rtf.format(diffDay, "day");
	return date.toLocaleDateString("de-DE", {
		day: "numeric",
		month: "short"
	});
}

async function logout() {
	try {
		await authService.logout();
	} catch {
		// Client-Logout auch bei bereits ungültiger Sitzung
	} finally {
		localStorage.removeItem(ACCESS_TOKEN_KEY);
		activityStore.reset();
		router.push("/login");
		ElMessage.success("Bis bald!");
	}
}
</script>

<style scoped>
.activity-day { margin: 16px 10px 6px; font-size: .8rem; font-weight: 600; color: #675e69; }
.activity-item-btn--unread { background: #f4ebf0; }
.activity-new { color: #704660; }
.activity-more { display: block; margin: 16px auto; padding: 10px 16px; border: 0; border-radius: .75rem; background: #f1ebef; color: #583149; cursor: pointer; }
.activity-more:disabled { opacity: .6; cursor: wait; }
.shell-footer {
	margin-top: 0;
	padding: 14px 12px max(16px, env(safe-area-inset-bottom));
}

.app-shell {
	min-height: 100vh;
}

/* Reserve the actual header and navigation heights for the panels. */
.app-shell--panels {
	display: grid;
	grid-template-rows: auto minmax(0, 1fr) auto;
	grid-template-columns: minmax(0, 1fr);
	height: 100dvh;
	min-height: 0;
}

.app-shell--panels .app-main {
	min-height: 0;
	padding-bottom: 0;
}

.app-shell--panels .mobile-nav {
	position: static;
	margin: 0 8px max(0.75rem, env(safe-area-inset-bottom));
}


.app-shell--authed {
	background:
		radial-gradient(
			ellipse 70% 45% at 0% -5%,
			rgba(112, 70, 96, 0.09),
			transparent 55%
		),
		radial-gradient(
			ellipse 50% 35% at 100% 0%,
			rgba(161, 122, 145, 0.1),
			transparent 50%
		),
		#f7f3ef;
}

.app-topbar {
	position: sticky;
	top: 0;
	z-index: 40;
	border-bottom: 1px solid rgba(38, 33, 42, 0.06);
	background: rgba(255, 255, 255, 0.82);
	backdrop-filter: blur(12px);
	-webkit-backdrop-filter: blur(12px);
}

.app-topbar-inner {
	display: flex;
	align-items: center;
	justify-content: space-between;
	gap: 16px;
	width: min(1120px, calc(100% - 32px));
	margin: 0 auto;
	padding: 12px 0;
}

.topbar-left {
	display: flex;
	min-width: 0;
	align-items: center;
	gap: 14px;
}

.brand-link {
	display: inline-flex;
	flex-shrink: 0;
	align-items: center;
	text-decoration: none;
}

.brand-logo {
	font-size: 1.25rem;
}

.context-rail {
	width: 1px;
	height: 32px;
	flex-shrink: 0;
	align-self: center;
	background: linear-gradient(
		to bottom,
		transparent,
		rgba(38, 33, 42, 0.12),
		transparent
	);
}

.household-context {
	display: flex;
	min-width: 0;
	flex-direction: column;
	justify-content: center;
	gap: 3px;
}

.context-top {
	display: flex;
	min-width: 0;
	align-items: center;
	gap: 8px;
}

.context-label {
	flex-shrink: 0;
	font-size: 0.62rem;
	font-weight: 600;
	letter-spacing: 0.06em;
	text-transform: uppercase;
	color: #827783;
	line-height: 1;
}

.role-tag {
	display: inline-flex;
	align-items: center;
	gap: 3px;
	max-width: 100%;
	padding: 1px 6px 1px 4px;
	border-radius: 0.35rem;
	font-size: 0.65rem;
	font-weight: 600;
	letter-spacing: 0.01em;
	line-height: 1.35;
	white-space: nowrap;
}

.role-tag--owner {
	background: #ecfdf5;
	color: #0f766e;
}

.role-tag--editor {
	background: #f4ebf0;
	color: #583149;
}

.role-tag--viewer {
	background: #f1ebef;
	color: #574e58;
}

.role-tag--action {
	background: #f4ebf0;
	color: #583149;
	text-decoration: none;
}

.role-tag--action:hover {
	background: #e9dce4;
}

.household-name {
	max-width: min(52vw, 260px);
	overflow: hidden;
	text-overflow: ellipsis;
	white-space: nowrap;
	font-family: Figtree, ui-sans-serif, system-ui, sans-serif;
	font-size: 1rem;
	font-weight: 700;
	letter-spacing: -0.025em;
	line-height: 1.2;
	color: #26212a;
	text-decoration: none;
	transition: color 0.15s ease;
}

.household-name:hover {
	color: #583149;
}

.user-block {
	display: none;
	max-width: 140px;
	padding-right: 4px;
	border-right: 1px solid rgba(38, 33, 42, 0.08);
}

.user-name {
	display: block;
	overflow: hidden;
	text-overflow: ellipsis;
	white-space: nowrap;
	padding-right: 10px;
	font-size: 0.8rem;
	font-weight: 500;
	color: #675e69;
	text-decoration: none;
}

.activity-btn.router-link-active { color: var(--g-primary); background: var(--g-primary-soft); }

.desktop-nav {
	display: none;
	align-items: center;
	gap: 10px;
}

.nav-pills {
	display: flex;
	align-items: center;
	gap: 4px;
	padding: 4px;
	border-radius: 9999px;
	background: #f1ebef;
}

.nav-pill {
	padding: 8px 14px;
	border-radius: 9999px;
	font-size: 0.875rem;
	font-weight: 600;
	color: #675e69;
	text-decoration: none;
	transition:
		background 0.15s ease,
		color 0.15s ease,
		box-shadow 0.15s ease;
}

.nav-pill:hover {
	color: #26212a;
}

.nav-pill--active {
	background: #fff;
	color: #583149;
	box-shadow: 0 1px 3px rgba(38, 33, 42, 0.08);
}

.activity-btn {
	position: relative;
	display: inline-flex;
	align-items: center;
	justify-content: center;
	width: 38px;
	height: 38px;
	border: none;
	border-radius: 0.75rem;
	background: #f1ebef;
	color: #574e58;
	cursor: pointer;
	transition:
		background 0.15s ease,
		color 0.15s ease;
}

.activity-btn:hover {
	background: #e6dee3;
	color: #26212a;
}

.activity-btn--mobile-top {
	flex-shrink: 0;
}

.activity-dot {
	position: absolute;
	top: 8px;
	right: 8px;
	width: 8px;
	height: 8px;
	border-radius: 9999px;
	background: #dc2626;
	box-shadow: 0 0 0 2px #fff;
}

.logout-btn {
	padding: 8px 12px;
	border: none;
	border-radius: 9999px;
	background: transparent;
	font-size: 0.875rem;
	font-weight: 600;
	color: #675e69;
	cursor: pointer;
	transition:
		background 0.15s ease,
		color 0.15s ease;
}

.logout-btn:hover {
	background: #fef2f2;
	color: #dc2626;
}

.app-main--nav {
	padding-bottom: calc(5.5rem + env(safe-area-inset-bottom));
}

.app-main--magic {
	isolation: isolate;
}

.app-main--magic :deep(.g-page) {
	background: transparent;
}

.app-main--magic::before,
.magic-background-stars {
    opacity: var(--magic-opacity);
	position: fixed;
	inset: 0;
	z-index: -1;
	pointer-events: none;
}

.app-main--magic::before {
	background:
		radial-gradient(ellipse 75% 65% at 0% 19%, #ded3da, transparent),
		radial-gradient(ellipse 70% 66% at 100% 80%, #e5ded6, transparent),
		linear-gradient(145deg, #f1edf0, var(--g-bg));
	content: "";
}

.magic-background-stars {
	overflow: hidden;
}

.magic-background-stars::after {
	opacity: calc(0.3 + 0.7 * var(--magic-detail));
	content: "";
	position: absolute;
	inset: 0;
	background:
		radial-gradient(circle, #faf6f0 0.8px, transparent 1.5px) 0 0 / 47px 59px,
		radial-gradient(circle, #fff 1px, transparent 1.6px) 17px 31px / 83px 97px;
}

.magic-background-stars::before {
	content: "";
	position: absolute;
	inset: -6%;
	opacity: var(--magic-glow);
	background:
		radial-gradient(ellipse 52% 42% at 15% 50%, transparent 58%, rgb(250 246 240 / calc(0.22 * var(--magic-detail))) 59%, transparent 60%),
		radial-gradient(ellipse 48% 58% at 88% 55%, transparent 63%, rgb(233 220 228 / calc(0.2 * var(--magic-detail))) 64%, transparent 65%),
		radial-gradient(ellipse 48% 22% at 10% 62%, #d5c9bf, transparent 85%),
		radial-gradient(ellipse 46% 43% at 96% 21%, #b59dab, transparent 86%),
		radial-gradient(ellipse 48% 38% at 80% 92%, #928e99, transparent 82%),
		radial-gradient(ellipse 40% 60% at 3% 95%, #805e73, transparent 90%),
		linear-gradient(135deg, var(--g-primary-deep), var(--g-primary) 31%, #ad98a3 52%, #846b7b 70%, #514753);
}

@media (max-width: 767px) {
	.app-main--magic :deep(.g-panel) {
		box-shadow: 0 0 12px rgb(112 70 96 / calc(0.24 * var(--magic-halo))), 0 4px 16px #58314912;
	}
}

.magic-background-stars span {
	position: absolute;
	aspect-ratio: 1;
	color: #faf7f3;
	filter: drop-shadow(0 0 4px #f7f3ef80);
	opacity: 0.85;
}

.magic-background-stars span:nth-child(3n + 2)::before,
.magic-background-stars span:nth-child(3n)::before {
	opacity: var(--magic-detail);
}

.magic-background-stars span::before {
	content: "";
	position: absolute;
	inset: 0;
	background: currentColor;
	clip-path: polygon(50% 0, 60% 38%, 100% 50%, 60% 62%, 50% 100%, 40% 62%, 0 50%, 40% 38%);
}

.magic-background-stars span:nth-child(3n) { color: #e5d7ca; }
.magic-background-stars span:nth-child(4n) { color: #fff; }

@media (prefers-reduced-motion: no-preference) {
	.magic-background-stars::before {
		animation: magic-aurora 18s ease-in-out infinite alternate;
	}
	.magic-background-stars span {
		animation-name: magic-twinkle;
		animation-timing-function: ease-in-out;
		animation-iteration-count: infinite;
	}
}

@keyframes magic-aurora {
	from { transform: translate(-2%, 1%) rotate(-1deg); }
	to { transform: translate(2%, -1%) rotate(1deg) scale(1.05); }
}

@keyframes magic-twinkle {
	0%, 100% { opacity: 0; transform: translate(-50%, 12px) scale(0.3); }
	35% { opacity: 1; transform: translate(-50%, 0) scale(1) rotate(45deg); }
	55% { opacity: 0.45; }
	72% { opacity: 0.95; transform: translate(-50%, -10px) scale(0.8) rotate(90deg); }
	92% { opacity: 0; transform: translate(-50%, -22px) scale(0.3) rotate(110deg); }
}

.mobile-nav {
	position: fixed;
	right: 8px;
	bottom: max(0.75rem, env(safe-area-inset-bottom));
	left: 8px;
	z-index: 50;
}

.mobile-nav-inner {
	display: flex;
	align-items: center;
	justify-content: space-around;
	padding: 4px;
	border: 1px solid rgba(38, 33, 42, 0.08);
	border-radius: 1.25rem;
	background: rgba(255, 255, 255, 0.92);
	box-shadow: 0 10px 30px rgba(38, 33, 42, 0.12);
	backdrop-filter: blur(12px);
}

.mobile-link {
	display: flex;
	flex: 1 1 0;
	flex-direction: column;
	min-width: 44px;
	min-height: var(--nav-link-height, 56px);
	justify-content: center;
	align-items: center;
	padding: 0;
	border: none;
	border-radius: 0.9rem;
	background: transparent;
	font-size: 0.68rem;
	font-weight: 600;
	color: #827783;
	text-decoration: none;
	cursor: pointer;
	transition:
		background 0.15s ease,
		color 0.15s ease;
}

.mobile-label {
	line-height: 16px;
	max-height: var(--nav-label-height, 16px);
	opacity: var(--nav-label-opacity, 1);
	overflow: hidden;
	font-size: clamp(9px, 2.8vw, 11px);
}

.label-toggle {
	display: grid;
	place-items: center;
	flex: 0 0 44px;
	height: 44px;
	color: var(--g-primary);
	border-left: 1px solid var(--g-border);
}

.mobile-nav.labels-hidden {
	--nav-label-height: 0px;
	--nav-label-opacity: 0;
	--nav-link-height: 44px;
}

@media (prefers-reduced-motion: no-preference) {
	.mobile-link {
		transition: min-height 160ms ease, background 150ms ease, color 150ms ease;
	}
	.mobile-label {
		transition: max-height 160ms ease, opacity 120ms ease;
	}
}

.mobile-link--active, .mobile-link:focus-visible {
	background: #f4ebf0;
	color: #704660;
}

.mobile-link--danger:hover {
	color: #dc2626;
}

.activity-backdrop {
	position: fixed;
	inset: 0;
	z-index: 60;
	background: rgba(38, 33, 42, 0.28);
}

.activity-panel {
	position: fixed;
	top: 0;
	right: 0;
	z-index: 70;
	display: flex;
	flex-direction: column;
	width: min(100vw, 380px);
	height: 100vh;
	background: #fff;
	box-shadow: -12px 0 40px rgba(38, 33, 42, 0.12);
	animation: activity-slide 0.2s ease;
}

@keyframes activity-slide {
	from {
		transform: translateX(12px);
		opacity: 0.7;
	}
	to {
		transform: translateX(0);
		opacity: 1;
	}
}

.activity-header {
	display: flex;
	align-items: flex-start;
	justify-content: space-between;
	gap: 12px;
	padding: 20px 18px 14px;
	border-bottom: 1px solid rgba(38, 33, 42, 0.06);
}

.activity-title {
	margin: 0;
	font-family: Figtree, ui-sans-serif, system-ui, sans-serif;
	font-size: 1.15rem;
	font-weight: 700;
	letter-spacing: -0.02em;
	color: #26212a;
}

.activity-subtitle {
	margin: 4px 0 0;
	font-size: 0.8rem;
	color: #827783;
}

.activity-close {
	display: inline-flex;
	align-items: center;
	justify-content: center;
	width: 34px;
	height: 34px;
	border: none;
	border-radius: 0.65rem;
	background: #f1ebef;
	color: #675e69;
	cursor: pointer;
}

.activity-close:hover {
	background: #e6dee3;
	color: #26212a;
}

.activity-body {
	flex: 1;
	overflow-y: auto;
	padding: 8px 10px 24px;
}

.activity-empty {
	margin: 24px 10px;
	font-size: 0.9rem;
	color: #827783;
	text-align: center;
}

.activity-list {
	margin: 0;
	padding: 0;
	list-style: none;
}

.activity-item-btn {
	display: flex;
	width: 100%;
	flex-direction: column;
	align-items: flex-start;
	gap: 4px;
	padding: 12px 10px;
	border: none;
	border-radius: 0.85rem;
	background: transparent;
	text-align: left;
	cursor: pointer;
	transition: background 0.15s ease;
}

.activity-item-btn:hover {
	background: #faf7f8;
}

.activity-item-text {
	font-size: 0.9rem;
	font-weight: 600;
	line-height: 1.35;
	color: #26212a;
}

.activity-item-meta {
	display: flex;
	flex-wrap: wrap;
	align-items: center;
	gap: 6px;
	font-size: 0.75rem;
	color: #827783;
}

@media (min-width: 768px) {
	.desktop-nav {
		display: flex;
	}

	.user-block {
		display: block;
	}

	.app-main--nav {
		padding-bottom: 0;
	}

	.mobile-nav {
		display: none;
	}

	.activity-btn--mobile-top {
		display: none;
	}

	.household-name {
		max-width: 260px;
	}
}
</style>
