import { browser } from '$app/environment';

const STORAGE_KEY = 'activityual_auth';

function loadInitial() {
	if (!browser) return { token: '', username: '', email: '' };
	try {
		return JSON.parse(localStorage.getItem(STORAGE_KEY)) || { token: '', username: '', email: '' };
	} catch {
		return { token: '', username: '', email: '' };
	}
}

const initial = loadInitial();

export const authStore = $state({
	token: initial.token,
	username: initial.username,
	email: initial.email,
	get isAuthenticated() {
		return Boolean(this.token);
	}
});

export function setAuthSession({ token, username, email }) {
	authStore.token = token;
	authStore.username = username;
	authStore.email = email || '';
	if (browser) {
		localStorage.setItem(STORAGE_KEY, JSON.stringify({ token, username, email: email || '' }));
	}
}

export function clearAuthSession() {
	authStore.token = '';
	authStore.username = '';
	authStore.email = '';
	if (browser) {
		localStorage.removeItem(STORAGE_KEY);
	}
}