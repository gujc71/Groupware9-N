<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>
<%-- 메일 받는 사람 선택. 연 화면에서 fn_setAddresses()로 목록을 넘기고 fn_selectAddresses()로 결과를 받는다. (MailForm.jsp) --%>
<script nonce="${cspNonce}">
var addressPeople = [];			// 직원과 연락처. 직원은 deptnos가 있다
var addressPicked = new Map();	// 선택한 사람. 소문자로 바꾼 주소 -> {name, address}
var addressTab = "organ", addressDept = null;
var ADDRESS_MAX = 300;			// 한 번에 표시할 사람 수

fn_ready(function() {
	fn_createTree("#addressTree", <c:out value="${treeStr}" escapeXml="false"/>, function(node) {
		addressDept = String(node.key);
		fn_val("#addressKeyword", "");
		fn_drawAddress();
	});
});

// people: 직원과 연락처, items: 이미 입력한 받는 사람
function fn_setAddresses(people, items) {
	addressPeople = people;
	items.forEach(function(item) { addressPicked.set(item.address.toLowerCase(), item); });
	fn_drawAddress();
	fn_drawPicked();
}

function fn_addressTab(tab) {
	addressTab = tab;
	fn_els("#addressTabs button").forEach(function(el) {
		el.classList.toggle("active", el.dataset.tab === tab);
		el.setAttribute("aria-selected", el.dataset.tab === tab);
	});
	fn_show("#addressDepts", tab === "organ");
	fn_el("#addressPeople").className = tab === "organ" ? "col-lg-4" : "col-lg-8";
	fn_el("#addressTitle").textContent = tab === "organ" ? fn_t("직원") : fn_t("연락처");
	fn_val("#addressKeyword", "");
	fn_drawAddress();
}

// 왼쪽에서 고른 부서의 직원 또는 연락처. 검색하면 부서와 관계없이 찾는다
function fn_drawAddress() {
	const keyword = fn_el("#addressKeyword").value.trim().toLowerCase(), isOrgan = addressTab === "organ";
	const rows = addressPeople.filter(function(person) {
		if (isOrgan !== !!person.deptnos) return false;
		if (keyword) return (person.name + " " + person.address + " " + (person.info || "")).toLowerCase().includes(keyword);
		return !isOrgan || person.deptnos.split(",").includes(addressDept);
	});
	const list = fn_el("#addressList");
	list.replaceChildren();
	list.scrollTop = 0;
	rows.slice(0, ADDRESS_MAX).forEach(function(person) {
		const row = fn_new("<label class='addressRow'><input type='checkbox' class='form-check-input m-0'><span></span></label>");
		row.person = person;
		row.firstChild.checked = addressPicked.has(person.address.toLowerCase());
		row.lastChild.append(person.name, fn_new("<small></small>", [person.info, person.address].filter(Boolean).join(" · ")));
		row.title = person.address;
		list.append(row);
	});
	const message = rows.length > ADDRESS_MAX ? fn_t("%s명까지 표시했습니다. 검색해서 찾아 주세요.", ADDRESS_MAX)
		: rows.length ? "" : isOrgan && !keyword && !addressDept ? fn_t("부서를 선택해 주세요.") : fn_t("이메일이 등록된 사람이 없습니다.");
	if (message) list.append(fn_new("<div class='p-3 text-muted'></div>", message));
	fn_el("#addressAll").disabled = !rows.length;
}

function fn_addressDone() {
	fn_selectAddresses(Array.from(addressPicked.values()));
}

function fn_drawPicked() {
	const list = fn_el("#addressPicked");
	list.replaceChildren();
	addressPicked.forEach(function(item, key) {
		const row = fn_new("<div class='addressRow'><span></span><button type='button' aria-label='${t['삭제']}'>&times;</button></div>");
		row.firstChild.textContent = item.name || item.address;
		if (item.name) row.firstChild.append(fn_new("<small></small>", item.address));
		row.lastChild.addEventListener("click", function() {
			addressPicked.delete(key);
			fn_checkAddress();
		});
		list.append(row);
	});
	fn_el("#addressCount").textContent = addressPicked.size;
}

// 선택이 바뀌면 목록의 체크와 선택한 사람을 맞춘다
function fn_checkAddress() {
	fn_els("#addressList label").forEach(function(row) { row.firstChild.checked = addressPicked.has(row.person.address.toLowerCase()); });
	fn_drawPicked();
}

function fn_toggleAddress(input) {
	const person = input.parentNode.person, key = person.address.toLowerCase();
	if (input.checked) addressPicked.set(key, person);
	else addressPicked.delete(key);
	fn_checkAddress();
}

// 표시한 사람을 모두 선택. 모두 선택되어 있으면 해제한다
function fn_toggleAll() {
	const people = fn_els("#addressList label").map(function(row) { return row.person; });
	const isAll = people.every(function(person) { return addressPicked.has(person.address.toLowerCase()); });
	people.forEach(function(person) {
		const key = person.address.toLowerCase();
		if (isAll) addressPicked.delete(key);
		else if (!addressPicked.has(key)) addressPicked.set(key, person);
	});
	fn_checkAddress();
}
</script>
        <div class="modal-dialog modal-lg">
            <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title">${t['받는 사람 선택']}</h4>
	                <div class="modalSearch">
	                	<input class="form-control" type="text" id="addressKeyword" placeholder="${t['이름, 부서, 회사, 이메일']}" aria-label="${t['검색']}" autocomplete="off" data-oninput="fn_drawAddress()">
	                </div>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                	<ul class="nav nav-tabs mb-3" id="addressTabs" role="tablist">
                		<li class="nav-item" role="presentation"><button type="button" class="nav-link active" role="tab" aria-selected="true" data-tab="organ" data-onclick="fn_addressTab('organ')">${t['조직도']}</button></li>
                		<li class="nav-item" role="presentation"><button type="button" class="nav-link" role="tab" aria-selected="false" data-tab="contact" data-onclick="fn_addressTab('contact')">${t['주소록']}</button></li>
                	</ul>
		            <div class="row" style="--bs-gutter-x:6px">
		            	<div class="col-lg-4" id="addressDepts">
			            	<div class="card">
			            		<div class="card-header"><s:message code="common.deptList"/></div>
			                    <div class="maxHeight400"><div id="addressTree"></div></div>
							</div>
		                </div>
		            	<div class="col-lg-4" id="addressPeople">
			            	<div class="card">
			            		<div class="card-header d-flex justify-content-between align-items-center">
			            			<span id="addressTitle">${t['직원']}</span>
			            			<button type="button" class="btn btn-sm btn-outline-primary py-0" id="addressAll" data-onclick="fn_toggleAll()" title="${t['목록의 사람을 모두 선택하거나 해제']}">${t['전체 선택']}</button>
			                    </div>
			                    <div class="maxHeight400" id="addressList" data-onchange="fn_toggleAddress(event.target)"></div>
							</div>
						</div>
		            	<div class="col-lg-4">
			            	<div class="card">
			            		<div class="card-header">${t['선택한 사람']} <span id="addressCount">0</span></div>
			                    <div class="maxHeight400" id="addressPicked"></div>
							</div>
						</div>
		            </div>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-primary" data-onclick="fn_addressDone()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#check"/></svg> <s:message code="common.btnOK"/></button>
                    <button type="button" class="btn btn-light" data-bs-dismiss="modal"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
            </div>
        </div>
