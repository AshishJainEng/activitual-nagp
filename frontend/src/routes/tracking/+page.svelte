<script>
	import { onMount } from 'svelte';
	import { goto } from '$app/navigation';
	import { api } from '$lib/api/client.js';
	import { authStore } from '$lib/stores/auth.svelte.js';
	import { appStore } from '$lib/stores/app.svelte.js';

	let selectedHabitId = $state('');
	let status = $state('COMPLETED');
	let notes = $state('');
	let message = $state('');
	let error = $state('');

	onMount(async () => {
		if (!authStore.isAuthenticated) return goto('/login');
		const [habits, logs] = await Promise.all([api.getActivities(), api.getLogs()]);
		appStore.habits = habits;
		appStore.logs = logs;
		if (habits.length > 0) selectedHabitId = habits[0].id;
	});

	async function submitLog(e) {
		e.preventDefault();
		error = '';
		message = '';
		try {
			const habit = appStore.habits.find((h) => String(h.id) === String(selectedHabitId));
			await api.logStatus({
				habitId: Number(selectedHabitId),
				habitTitle: habit ? habit.title : 'Habit',
				status,
				notes
			});
			notes = '';
			message = 'Activity logged and EventBridge analytics triggered!';
			appStore.logs = await api.getLogs();
		} catch (err) {
			error = err.message;
		}
	}
</script>

<h1>Daily Activity Tracking</h1>
{#if message}<p class="ok">{message}</p>{/if}
{#if error}<p class="error">{error}</p>{/if}

<form class="track-form" onsubmit={submitLog}>
	<select bind:value={selectedHabitId} required>
		{#each appStore.habits as habit}
			<option value={habit.id}>{habit.title}</option>
		{/each}
	</select>

	<select bind:value={status}>
		<option value="COMPLETED">COMPLETED</option>
		<option value="DONE">DONE</option>
		<option value="MISSED">MISSED</option>
	</select>

	<input type="text" bind:value={notes} placeholder="Session notes (optional)" />
	<button type="submit" disabled={!selectedHabitId}>Record Status</button>
</form>

<h3>Recent Logs</h3>
<div class="logs">
	{#each appStore.logs as log}
		<div class="log-row">
			<span><strong>{log.habitTitle || `Habit #${log.habitId}`}</strong></span>
			<span class="status {log.status.toLowerCase()}">{log.status}</span>
			<span>{new Date(log.loggedAt).toLocaleString()}</span>
		</div>
	{/each}
</div>

<style>
	.track-form { display: flex; flex-wrap: wrap; gap: 10px; background: #fff; padding: 16px; border-radius: 10px; border: 1px solid #e2e8f0; margin-bottom: 20px; }
	select, input { padding: 8px 10px; border: 1px solid #cbd5e1; border-radius: 6px; }
	button { padding: 8px 16px; border-radius: 6px; border: none; background: #16a34a; color: #fff; font-weight: 600; cursor: pointer; }
	.logs { display: flex; flex-direction: column; gap: 8px; }
	.log-row { display: flex; justify-content: space-between; background: #fff; padding: 12px 16px; border-radius: 8px; border: 1px solid #e2e8f0; }
	.status.completed, .status.done { color: #15803d; font-weight: 700; }
	.status.missed { color: #dc2626; font-weight: 700; }
	.ok { color: #15803d; font-weight: 600; }
	.error { color: #b91c1c; }
</style>