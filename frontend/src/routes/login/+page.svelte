<script>
	import { goto } from '$app/navigation';
	import { api } from '$lib/api/client.js';
	import { setAuthSession } from '$lib/stores/auth.svelte.js';

	let isRegister = $state(false);
	let username = $state('');
	let email = $state('');
	let password = $state('');
	let error = $state('');
	let loading = $state(false);

	async function handleSubmit(e) {
		e.preventDefault();
		error = '';
		loading = true;
		try {
			const res = isRegister
				? await api.register({ username, email, password })
				: await api.login({ username, password });
			setAuthSession(res);
			goto('/dashboard');
		} catch (err) {
			error = err.message;
		} finally {
			loading = false;
		}
	}
</script>

<div class="auth-card">
	<h2>{isRegister ? 'Create Account' : 'Sign In to Activityual'}</h2>
	{#if error}<p class="error">{error}</p>{/if}

	<form onsubmit={handleSubmit}>
		<label>
			Username
			<input type="text" bind:value={username} required minlength="3" placeholder="e.g. alex" />
		</label>

		{#if isRegister}
			<label>
				Email
				<input type="email" bind:value={email} required placeholder="alex@example.com" />
			</label>
		{/if}

		<label>
			Password
			<input type="password" bind:value={password} required minlength="6" placeholder="Min 6 characters" />
		</label>

		<button type="submit" disabled={loading}>
			{loading ? 'Please wait...' : isRegister ? 'Register' : 'Login'}
		</button>
	</form>

	<button class="link-btn" onclick={() => { isRegister = !isRegister; error = ''; }}>
		{isRegister ? 'Already have an account? Login' : 'Need an account? Register'}
	</button>
</div>

<style>
	.auth-card { max-width: 400px; margin: 40px auto; background: #fff; padding: 28px; border-radius: 12px; box-shadow: 0 2px 10px rgba(0,0,0,0.06); }
	form { display: flex; flex-direction: column; gap: 14px; margin-top: 16px; }
	label { display: flex; flex-direction: column; gap: 6px; font-weight: 500; font-size: 0.9rem; }
	input { padding: 10px; border: 1px solid #cbd5e1; border-radius: 6px; }
	button[type="submit"] { background: #2563eb; color: #fff; border: none; padding: 10px; border-radius: 6px; font-weight: 600; cursor: pointer; }
	.link-btn { margin-top: 14px; background: none; border: none; color: #2563eb; cursor: pointer; text-decoration: underline; }
	.error { background: #fee2e2; color: #991b1b; padding: 8px 12px; border-radius: 6px; font-size: 0.9rem; }
</style>