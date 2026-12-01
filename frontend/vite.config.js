import { sveltekit } from '@sveltejs/kit/vite';
import { defineConfig, loadEnv } from 'vite';

export default defineConfig(({ mode }) => {
	const env = loadEnv(mode, process.cwd(), '');

	return {
		plugins: [sveltekit()],
		server: {
			port: 5173,
			proxy: {
				'/api/auth': env.VITE_AUTH_SERVICE_URL || 'http://localhost:8081',
				'/api/activities': env.VITE_ACTIVITY_SERVICE_URL || 'http://localhost:8082',
				'/api/tracking': env.VITE_TRACKING_SERVICE_URL || 'http://localhost:8083',
				'/api/analytics': env.VITE_ANALYTICS_SERVICE_URL || 'http://localhost:8084',
				'/api/recommendations': env.VITE_RECOMMENDATION_SERVICE_URL || 'http://localhost:8085'
			}
		}
	};
});