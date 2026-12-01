<script>
	import { onMount } from 'svelte';
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import { api } from '$lib/api/client.js';
	import { authStore, clearAuthSession } from '$lib/stores/auth.svelte.js';
	import '../app.css';

	let { children } = $props();

	onMount(async () => {
		await import('$lib/components/activityual-components.js');
		if (!authStore.isAuthenticated) return;
		try {
			const validation = await api.validateToken();
			if (!validation.valid) clearAuthSession();
		} catch {
			clearAuthSession();
		}
	});

	function handleLogout() {
		clearAuthSession();
		goto('/login');
	}
</script>

<div class="app-shell">
	<header class="navbar">
		<a href="/dashboard" class="brand">Activityual</a>
		{#if authStore.isAuthenticated}
			<nav class="nav-links">
				<a href="/dashboard" class:active={page.url.pathname === '/dashboard'}>Dashboard</a>
				<a href="/activities" class:active={page.url.pathname === '/activities'}>Activities</a>
				<a href="/tracking" class:active={page.url.pathname === '/tracking'}>Tracking</a>
				<a href="/analytics" class:active={page.url.pathname === '/analytics'}>Analytics</a>
				<a href="/recommendations" class:active={page.url.pathname === '/recommendations'}>Recommendations</a>
			</nav>
			<div class="user-box">
				<span>Hi, <strong>{authStore.username}</strong></span>
				<button class="btn-secondary" onclick={handleLogout}>Logout</button>
			</div>
		{:else}
			<a href="/login" class="btn-primary">Sign In</a>
		{/if}
	</header>

	<main class="container">
		{@render children()}
	</main>
</div>

<style>
	.app-shell { min-height: 100vh; background: #f8fafc; color: #0f172a; font-family: system-ui, sans-serif; }
	.navbar { display: flex; align-items: center; justify-content: space-between; padding: 14px 28px; background: #1e293b; color: #fff; }
	.brand { font-size: 1.25rem; font-weight: 700; color: #38bdf8; text-decoration: none; }
	.nav-links { display: flex; gap: 18px; }
	.nav-links a { color: #cbd5e1; text-decoration: none; font-weight: 500; }
	.nav-links a.active, .nav-links a:hover { color: #fff; text-decoration: underline; }
	.user-box { display: flex; align-items: center; gap: 12px; }
	.container { max-width: 980px; margin: 28px auto; padding: 0 20px; }
	.btn-secondary { background: #334155; color: #fff; border: 1px solid #475569; padding: 6px 12px; border-radius: 6px; cursor: pointer; }
	.btn-primary { background: #0284c7; color: #fff; padding: 6px 14px; border-radius: 6px; text-decoration: none; }
</style>