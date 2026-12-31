/**
 * 관리자 통계의 차트. chart.umd.min.js 다음에 불러온다. 차트는 본문을 떠날 때 module.js가 해제한다.
 */
// 색약이어도 이웃한 계열을 구별할 수 있게 정한 순서. 계열의 색은 순서대로 사용한다
const STAT_COLORS = ["#257de0", "#f47230", "#00b894"];

// #statData에 있는 JSON
function fn_statData() {
	return JSON.parse(fn_el("#statData").textContent);
}

/**
 * 차트를 그린다. series: [{name, data}]
 * options.type: bar(기본), line. options.stacked: 쌓은 막대. options.unit: 값 뒤에 붙일 단위. options.color: 첫 계열의 색 순번
 */
function fn_statChart(selector, labels, series, options) {
	options = options || {};
	const isLine = options.type === "line";
	const format = function(value) { return Number(value).toLocaleString() + (options.unit || ""); };
	const theme = function(name) { return getComputedStyle(document.documentElement).getPropertyValue(name).trim(); };		// 화면 설정의 색
	new Chart(fn_el(selector), {
		type: isLine ? "line" : "bar",
		data: {
			labels: labels,
			datasets: series.map(function(item, inx) {
				const color = STAT_COLORS[(options.color || 0) + inx];
				return isLine
					? {label: item.name, data: item.data, borderColor: color, backgroundColor: color, borderWidth: 2, pointRadius: labels.length > 12 ? 0 : 4, pointHoverRadius: 5}
					: {label: item.name, data: item.data, backgroundColor: color, maxBarThickness: 36, borderRadius: options.stacked ? 0 : 4,
						borderColor: theme("--bs-body-bg"), borderWidth: options.stacked ? {top: 2} : 0};
			})
		},
		options: {
			maintainAspectRatio: false,
			animation: false,
			interaction: {mode: "index", intersect: false},
			plugins: {
				legend: {display: series.length > 1, position: "bottom", labels: {color: theme("--gw-muted"), boxWidth: 12, boxHeight: 12}},
				tooltip: {callbacks: {label: function(item) { return " " + item.dataset.label + ": " + format(item.raw); }}}
			},
			scales: {
				x: {stacked: !!options.stacked, grid: {display: false}, border: {color: theme("--gw-line-strong")}, ticks: {color: theme("--gw-muted"), maxRotation: 0, autoSkipPadding: 12}},
				y: {stacked: !!options.stacked, beginAtZero: true, suggestedMax: 1, grid: {color: theme("--gw-line")}, border: {display: false}, ticks: {color: theme("--gw-muted"), maxTicksLimit: 6, precision: options.decimal ? undefined : 0}}
			}
		}
	});
}

// 날짜를 월-일로 줄인다
function fn_statDays(days) {
	return days.map(function(day) { return day.slice(5); });
}
