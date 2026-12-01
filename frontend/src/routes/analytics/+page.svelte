<script>
	import { onMount } from 'svelte';
	import { goto } from '$app/navigation';
	import { api } from '$lib/api/client.js';
	import { authStore } from '$lib/stores/auth.svelte.js';
	import { appStore } from '$lib/stores/app.svelte.js';

	onMount(async () => {
		if (!authStore.isAuthenticated) return goto('/login');
		appStore.analytics = await api.getAnalytics();
	});
</script>

<h1>Habit Analytics (DynamoDB)</h1>
<streak-badge days={appStore.analytics.currentStreak} rate={appStore.analytics.consistencyRate}></streak-badge>

<analytics-chart
	completed={appStore.analytics.completedCount}
	missed={appStore.analytics.missedCount}
></analytics-chart>

<div class="stats-grid">
	<div class="stat"><span>Current Streak</span><strong>{appStore.analytics.currentStreak} days</strong></div>
	<div class="stat"><span>Longest Streak</span><strong>{appStore.analytics.longestStreak} days</strong></div>
	<div class="stat"><span>Consistency Rate</span><strong>{appStore.analytics.consistencyRate}%</strong></div>
	<div class="stat"><span>Completed / Total</span><strong>{appStore.analytics.completedCount} / {appStore.analytics.totalLogs}</strong></div>
	<div class="stat"><span>Missed Count</span><strong>{appStore.analytics.missedCount} ({appStore.analytics.missedRate}%)</strong></div>
	<div class="stat"><span>Most Missed Habit</span><strong>{appStore.analytics.mostMissedHabit}</strong></div>
</div>

<style>
	.stats-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; margin-top: 20px; }
	.stat { background: #fff; padding: 18px; border-radius: 10px; border: 1px solid #e2e8f0; display: flex; flex-direction: column; gap: 6px; }
	.stat span { color: #64748b; font-size: 0.9rem; }
	.stat strong { font-size: 1.5rem; color: #0f172a; }
</style>