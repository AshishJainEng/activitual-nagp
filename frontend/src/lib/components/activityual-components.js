import { LitElement, css, html } from 'lit';

class StreakBadge extends LitElement {
	static properties = { days: { type: Number }, rate: { type: Number } };

	static styles = css`
		:host { display: inline-block; }
		.badge { display: inline-flex; align-items: center; gap: 12px; padding: 10px 16px; border-radius: 10px; background: #eef2ff; border: 1px solid #c7d2fe; color: #1e1b4b; font-weight: 600; }
		.rate { color: #4338ca; }
	`;

	render() {
		return html`<div class="badge"><span>Streak: ${this.days || 0} day(s)</span><span class="rate">Consistency: ${this.rate || 0}%</span></div>`;
	}
}

class RecommendationBanner extends LitElement {
	static properties = { window: { type: String }, tip: { type: String } };

	static styles = css`
		:host { display: block; }
		.banner { padding: 14px 18px; border-radius: 10px; background: #ecfdf5; border-left: 4px solid #10b981; color: #065f46; margin: 12px 0; }
	`;

	render() {
		return html`<div class="banner"><strong>Optimal Habit Window (${this.window || '08:00 - 09:00'}):</strong> ${this.tip || ''}</div>`;
	}
}

class ActivityCard extends LitElement {
	static properties = { title: { type: String }, category: { type: String }, frequency: { type: String }, notes: { type: String } };

	static styles = css`
		.card { background: white; border: 1px solid #e2e8f0; border-radius: 10px; padding: 14px 18px; }
		.title { font-weight: 700; }
		.badge { margin-left: 8px; font-size: 0.75rem; background: #e0f2fe; color: #0369a1; padding: 2px 8px; border-radius: 999px; }
		.notes { margin: 6px 0 0; color: #64748b; }
	`;

	render() {
		return html`<article class="card"><span class="title">${this.title}</span><span class="badge">${this.category}</span><span class="badge">${this.frequency}</span>${this.notes ? html`<p class="notes">${this.notes}</p>` : ''}</article>`;
	}
}

class AnalyticsChart extends LitElement {
	static properties = { completed: { type: Number }, missed: { type: Number } };

	static styles = css`
		.chart { display: grid; gap: 10px; background: white; border: 1px solid #e2e8f0; border-radius: 10px; padding: 18px; }
		.row { display: grid; grid-template-columns: 90px 1fr 40px; align-items: center; gap: 10px; }
		.track { height: 12px; background: #f1f5f9; border-radius: 999px; overflow: hidden; }
		.fill { height: 100%; border-radius: 999px; }
		.completed { background: #22c55e; }
		.missed { background: #ef4444; }
	`;

	render() {
		const total = Number(this.completed || 0) + Number(this.missed || 0);
		const completedPercent = total ? Math.round((Number(this.completed || 0) / total) * 100) : 0;
		const missedPercent = total ? Math.round((Number(this.missed || 0) / total) * 100) : 0;
		return html`<div class="chart"><div class="row"><span>Completed</span><div class="track"><div class="fill completed" style="width:${completedPercent}%"></div></div><strong>${completedPercent}%</strong></div><div class="row"><span>Missed</span><div class="track"><div class="fill missed" style="width:${missedPercent}%"></div></div><strong>${missedPercent}%</strong></div></div>`;
	}
}

if (typeof customElements !== 'undefined') {
	customElements.define('streak-badge', customElements.get('streak-badge') || StreakBadge);
	customElements.define('recommendation-banner', customElements.get('recommendation-banner') || RecommendationBanner);
	customElements.define('activity-card', customElements.get('activity-card') || ActivityCard);
	customElements.define('analytics-chart', customElements.get('analytics-chart') || AnalyticsChart);
}
