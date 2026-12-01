<script>
	import { onMount } from 'svelte';
	import { goto } from '$app/navigation';
	import { api } from '$lib/api/client.js';
	import { authStore } from '$lib/stores/auth.svelte.js';
	import { appStore } from '$lib/stores/app.svelte.js';

	let title = $state('');
	let frequency = $state('DAILY');
	let category = $state('LEARNING');
	let notes = $state('');
	let editingId = $state(null);
	let error = $state('');

	onMount(async () => {
		if (!authStore.isAuthenticated) return goto('/login');
		await loadHabits();
	});

	async function loadHabits() {
		try {
			appStore.habits = await api.getActivities();
		} catch (err) {
			error = err.message;
		}
	}

	async function saveHabit(e) {
		e.preventDefault();
		error = '';
		try {
			const payload = { title, frequency, category, notes };
			if (editingId) {
				await api.updateActivity(editingId, payload);
			} else {
				await api.createActivity(payload);
			}
			resetForm();
			await loadHabits();
		} catch (err) {
			error = err.message;
		}
	}

	function startEdit(habit) {
		editingId = habit.id;
		title = habit.title;
		frequency = habit.frequency;
		category = habit.category;
		notes = habit.notes || '';
	}

	async function removeHabit(id) {
		await api.deleteActivity(id);
		await loadHabits();
	}

	function resetForm() {
		editingId = null;
		title = '';
		frequency = 'DAILY';
		category = 'LEARNING';
		notes = '';
	}
</script>

<h1>My Habits</h1>
{#if error}<p class="error">{error}</p>{/if}

<form class="habit-form" onsubmit={saveHabit}>
	<input type="text" bind:value={title} placeholder="Habit title (e.g., Morning Reading)" required />
	<select bind:value={frequency}>
		<option value="DAILY">DAILY</option>
		<option value="WEEKLY">WEEKLY</option>
	</select>
	<select bind:value={category}>
		<option value="LEARNING">LEARNING</option>
		<option value="FITNESS">FITNESS</option>
		<option value="MINDFULNESS">MINDFULNESS</option>
		<option value="HEALTH">HEALTH</option>
	</select>
	<input type="text" bind:value={notes} placeholder="Notes (optional)" />
	<button type="submit">{editingId ? 'Update Habit' : 'Add Habit'}</button>
	{#if editingId}<button type="button" onclick={resetForm}>Cancel</button>{/if}
</form>

<div class="list">
	{#each appStore.habits as habit}
		<div class="habit-item">
			<activity-card
				title={habit.title}
				category={habit.category}
				frequency={habit.frequency}
				notes={habit.notes || ''}
			></activity-card>
			<div class="actions">
				<button onclick={() => startEdit(habit)}>Edit</button>
				<button class="danger" onclick={() => removeHabit(habit.id)}>Delete</button>
			</div>
		</div>
	{/each}
</div>

<style>
	.habit-form { display: flex; flex-wrap: wrap; gap: 10px; background: #fff; padding: 16px; border-radius: 10px; border: 1px solid #e2e8f0; margin-bottom: 20px; }
	input, select { padding: 8px 10px; border: 1px solid #cbd5e1; border-radius: 6px; }
	button { padding: 8px 14px; border-radius: 6px; border: none; background: #2563eb; color: #fff; cursor: pointer; }
	button.danger { background: #dc2626; }
	.list { display: flex; flex-direction: column; gap: 10px; }
	.habit-item { display: flex; justify-content: space-between; align-items: center; background: #fff; padding: 14px 18px; border-radius: 10px; border: 1px solid #e2e8f0; }
	.actions { display: flex; gap: 8px; }
	.error { color: #b91c1c; }
</style>