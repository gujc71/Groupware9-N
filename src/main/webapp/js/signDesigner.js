/**
 * 결재 양식의 입력항목 설계(관리자). 정의의 확인은 SignFields.check에서 한다.
 */
var fieldTypes = { text: fn_t("한 줄 글"), textarea: fn_t("여러 줄 글"), number: fn_t("숫자"), amount: fn_t("금액"), date: fn_t("날짜"), period: fn_t("기간"), select: fn_t("선택 목록"), radio: fn_t("라디오"),
	checkbox: fn_t("체크박스"), user: fn_t("사용자"), dept: fn_t("부서"), table: fn_t("표(줄 추가)"), calc: fn_t("계산"), note: fn_t("안내문") };
var colTypes = { text: fn_t("글"), number: fn_t("숫자"), amount: fn_t("금액"), date: fn_t("날짜"), select: fn_t("선택 목록"), calc: fn_t("계산(곱하기)") };
var fieldSeq = 0;

function fn_newId(prefix) {
	return prefix + Date.now().toString(36) + (fieldSeq++).toString(36);
}

function fn_typeSelect(types, cls, value) {
	const select = fn_new("<select class='form-select form-select-sm' title='" + fn_t("종류") + "'>");
	select.classList.add(cls);
	Object.keys(types).forEach(function(type) { fn_addOption(select, type, types[type]); });
	select.value = value;
	return select;
}

/* ---------- 항목. 다른 항목을 가리키는 설정은 목록이 바뀌어도 남도록 요소의 savedValue에 보관한다 */
function fn_addField(def) {
	const isNew = !def;
	def = def || {id: fn_newId("f"), label: "", type: "text", width: "F", required: false};
	const card = fn_new(fn_el("#fieldTemplate").innerHTML);
	const find = function(selector) { return fn_el(selector, card); };
	card.setAttribute("data-id", def.id);
	fn_el("#fieldList").append(card);
	find(".flabel").after(fn_typeSelect(fieldTypes, "ftype", def.type));
	find(".flabel").value = def.label;
	find(".fwidth").value = def.width || "F";
	find(".frequired").checked = !!def.required;
	find(".fmax").value = def.max || "";
	find(".foptions").value = (def.options || []).join("\n");
	find(".fop").value = def.op || "sum";
	find(".fhelp").value = def.help || "";
	find(".frole").savedValue = def.role || "";
	find(".frefs").savedValue = def.refs || [];
	find(".fcondid").savedValue = def.condid || "";
	find(".fcondval").savedValue = def.condval || "";
	(def.cols || []).forEach(function(col) { fn_addCol(card, col); });

	const detail = find(".fieldDetail");
	find(".fdetail").addEventListener("click", function() { fn_show(detail, detail.style.display==="none"); });
	find(".up").addEventListener("click", function() { fn_moveUp(card); fn_refreshFields(); });
	find(".down").addEventListener("click", function() {
		if (card.nextElementSibling) card.nextElementSibling.after(card);
		fn_refreshFields();
	});
	find(".remove").addEventListener("click", async function() {
		if (find(".flabel").value && !await fn_confirm(fn_t("'%s' 항목을 삭제하시겠습니까?", find(".flabel").value))) return;
		card.remove();
		fn_refreshFields();
	});
	find(".addCol").addEventListener("click", function() { fn_addCol(card); fn_refreshFields(); });
	find(".ftype").addEventListener("change", function() {
		if (this.value==="table" && !find(".fcols > tr")) fn_addCol(card);
		fn_show(detail, /^(select|radio|checkbox|table|calc|note)$/.test(this.value));	// 설정이 꼭 필요한 종류
	});
	if (isNew) {
		fn_refreshFields();
		find(".flabel").focus();
	}
}

function fn_moveUp(el) {
	if (el.previousElementSibling) el.previousElementSibling.before(el);
}

/* ---------- 표의 열 */
function fn_addCol(card, col) {
	col = col || {id: fn_newId("c"), label: "", type: "text", required: false};
	const tr = fn_el(".fcols", card).insertRow();
	tr.setAttribute("data-id", col.id);
	tr.innerHTML = "<td><input type='text' class='form-control form-control-sm clabel' maxlength='50' placeholder='" + fn_t("열 이름") + "'></td>"
		+ "<td></td>"
		+ "<td><textarea class='form-control form-control-sm coptions' rows='2' placeholder='" + fn_t("선택지를 한 줄에 하나씩") + "'></textarea><div class='crefs optionLine'></div></td>"
		+ "<td class='text-center'><input type='checkbox' class='crequired' title='" + fn_t("필수") + "'></td>"
		+ "<td class='text-nowrap'><button type='button' class='btn btn-sm btn-light colUp' title='" + fn_t("위로") + "'>↑</button> <button type='button' class='btn btn-sm btn-light colRemove' title='" + fn_t("삭제") + "'>×</button></td>";
	tr.cells[1].append(fn_typeSelect(colTypes, "ctype", col.type));
	fn_el(".clabel", tr).value = col.label;
	fn_el(".coptions", tr).value = (col.options || []).join("\n");
	fn_el(".crefs", tr).savedValue = col.refs || [];
	fn_el(".crequired", tr).checked = !!col.required;
	fn_el(".colUp", tr).addEventListener("click", function() { fn_moveUp(tr); fn_refreshFields(); });
	fn_el(".colRemove", tr).addEventListener("click", function() { tr.remove(); fn_refreshFields(); });
}

/* ---------- 다른 항목을 가리키는 설정(계산 대상, 표시 조건)과 종류별 설정을 현재 목록에 맞춘다 */
function fn_refreshFields() {
	const fields = fn_readFields(), before = [];
	const isNumber = function(def) { return /^(number|amount)$/.test(def.type); };
	fn_els("#fieldList > .fieldCard").forEach(function(card, inx) {
		const def = fields[inx], type = def.type;
		const find = function(selector) { return fn_el(selector, card); };
		find(".fwidth").disabled = /^(table|note)$/.test(type);
		fn_show(find(".requiredBox"), type!=="note");
		fn_show(find(".dmax"), /^(text|textarea)$/.test(type));
		fn_show(find(".doptions"), /^(select|radio|checkbox)$/.test(type));
		fn_show(find(".dcols"), type==="table");
		fn_show(find(".dcalc"), type==="calc");
		find(".helpName").textContent = type==="note" ? fn_t("안내 내용") : fn_t("설명");

		const roles = type==="period" ? {vacation: fn_t("휴가 기간 (승인되면 일정에 등록)")} : /^(amount|calc)$/.test(type) ? {amount: fn_t("결재 금액 (자동 결재선의 금액 조건)")} : {};
		const role = find(".frole");
		role.replaceChildren();
		fn_addOption(role, "", fn_t("없음"));
		Object.keys(roles).forEach(function(value) { fn_addOption(role, value, roles[value]); });
		role.value = roles[role.savedValue] ? role.savedValue : "";
		fn_show(find(".drole"), Object.keys(roles).length>0);

		fn_els(".fcols > tr", card).forEach(function(tr) {
			const id = tr.getAttribute("data-id"), ctype = fn_el(".ctype", tr).value, refBox = fn_el(".crefs", tr);
			fn_show(fn_el(".coptions", tr), ctype==="select");
			fn_show(fn_el(".crequired", tr), ctype!=="calc");
			fn_show(refBox, ctype==="calc");
			fn_refList(refBox, (def.cols || []).filter(function(col) { return col.id!==id && isNumber(col); }));
		});

		if (type==="calc") {
			const refs = [], sum = find(".fop").value==="sum";
			fields.forEach(function(item) {
				if (isNumber(item)) refs.push(item);
				if (sum && item.type==="table") item.cols.forEach(function(col) {
					if (isNumber(col) || col.type==="calc") refs.push({id: item.id + "." + col.id, label: item.label + " · " + col.label});
				});
			});
			fn_refList(find(".frefs"), refs);
		}

		const condid = find(".fcondid"), old = condid.savedValue;
		condid.replaceChildren();
		fn_addOption(condid, "", fn_t("항상 표시"));
		before.forEach(function(item) { fn_addOption(condid, item.id, item.label || fn_t("(이름 없음)")); });
		if (old && !before.some(function(item) { return item.id===old; })) fn_addOption(condid, old, fn_t("(없는 항목입니다. 다시 지정하세요)"));
		condid.value = old;
		const source = before.filter(function(item) { return item.id===old; })[0], options = source ? source.options : [];
		const condval = find(".fcondval");
		condval.replaceChildren();
		fn_addOption(condval, "", fn_t("선택"));
		options.forEach(function(option) { fn_addOption(condval, option, option); });
		condval.value = options.indexOf(condval.savedValue)>=0 ? condval.savedValue : "";
		fn_show(condval, !!old);
		fn_show(find(".condText"), !!old);

		if (/^(select|radio|checkbox)$/.test(type)) before.push(def);
	});
	fn_show("#fieldEmpty", !fields.length);
}

function fn_refList(box, items) {
	const checked = box.savedValue || [];
	box.replaceChildren();
	items.forEach(function(item) {
		const label = fn_new("<label>"), check = fn_new("<input type='checkbox'>");
		check.value = item.id;
		check.checked = checked.indexOf(item.id)>=0;
		label.append(check, " " + (item.label || fn_t("(이름 없음)")));
		box.append(label);
	});
	if (!items.length) box.textContent = fn_t("사용할 수 있는 숫자 항목이 없습니다.");
}

/* ---------- 화면의 내용을 정의로 변환 */
function fn_readFields() {
	const lines = function(el) { return el.value.split("\n").map(function(line) { return line.trim(); }).filter(function(line) { return line!==""; }); };
	return fn_els("#fieldList > .fieldCard").map(function(card) {
		const find = function(selector) { return fn_el(selector, card); };
		const type = find(".ftype").value;
		const def = { id: card.getAttribute("data-id"), label: find(".flabel").value.trim(), type: type, width: find(".fwidth").value, required: find(".frequired").checked,
			help: find(".fhelp").value, role: find(".frole").value, condid: find(".fcondid").savedValue, condval: find(".fcondval").savedValue };
		if (/^(text|textarea)$/.test(type)) def.max = parseInt(find(".fmax").value, 10) || null;
		if (/^(select|radio|checkbox)$/.test(type)) def.options = lines(find(".foptions"));
		if (type==="calc") {
			def.op = find(".fop").value;
			def.refs = find(".frefs").savedValue;
		}
		if (type==="table") def.cols = fn_els(".fcols > tr", card).map(function(tr) {
			const ctype = fn_el(".ctype", tr).value;
			const col = { id: tr.getAttribute("data-id"), label: fn_el(".clabel", tr).value.trim(), type: ctype, required: fn_el(".crequired", tr).checked };
			if (ctype==="select") col.options = lines(fn_el(".coptions", tr));
			if (ctype==="calc") col.refs = fn_el(".crefs", tr).savedValue;
			return col;
		});
		return def;
	});
}

// 서버의 확인 규칙(SignFields.check)으로 미리 확인한다
function fn_checkDesign(fields, callback) {
	fn_ajax("adminSignFieldCheck", {dtfields: JSON.stringify(fields)}).then(function(result) {
		if (result.msg) fn_alert(result.msg);
		else callback(JSON.parse(result.fields));
	});
}

function fn_previewFields() {
	fn_checkDesign(fn_readFields(), function(fields) {
		fn_showPopup("#popupPreview", fn_el("#previewTemplate").innerHTML);
		fn_initFields("#previewFields", fields, {});
	});
}

function fn_initDesigner(fields) {
	fields.forEach(function(def) { fn_addField(def); });
	fn_refreshFields();
	fn_el("#fieldList").addEventListener("change", function(event) {
		const el = event.target, box = el.closest(".frefs, .crefs");
		if (box) box.savedValue = fn_els("input:checked", box).map(function(check) { return check.value; });
		if (el.matches(".frole, .fcondid, .fcondval")) el.savedValue = el.value;
		if (el.matches(".fcondid")) fn_el(".fcondval", el.parentNode).savedValue = "";
		fn_refreshFields();
	});
}
