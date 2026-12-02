<template>
	<Teleport to="body">
		<div v-if="particles.length" class="magic-cursor-trail" aria-hidden="true">
			<span
				v-for="particle in particles"
				:key="particle.id"
				class="trail-particle"
				:class="{ 'trail-particle--gold': particle.id % 3 !== 0 }"
				:style="{ left: particle.x + 'px', top: particle.y + 'px' }"
				@animationend="particles = particles.filter((entry) => entry.id !== particle.id)"
			/>
		</div>
	</Teleport>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from "vue";

const particles = ref([]);
const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
let lastParticle;
let nextId = 0;

function trackPointer(event) {
	if (event.pointerType !== "mouse" || reducedMotion.matches) return;

	const { clientX: x, clientY: y, timeStamp } = event;
	if (lastParticle && (
		timeStamp - lastParticle.timeStamp < 36 ||
		Math.hypot(x - lastParticle.x, y - lastParticle.y) < 7
	)) return;

	lastParticle = { x, y, timeStamp };
	particles.value = [...particles.value.slice(-14), { id: ++nextId, x, y }];
}

function clearTrail() {
	lastParticle = undefined;
	particles.value = [];
}

onMounted(() => {
	window.addEventListener("pointermove", trackPointer, { passive: true });
	window.addEventListener("blur", clearTrail);
	reducedMotion.addEventListener("change", clearTrail);
});

onBeforeUnmount(() => {
	window.removeEventListener("pointermove", trackPointer);
	window.removeEventListener("blur", clearTrail);
	reducedMotion.removeEventListener("change", clearTrail);
});
</script>

<style scoped>
.magic-cursor-trail {
	position: fixed;
	inset: 0;
	z-index: 2100;
	overflow: hidden;
	pointer-events: none;
}

.trail-particle {
	position: absolute;
	width: 5px;
	height: 5px;
	border-radius: 50%;
	background: #a17096;
	animation: trail-fade 420ms ease-out both;
}

.trail-particle--gold {
	background: #bb8645;
	box-shadow: 0 0 4px #f4cd8a;
}

@keyframes trail-fade {
	from {
		opacity: 0.8;
		transform: translate(-50%, -50%);
	}
	to {
		opacity: 0;
		transform: translate(-50%, 3px) scale(0.35);
	}
}

@media (prefers-reduced-motion: reduce) {
	.magic-cursor-trail {
		display: none;
	}
}
</style>
