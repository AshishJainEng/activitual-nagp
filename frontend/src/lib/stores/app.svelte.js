export const appStore = $state({
	habits: [],
	logs: [],
	analytics: {
		currentStreak: 0,
		longestStreak: 0,
		consistencyRate: 0,
		totalLogs: 0,
		completedCount: 0,
		missedCount: 0,
		missedRate: 0,
		mostMissedHabit: 'None'
	},
	recommendations: {
		recommendedTimeWindow: '08:00 - 09:00',
		timingSuggestion: 'Log your first activity to unlock personalized insights.',
		frequencySuggestion: 'Start with 3–5 sessions per week.',
		focusHabit: 'None'
	}
});