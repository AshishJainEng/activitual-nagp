<script>
	import { onMount } from 'svelte';
	import { goto } from '$app/navigation';
	import { api } from '$lib/api/client.js';
	import { authStore } from '$lib/stores/auth.svelte.js';
	import { appStore } from '$lib/stores/app.svelte.js';

	let error = $state('');

	onMount(async () => {
		if (!authStore.isAuthenticated) return goto('/login');
		try {
			const [habits, analytics, recommendations] = await Promise.all([
				api.getActivities(),
				api.getAnalytics(),
				api.getRecommendations()
			]);
			appStore.habits = habits;
			appStore.analytics = analytics;
			appStore.recommendations = recommendations;
		} catch (err) {
			error = err.message;
		}
	});
</script>

<h1>Dashboard</h1>
{#if error}<p class="error">{error}</p>{/if}

<streak-badge days={appStore.analytics.currentStreak} rate={appStore.analytics.consistencyRate}></streak-badge>
<recommendation-banner
	window={appStore.recommendations.recommendedTimeWindow}
	tip={appStore.recommendations.timingSuggestion}
></recommendation-banner>

<div class="grid">
	<div class="card">
		<h3>Active Habits</h3>
		<p class="big">{appStore.habits.length}</p>
		<a href="/activities">Manage Habits &rarr;</a>
	</div>
	<div class="card">
		<h3>Completed Sessions</h3>
		<p class="big">{appStore.analytics.completedCount}</p>
		<a href="/tracking">Log Progress &rarr;</a>
	</div>
	<div class="card">
		<h3>Missed Sessions</h3>
		<p class="big">{appStore.analytics.missedCount}</p>
		<a href="/analytics">View Analytics &rarr;</a>
	</div>
</div>

<style>
	.grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; margin-top: 20px; }
	.card { background: #fff; padding: 20px; border-radius: 10px; border: 1px solid #e2e8f0; }
	.big { font-size: 2rem; font-weight: 700; margin: 8px 0; color: #1e293b; }
	.error { color: #b91c1c; }
</style>