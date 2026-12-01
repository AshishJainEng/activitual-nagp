<script>
	import { onMount } from 'svelte';
	import { goto } from '$app/navigation';
	import { authStore } from '$lib/stores/auth.svelte.js';

	onMount(() => {
		goto(authStore.isAuthenticated ? '/dashboard' : '/login');
	});
</script>