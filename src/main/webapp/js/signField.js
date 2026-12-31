/**
 * 결재 양식의 입력항목: 작성 화면과 미리보기, 목록의 항목 검색.
 * 계산과 확인 규칙은 SignFields.java와 같다. 저장되는 값은 서버에서 다시 계산한다.
 */
var signFields = [];	// 화면에 표시한 항목 [{def, box, get, set}]

/**
 * 입력항목 표시. defs: 정의, values: 저장된 값, onAmount(금액): 결재 금액이 바뀌었을 때
 */
function fn_initFields(selector, defs, values, onAmount) {
	const root = fn_el(selector);
	root.replaceChildren();
	signFields = defs.map(function(def) {
		const half = def.width==="H";
		const box = fn_new("<div>"), row = fn_new("<div class='row mb-3'>"), label = fn_new("<label class='col-form-label'>", def.label), cell = fn_new("<div>");
		box.className = half ? "col-xl-6" : "col-xl-12";
		label.classList.add(half ? "col-xl-4" : "col-xl-2");
		label.classList.toggle("requiredField", !!def.required);
		cell.className = half ? "col-xl-8" : "col-xl-10";
		root.append(box);
		box.append(row);
		row.append(label, cell);
		const field = def.type==="table" ? fn_tableInput(def) : fn_fieldInput(def);
		field.def = def;
		field.box = box;
		cell.append(field.el);
		if (def.help && def.type!=="note") cell.append(fn_new("<div class='form-text'>", def.help));
		field.set(values[def.id]);
		return field;
	});
	let amount = fn_calcFields();
	// 다시 표시해도 이벤트가 중복되지 않도록 속성으로 지정한다
	root.oninput = fn_calcFields;
	root.onchange = function() {	// 입력을 마쳤을 때만 알린다
		const now = fn_calcFields();
		if (now===amount) return;
		amount = now;
		if (onAmount) onAmount(now);
	};
	return amount;
}

// 값이 바뀐 것을 화면(fn_initFields)에 알린다
function fn_fieldChanged(el) {
	el.dispatchEvent(new Event("change", {bubbles: true}));
}

// 요소를 한 줄로 묶는다
function fn_fieldLine() {
	const line = fn_new("<div class='fieldLine'>");
	line.append.apply(line, arguments);
	return line;
}

// 항목 하나의 입력란. {el, get(), set(값)}
function fn_fieldInput(def, small) {
	const cls = small ? "form-control form-control-sm" : "form-control";
	const str = function(value) { return typeof value==="string" ? value : ""; };
	const create = function(html, more) {
		const el = fn_new(html);
		el.className = cls + (more || "");
		return el;
	};
	let input, el;
	switch (def.type) {
	case "textarea":
		input = create("<textarea rows='4'>");
		input.maxLength = def.max || 4000;
		break;
	case "date":
		input = create("<input type='date' style='width:auto'>");
		break;
	case "number":
	case "amount":
		input = create("<input type='text' inputmode='decimal' maxlength='20'>", " text-end");
		if (!small) input.style.width = "200px";
		input.addEventListener("change", function() { input.value = fn_formatNumber(input.value); });
		el = def.type==="amount" && !small ? fn_fieldLine(input, fn_new("<span>", fn_t("원"))) : input;
		return { el: el, get: function() { return input.value.replace(/[,\s]/g, ""); }, set: function(value) { input.value = fn_formatNumber(str(value)); } };
	case "calc": {
		input = create("<input type='text' readonly tabindex='-1'>", " text-end calcField");
		if (!small) input.style.width = "200px";
		let val = "";
		el = def.role==="amount" ? fn_fieldLine(input, fn_new("<span>", fn_t("원"))) : input;
		return { el: el, get: function() { return val; }, set: function(value) { val = str(value); input.value = fn_formatNumber(val); } };
	}
	case "select":
		input = fn_new("<select class='form-select'>");
		input.classList.toggle("form-select-sm", !!small);
		fn_addOption(input, "", fn_t("선택"));
		def.options.forEach(function(option) { fn_addOption(input, option, option); });
		return { el: input, get: function() { return input.value; }, set: function(value) { input.value = def.options.indexOf(value)<0 ? "" : value; } };
	case "radio":
	case "checkbox":
		el = fn_new("<div class='optionLine'>");
		def.options.forEach(function(option) {
			const label = fn_new("<label>"), check = fn_new("<input>");
			check.type = def.type;
			check.name = "field_" + def.id;
			check.value = option;
			label.append(check, " " + option);
			el.append(label);
		});
		return {
			el: el,
			get: function() {
				const checked = fn_els("input:checked", el).map(function(check) { return check.value; });
				return def.type==="radio" ? checked[0] || "" : checked;
			},
			set: function(value) { fn_els("input", el).forEach(function(check) { check.checked = [].concat(value || []).indexOf(check.value)>=0; }); }
		};
	case "period": {
		const from = create("<input type='date' style='width:auto' title='" + fn_t("시작일") + "'>"), to = create("<input type='date' style='width:auto' title='" + fn_t("종료일") + "'>");
		return {
			el: fn_fieldLine(from, fn_new("<span>", "~"), to),
			get: function() { return [from.value, to.value]; },
			set: function(value) { if (Array.isArray(value)) { from.value = value[0] || ""; to.value = value[1] || ""; } }
		};
	}
	case "user":
	case "dept":
		return fn_refInput(def);
	case "note":
		return { el: fn_new("<div class='noteField'>", def.help || ""), get: function() { return ""; }, set: function() {} };
	default:
		input = create("<input type='text'>");
		input.maxLength = def.max || 1000;
	}
	return { el: input, get: function() { return input.value; }, set: function(value) { input.value = str(value); } };
}

// 사용자, 부서. 선택 창은 화면에서 fn_pickField(종류, 선택했을 때 호출할 함수)로 만든다
function fn_refInput(def) {
	let ref = null;
	const name = fn_new("<span>");
	const remove = fn_new("<a href='#' title='" + fn_t("지우기") + "'>", "×");
	const button = fn_new("<button type='button' class='btn btn-sm btn-light'>", fn_t("선택"));
	const set = function(value) {
		ref = value && value.no ? {no: String(value.no), nm: value.nm} : null;
		name.textContent = ref ? ref.nm : "";
		fn_show(remove, !!ref);
	};
	button.addEventListener("click", function() {
		if (window.fn_pickField) fn_pickField(def.type, function(no, nm) { set({no: no, nm: nm}); fn_fieldChanged(name); });
	});
	remove.addEventListener("click", function(event) {
		event.preventDefault();
		set(null);
		fn_fieldChanged(name);
	});
	set(null);
	return { el: fn_fieldLine(name, remove, button), get: function() { return ref || ""; }, set: set };
}

// 행을 추가할 수 있는 표
function fn_tableInput(def) {
	const el = fn_new("<div><div class='table-responsive'><table class='table table-sm align-middle fieldTable mb-1'><thead><tr></tr></thead><tbody></tbody></table></div></div>");
	const body = fn_el("tbody", el), head = fn_el("thead > tr", el), rows = [];
	def.cols.forEach(function(col) {
		const th = fn_new("<th>", col.label);
		th.classList.toggle("requiredField", !!col.required);
		head.append(th);
	});
	head.append(fn_new("<th>"));
	const add = function(values) {
		if (rows.length>=100) {
			fn_alert(fn_t("%s: 100줄까지 입력할 수 있습니다.", def.label));
			return;
		}
		const tr = body.insertRow();
		const row = def.cols.map(function(col) {
			const cell = fn_fieldInput(col, true);
			cell.def = col;
			cell.el.setAttribute("aria-label", col.label);
			tr.insertCell().append(cell.el);
			cell.set(values[col.id]);
			return cell;
		});
		rows.push(row);
		const remove = fn_new("<button type='button' class='btn btn-sm btn-light' title='" + fn_t("줄 삭제") + "'>", "×");
		remove.addEventListener("click", function() {
			rows.splice(rows.indexOf(row), 1);
			tr.remove();
			if (!rows.length) add({});
			fn_fieldChanged(body);
		});
		tr.insertCell().append(remove);
	};
	const button = fn_new("<button type='button' class='btn btn-sm btn-light'>", "+ " + fn_t("줄 추가"));
	button.addEventListener("click", function() { add({}); });
	el.append(button);
	return {
		el: el,
		rows: rows,
		get: function() {
			return rows.map(function(row) {
				const ret = {};
				row.forEach(function(cell) { ret[cell.def.id] = cell.get(); });
				return ret;
			}).filter(function(row) { return def.cols.some(function(col) { return col.type!=="calc" && row[col.id]!==""; }); });
		},
		set: function(value) {
			rows.length = 0;
			body.replaceChildren();
			(Array.isArray(value) && value.length ? value : [{}]).forEach(add);
		}
	};
}

// 표시 조건과 계산을 다시 적용하고 결재 금액을 반환한다. 항목이 없으면 ""
function fn_calcFields() {
	const values = {};
	let amount = "";
	signFields.forEach(function(field) {
		const def = field.def, cond = values[def.condid];
		const visible = !def.condid || (Array.isArray(cond) ? cond.indexOf(def.condval)>=0 : cond===def.condval);
		field.visible = visible;
		fn_show(field.box, visible);
		if (!visible) return;
		(field.rows || []).forEach(function(row) {
			row.forEach(function(cell) {
				if (cell.def.type==="calc") cell.set(fn_calc("mul", cell.def.refs.map(function(ref) { return row.filter(function(c) { return c.def.id===ref; })[0].get(); })));
			});
		});
		values[def.id] = field.get();
	});
	signFields.forEach(function(field) {
		const def = field.def;
		if (!field.visible) return;
		if (def.type==="calc") {
			const numbers = [];
			def.refs.forEach(function(ref) {
				const arr = ref.split("."), value = values[arr[0]];
				if (arr.length===1) numbers.push(value || "");
				else (value || []).forEach(function(row) { numbers.push(row[arr[1]]); });
			});
			field.set(fn_calc(def.op, numbers, def.role==="amount"));
		}
		if (def.role==="amount") amount = field.get();
	});
	return amount;
}

function fn_calc(op, numbers, integer) {
	if (op==="mul" && numbers.some(function(n) { return !fn_isNumber(n); })) return "";
	numbers = numbers.filter(fn_isNumber).map(Number);
	if (!numbers.length) return "";
	let ret = numbers.reduce(function(a, b) { return op==="mul" ? a * b : a + b; });
	const unit = integer ? 1 : 10000;
	ret = Math.round(ret * unit + (ret<0 ? -1e-6 : 1e-6)) / unit;
	return Math.abs(ret)<1e15 ? String(ret) : "";
}

function fn_isNumber(str) {
	return /^-?\d{1,16}(\.\d{1,4})?$/.test(str || "");
}

function fn_formatNumber(str) {
	str = String(str).replace(/[,\s]/g, "");
	if (!fn_isNumber(str)) return str;
	const arr = str.split(".");
	return arr[0].replace(/\B(?=(\d{3})+$)/g, ",") + (arr.length>1 ? "." + arr[1] : "");
}

// 표시된 항목의 값
function fn_getFields() {
	const ret = {};
	signFields.forEach(function(field) { if (field.visible && !/^(calc|note)$/.test(field.def.type)) ret[field.def.id] = field.get(); });
	return ret;
}

// 상신하기 전의 확인. 잘못된 항목이 있으면 알리고 false
function fn_checkFields() {
	const isEmpty = function(value) { return value==="" || (Array.isArray(value) && value.every(function(v) { return v===""; })); };
	for (let i=0; i<signFields.length; i++) {
		const field = signFields[i], def = field.def;
		let msg = "";
		if (!field.visible || def.type==="note") continue;
		const value = field.get();
		if (def.required && (isEmpty(value) || (value==="0" && (def.role==="amount" || def.type==="calc")))) msg = fn_t("%s을(를) 입력해주세요.", def.label);
		else if (def.type==="period" && !isEmpty(value) && (!value[0] || !value[1] || value[0]>value[1])) msg = fn_t("%s의 시작일과 종료일을 확인해 주세요.", def.label);
		else if (/^(number|amount)$/.test(def.type) && !fn_checkNumber(def, value)) msg = fn_t("%s의 숫자를 확인해 주세요.", def.label);
		else if (def.type==="table") {
			value.forEach(function(row, inx) {
				def.cols.forEach(function(col) {
					if (msg) return;
					if (col.required && row[col.id]==="") msg = fn_t("%s %s번째 줄의 '%s'을(를) 입력해주세요.", def.label, inx+1, col.label);
					else if (/^(number|amount)$/.test(col.type) && !fn_checkNumber(col, row[col.id])) msg = fn_t("%s %s번째 줄의 '%s' 숫자를 확인해 주세요.", def.label, inx+1, col.label);
				});
			});
		}
		if (msg) {
			fn_alert(msg);
			const input = fn_el("input, select, textarea, button", field.box);
			if (input) input.focus();
			return false;
		}
	}
	return true;
}

function fn_checkNumber(def, value) {
	return value==="" || (def.type==="amount" ? /^\d{1,12}$/ : /^-?\d{1,12}(\.\d{1,4})?$/).test(value);
}

/* ---------- 목록: 양식의 입력항목으로 검색 */
function fn_initFieldSearch() {
	const type = fn_el("select[name=searchDtno]"), field = fn_el("select[name=searchField]"), box = fn_el("#fieldSearchValue");
	let items = {};		// 선택할 수 있는 항목의 정의
	const showField = function(id) {
		const option = type.selectedOptions[0];
		const defs = JSON.parse(option && option.getAttribute("data-fields") || "[]");
		items = {};
		field.replaceChildren();
		fn_addOption(field, "", fn_t("모든 항목"));
		defs.forEach(function(def) {
			(def.type==="table" ? def.cols.map(function(col) { return {id: def.id + "." + col.id, label: def.label + " · " + col.label, def: col}; })
				: def.type==="note" ? [] : [{id: def.id, label: def.label, def: def}]).forEach(function(item) {
				items[item.id] = item.def;
				fn_addOption(field, item.id, item.label);
			});
		});
		fn_show(field, field.length>1);
		field.value = id || "";
		if (field.selectedIndex<0) field.value = "";
	};
	const showValue = function(from, to) {
		const def = items[field.value];
		box.replaceChildren();
		if (!def) return;
		if (def.options) {
			const select = fn_new("<select class='form-select' name='searchValue' title='" + fn_t("값") + "'>");
			fn_addOption(select, "", fn_t("선택"));
			def.options.forEach(function(option) { fn_addOption(select, option, option); });
			select.value = from || "";
			box.append(select);
		} else if (/^(text|textarea|user|dept)$/.test(def.type)) {
			const text = fn_new("<input type='text' class='form-control' style='width:160px' name='searchValue' maxlength='100' placeholder='" + fn_t("값") + "'>");
			text.value = from || "";
			box.append(text);
		} else {
			const isDate = /^(date|period)$/.test(def.type);
			const create = function(name, title, value) {
				const input = fn_new(isDate ? "<input type='date' class='form-control' style='width:auto'>" : "<input type='text' inputmode='decimal' class='form-control text-end' style='width:120px' maxlength='20'>");
				input.name = name;
				input.title = title;
				input.value = isDate ? value || "" : fn_formatNumber(value || "");
				return input;
			};
			box.append(create("searchValue", fn_t("부터"), from), fn_new("<span>", "~"), create("searchValue2", fn_t("까지"), to));
		}
	};
	type.addEventListener("change", function() { showField(); showValue(); });
	field.addEventListener("change", function() { showValue(); });
	showField(box.getAttribute("data-field"));
	showValue(box.getAttribute("data-from"), box.getAttribute("data-to"));
}
