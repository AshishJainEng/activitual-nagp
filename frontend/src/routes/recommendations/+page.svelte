<script>
	import { onMount } from 'svelte';
	import { goto } from '$app/navigation';
	import { api } from '$lib/api/client.js';
	import { authStore } from '$lib/stores/auth.svelte.js';
	import { appStore } from '$lib/stores/app.svelte.js';

	onMount(async () => {
		if (!authStore.isAuthenticated) return goto('/login');
		appStore.recommendations = await api.getRecommendations();
	});
</script>

<h1>Personalized Recommendations</h1>

<recommendation-banner
	window={appStore.recommendations.recommendedTimeWindow}
	tip={appStore.recommendations.timingSuggestion}
></recommendation-banner>

<div class="rec-card">
	<h3>Timing Suggestion</h3>
	<p>{appStore.recommendations.timingSuggestion}</p>

	<h3>Frequency Suggestion</h3>
	<p>{appStore.recommendations.frequencySuggestion}</p>

	<h3>Focus Habit</h3>
	<p>{appStore.recommendations.focusHabit}</p>
</div>

<style>
	.rec-card { background: #fff; padding: 22px; border-radius: 10px; border: 1px solid #e2e8f0; margin-top: 16px; }
	h3 { margin: 14px 0 4px; color: #1e293b; }
	p { margin: 0 0 10px; color: #475569; }
</style>