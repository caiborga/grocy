<template>
	<span
		class="magic-burst"
		:class="{ 'magic-burst--flight': flight }"
		aria-hidden="true"
		@animationend.self="$emit('finished')"
	>
		<img v-if="flight" class="magic-fairy" :src="fairyUrl" alt="" />
		<span v-if="dust" class="magic-sparks">
			<span
				v-for="([x, y], index) in particles"
				:key="index"
				class="magic-particle"
				:style="{ '--dust-x': x + 'px', '--dust-y': y + 'px' }"
			/>
		</span>
	</span>
</template>

<script setup>
import fairyUrl from "@/assets/notefairy-flight.svg";

defineProps({ flight: Boolean, dust: { type: Boolean, default: true } });
defineEmits(["finished"]);
const particles = [[-18, -9], [-10, -23], [7, -27], [20, -17], [25, 1], [12, 12], [-13, 9]];
</script>

<style scoped>
.magic-burst,
.magic-particle {
	position: absolute;
}

.magic-burst {
	top: 50%;
	left: 50%;
	z-index: 1;
	pointer-events: none;
	animation: magic-fade 900ms ease-out both;
}

.magic-sparks {
	position: absolute;
	inset: 0;
}

.magic-sparks::before {
	position: absolute;
	top: -17px;
	left: -17px;
	width: 34px;
	height: 34px;
	border: 2px solid #bd873f;
	border-radius: 50%;
	box-shadow: 0 0 9px #f4cd8a;
	content: "";
}

.magic-particle {
	top: 0;
	left: 0;
	width: 12px;
	height: 12px;
	margin: -6px;
	background: #b27b32;
	clip-path: polygon(50% 0, 62% 38%, 100% 50%, 62% 62%, 50% 100%, 38% 62%, 0 50%, 38% 38%);
	animation: magic-scatter 900ms ease-out both;
}

.magic-particle:nth-child(even) {
	background: #a17096;
	scale: 0.65;
}

.magic-fairy {
	position: absolute;
	/* Place the wand tip at the center of the checkbox. */
	top: -1px;
	left: -9px;
	width: 60px;
	max-width: none;
	animation: fairy-arrival 620ms ease-out both;
}

.magic-burst--flight .magic-sparks {
	animation: magic-reveal 65ms linear 220ms both;
}

.magic-burst--flight .magic-particle {
	animation-duration: 680ms;
	animation-delay: 220ms;
}

@keyframes fairy-arrival {
	0% { opacity: 0; transform: translate(46px, 3px) scale(0.82); }
	14% { opacity: 1; }
	36%, 51% { opacity: 1; transform: translate(0, 0); }
	100% { opacity: 0; transform: translate(9px, -9px) scale(0.88); }
}

@keyframes magic-reveal {
	from { opacity: 0; }
	to { opacity: 1; }
}

@keyframes magic-fade {
	0%, 28% { opacity: 1; }
	100% { opacity: 0; }
}

@keyframes magic-scatter {
	from { transform: scale(0.55); }
	to { transform: translate(var(--dust-x), var(--dust-y)) scale(0.75); }
}

@media (prefers-reduced-motion: reduce) {
	.magic-fairy {
		display: none;
	}

	.magic-burst--flight .magic-sparks {
		animation: none;
	}

	.magic-particle {
		animation: none;
		transform: translate(var(--dust-x), var(--dust-y)) scale(0.75);
	}
}
</style>
