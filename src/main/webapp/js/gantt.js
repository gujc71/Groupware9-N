/**
 * 간트 차트. items: 업무 요소 목록(data-ptno, title, status, startdate, duedate, manager, parent, prev)
 * milestones: 마일스톤 요소 목록(data-title, date, done). 선행 업무(data-prev)는 선으로 잇고, 먼저 끝나지 않는 일정이면 붉게 표시한다.
 * 시작일이나 마감일 중 하나만 있으면 하루짜리로 표시하고, 하위 업무는 상위 업무 아래에 들여쓴다.
 */
function fn_gantt(selector, items, milestones) {
	const DAY = 86400000, box = fn_el(selector);
	const day = function(str) { return Date.parse(str + "T00:00:00Z") / DAY; };
	const now = new Date(), today = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate()) / DAY;
	const tasks = Array.from(items, function(el) {
		const d = el.dataset, start = d.startdate || d.duedate, end = d.duedate || d.startdate;
		return {no: d.ptno, title: d.title, status: d.status, manager: d.manager, parent: d.parent, prev: (d.prev || "").split(",").filter(Boolean), start: start ? day(start) : null, end: end ? day(end) : null, startText: start, endText: end, due: !!d.duedate};
	});
	const marks = Array.from(milestones || [], function(el) { return {title: el.dataset.title, date: el.dataset.date, day: day(el.dataset.date), done: el.dataset.done === "Y"}; });
	const order = function(a, b) { return (a.start === null) - (b.start === null) || a.start - b.start || a.no - b.no; };
	const nos = tasks.map(function(task) { return task.no; }), rows = [];
	tasks.filter(function(task) { return !task.parent || nos.indexOf(task.parent) < 0; }).sort(order).forEach(function(task) {
		rows.push(task);
		tasks.filter(function(sub) { return sub.parent === task.no; }).sort(order).forEach(function(sub) { sub.sub = true; rows.push(sub); });
	});

	box.replaceChildren();
	const dated = tasks.filter(function(task) { return task.start !== null; });
	if (!dated.length && !marks.length) {
		box.append(fn_new("<div class='p-3 text-muted'>", fn_t("시작일이나 마감일이 있는 업무가 없습니다.")));
		return;
	}
	const days = marks.map(function(mark) { return mark.day; }).concat(today);
	const from = Math.min.apply(null, dated.map(function(task) { return task.start; }).concat(days)) - 1;
	const to = Math.max.apply(null, dated.map(function(task) { return task.end; }).concat(days)) + 2;
	const left = function(value) { return (value - from) / (to - from) * 100 + "%"; };

	// 눈금: 기간에 따라 1일, 7일(월요일), 1개월 간격
	const ticks = [], total = to - from;
	for (let i = from; i < to; i++) {
		const date = new Date(i * DAY), label = (date.getUTCMonth() + 1) + "/" + date.getUTCDate();
		if (total <= 14 || (total <= 120 ? date.getUTCDay() === 1 : date.getUTCDate() === 1)) {
			ticks.push([i, total > 120 ? date.getUTCFullYear() + "." + (date.getUTCMonth() + 1) : label]);
		}
	}
	const addRow = function(task) {
		const row = fn_new("<div class='ganttRow'>"), name = fn_new("<div class='ganttName'>"), line = fn_new("<div class='ganttLine'>");
		ticks.forEach(function(tick) {
			const el = fn_new("<div class='ganttTick'>", task ? "" : tick[1]);
			el.style.left = left(tick[0]);
			line.append(el);
		});
		const mark = fn_new("<div class='ganttToday' title='" + fn_t("오늘") + "'>");
		mark.style.left = left(today);
		line.append(mark);
		if (task) {
			const link = fn_new("<a>", task.title);
			link.href = "taskRead?ptno=" + encodeURIComponent(task.no);
			link.addEventListener("click", function(e) { if (fn_openLayer(link.href) === false) e.preventDefault(); });
			name.append(link);
			name.title = task.title + (task.manager ? " (" + task.manager + ")" : "");
			row.classList.toggle("sub", !!task.sub);
			if (task.start === null) {
				line.append(fn_new("<span class='small text-muted ps-2'>", fn_t("기간 없음")));
			} else {
				const bar = fn_new("<div class='ganttBar s" + task.status + "'>");
				if (task.due && task.status !== "4" && task.end < today) bar.classList.add("late");
				bar.style.left = left(task.start);
				bar.style.width = (task.end - task.start + 1) / total * 100 + "%";
				bar.title = name.title + "\n" + task.startText + " ~ " + task.endText;
				line.append(bar);
			}
		} else {
			name.append(fn_new("<b>", fn_t("업무")));
		}
		row.append(name, line);
		return row;
	};
	box.append(addRow(null));

	if (marks.length) {
		const row = addRow(null), line = fn_el(".ganttLine", row);
		fn_el(".ganttName", row).replaceChildren(fn_new("<b>", fn_t("마일스톤")));
		fn_els(".ganttTick", line).forEach(function(el) { el.textContent = ""; });
		marks.forEach(function(mark) {
			const el = fn_new("<div class='ganttMile'>");
			el.classList.add(mark.done ? "done" : mark.day < today ? "late" : "plan");
			el.style.left = left(mark.day + 0.5);
			el.title = mark.title + "\n" + mark.date;
			line.append(el);
		});
		box.append(row);
	}

	const body = fn_new("<div class='ganttBody'>");
	rows.forEach(function(task) { body.append(addRow(task)); });
	body.append(fn_ganttLinks(rows, from, total));
	box.append(body);
}

// 선행 업무의 끝에서 후행 업무의 시작까지 잇는 선. 가로는 날짜, 세로는 줄 번호를 좌표로 쓰고 화면 크기에 맞춰 늘린다
function fn_ganttLinks(rows, from, total) {
	const NS = "http://www.w3.org/2000/svg", svg = document.createElementNS(NS, "svg"), gap = total / 150;
	svg.setAttribute("class", "ganttLinks");
	svg.setAttribute("viewBox", "0 0 " + total + " " + (rows.length || 1));
	svg.setAttribute("preserveAspectRatio", "none");
	rows.forEach(function(task, i) {
		task.prev.forEach(function(no) {
			const j = rows.findIndex(function(row) { return row.no === no; }), prev = rows[j];
			if (!prev || prev.start === null || task.start === null) return;
			const x1 = prev.end + 1 - from, x2 = task.start - from, y1 = j + 0.5, y2 = i + 0.5;
			const path = document.createElementNS(NS, "path");
			path.setAttribute("d", x2 - x1 >= gap ? "M" + x1 + " " + y1 + "H" + (x1 + gap / 2) + "V" + y2 + "H" + x2
				: "M" + x1 + " " + y1 + "H" + (x1 + gap) + "V" + (y1 + (y2 > y1 ? 0.5 : -0.5)) + "H" + (x2 - gap) + "V" + y2 + "H" + x2);
			if (task.start < prev.end) path.setAttribute("class", "late");
			svg.append(path);
		});
	});
	return svg;
}
