import { authStore } from '$lib/stores/auth.svelte.js';

async function request(url, options = {}) {
	const headers = {
		'Content-Type': 'application/json',
		...(options.headers || {})
	};

	if (authStore.token) {
		headers['Authorization'] = `Bearer ${authStore.token}`;
	}

	const response = await fetch(url, {
		...options,
		headers
	});

	if (response.status === 204) {
		return null;
	}

	const data = await response.json().catch(() => ({}));
	if (!response.ok) {
		if (response.status === 401) {
			const { clearAuthSession } = await import('$lib/stores/auth.svelte.js');
			clearAuthSession();
		}
		const message = data.error || Object.values(data).join(', ') || `Request failed (${response.status})`;
		throw new Error(message);
	}
	return data;
}

export const api = {
	// Auth Service (8081)
	register: (payload) => request('/api/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
	login: (payload) => request('/api/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
	validateToken: () => request('/api/auth/validate'),

	// Activity Service (8082)
	getActivities: (category = '') =>
		request(`/api/activities${category ? `?category=${encodeURIComponent(category)}` : ''}`),
	createActivity: (payload) => request('/api/activities', { method: 'POST', body: JSON.stringify(payload) }),
	updateActivity: (id, payload) =>
		request(`/api/activities/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
	deleteActivity: (id) => request(`/api/activities/${id}`, { method: 'DELETE' }),

	// Tracking Service (8083)
	getLogs: () => request('/api/tracking'),
	logStatus: (payload) => request('/api/tracking', { method: 'POST', body: JSON.stringify(payload) }),

	// Analytics Service (8084)
	getAnalytics: () => request('/api/analytics'),

	// Recommendation Service (8085)
	getRecommendations: () => request('/api/recommendations')
};