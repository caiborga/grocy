<template>
	<span class="brand-mark" aria-hidden="true">
		<img src="/notefairy-mark.svg" alt="" width="32" height="32" />
		<span>NoteFairy</span>
	</span>
</template>

<style scoped>
.brand-mark {
	display: inline-flex;
	align-items: center;
	gap: 0.45em;
	color: var(--g-primary-deep);
	font-weight: 700;
	letter-spacing: -0.045em;
	line-height: 1;
}

.brand-mark img {
	flex-shrink: 0;
	width: 1.6em;
	height: 1.6em;
}
</style>
