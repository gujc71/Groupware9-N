/**
 * 웹에디터(Lexical) 공통 설정.
 * fn_createEditor(textarea의 id), 저장 전에 fn_updateEditor(id)로 textarea에 내용을 반영한다.
 */
var editors = {};

var editorMessages = {
	'editor.body': fn_t('본문'),
	'editor.htmlSource': fn_t('HTML 소스'),
	'editor.viewSource': fn_t('HTML 소스 보기'),
	'editor.undo': fn_t('실행 취소'),
	'editor.redo': fn_t('다시 실행'),
	'editor.blockType': fn_t('문단 유형'),
	'editor.paragraph': fn_t('본문'),
	'editor.quote': fn_t('인용'),
	'editor.code': fn_t('코드'),
	'editor.list': fn_t('목록'),
	'editor.listNone': fn_t('목록 없음'),
	'editor.listBullet': fn_t('글머리 기호'),
	'editor.listNumber': fn_t('번호 매기기'),
	'editor.listCheck': fn_t('체크 목록'),
	'editor.align': fn_t('정렬'),
	'editor.alignLeft': fn_t('왼쪽'),
	'editor.alignCenter': fn_t('가운데'),
	'editor.alignRight': fn_t('오른쪽'),
	'editor.alignJustify': fn_t('양쪽'),
	'editor.font': fn_t('글꼴'),
	'editor.fontSize': fn_t('글자 크기'),
	'editor.default': fn_t('편집기|기본'),
	'editor.fontMalgun': fn_t('맑은 고딕'),
	'editor.fontBatang': fn_t('바탕'),
	'editor.bold': fn_t('굵게'),
	'editor.italic': fn_t('기울임'),
	'editor.underline': fn_t('밑줄'),
	'editor.strike': fn_t('취소선'),
	'editor.superscript': fn_t('위 첨자'),
	'editor.subscript': fn_t('아래 첨자'),
	'editor.inlineCode': fn_t('인라인 코드'),
	'editor.textColor': fn_t('글자 색'),
	'editor.highlight': fn_t('형광펜'),
	'editor.auto': fn_t('자동'),
	'editor.none': fn_t('없음'),
	'editor.moreColors': fn_t('다른 색…'),
	'editor.standardColors': fn_t('기본 색'),
	'editor.recentColors': fn_t('최근 사용한 색'),
	'editor.noRecent': fn_t('아직 없습니다'),
	'editor.hue': fn_t('색상'),
	'editor.hex': fn_t('16진수 색 값'),
	'editor.cancel': fn_t('취소'),
	'editor.ok': fn_t('확인'),
	'editor.clearFormat': fn_t('서식 지우기'),
	'editor.outdent': fn_t('내어쓰기'),
	'editor.indent': fn_t('들여쓰기'),
	'editor.codeBlock': fn_t('코드 블록'),
	'editor.link': fn_t('링크'),
	'editor.insertImage': fn_t('이미지 넣기'),
	'editor.insertTable': fn_t('표 넣기'),
	'editor.hr': fn_t('가로줄'),
	'editor.findReplace': fn_t('찾기·바꾸기'),
	'editor.linkTarget': fn_t('링크 주소'),
	'editor.linkApply': fn_t('적용'),
	'editor.unlink': fn_t('링크 해제'),
	'editor.linkNeedSelection': fn_t('링크로 만들 글자를 먼저 선택하세요.'),
	'editor.linkNeedUrl': fn_t('링크 주소를 입력하세요.'),
	'editor.find': fn_t('찾기'),
	'editor.findPrev': fn_t('이전'),
	'editor.findNext': fn_t('다음'),
	'editor.replaceWith': fn_t('바꿀 내용'),
	'editor.replace': fn_t('바꾸기'),
	'editor.replaceAll': fn_t('모두'),
	'editor.close': fn_t('닫기'),
	'editor.replaced': fn_t('{n}곳을 바꿨습니다.'),
	'editor.nothingToReplace': fn_t('바꿀 내용이 없습니다.'),
	'editor.findInSource': fn_t('HTML 소스 보기에서는 찾을 수 없습니다.'),
	'editor.tablePrompt': fn_t('표 크기 — 행 x 열'),
	'editor.tableFormat': fn_t('행 x 열 형식으로 입력하세요. 예: 3x4'),
	'editor.tableRange': fn_t('1x1 부터 50x20 까지 넣을 수 있습니다.'),
	'editor.tableOnly': fn_t('표 안에서만 쓸 수 있습니다.'),
	'editor.imageFailed': fn_t('이미지를 본문에 넣지 못했습니다.'),
	'editor.imageName': fn_t('이미지'),
	'editor.imageTooBig': fn_t('{name} 은(는) 본문에 넣기에 너무 큽니다.'),
	'editor.imageTotalTooBig': fn_t('본문에 넣을 수 있는 이미지 용량({mb}MB)을 넘었습니다.')
};

function fn_editorMessage(key, params) {
	return (editorMessages[key] || key).replace(/\{(\w+)\}/g, function(all, name) {
		return params && name in params ? params[name] : all;
	});
}

// 본문 이미지를 서버에 저장하고 주소를 받는다
function fn_uploadEditorImage(file, name) {
	const data = new FormData();
	data.append("upload", file, name);
	return fetch("editorImageUpload", {method: "POST", body: data, headers: {"X-Requested-With": "XMLHttpRequest"}}).then(function(res) {
		if (res.status === 400) return res.json().then(function(result) {		// 올릴 수 없는 파일 (ErrorAdvice)
			fn_alert(result.message);
			throw new Error(result.message);
		});
		if (!res.ok) throw new Error(fn_t("이미지 업로드 실패: %s", res.status));
		return res.json();
	}).then(function(result) {
		return result.url;
	});
}

function fn_createEditor(id) {
	return LexicalEditor.ensure().then(function() {
		const textarea = document.getElementById(id);
		const shell = document.createElement("div");
		shell.className = "lx-shell";
		textarea.after(shell);
		editors[id] = LexicalEditor.mount(shell, {
			html: textarea.value,
			t: fn_editorMessage,
			uploadImage: fn_uploadEditorImage,
			onChange: function() { editors[id].changed = true; }
		});
		textarea.style.display = "none";
		fn_fitEditor(shell);
		return editors[id];
	}).catch(function(error) {		// 에디터를 띄우지 못하면 textarea를 그대로 쓴다
		console.error(error);
	});
}

// 별창에서 내용이 길어지면 별창 대신 에디터에 스크롤바가 생기도록, 다른 항목을 뺀 나머지 높이로 제한한다
function fn_fitEditor(shell) {
	if (!fn_isLayer()) return;

	const holder = shell.querySelector(".lx-holder");
	const page = document.getElementById("page-wrapper");
	const content = window.frameElement.parentElement;		// 별창의 .modal-content
	const header = content.querySelector(".modal-header");
	function fit() {
		const limit = parseFloat(parent.getComputedStyle(content).maxHeight) || content.offsetHeight;		// 모바일은 화면 전체 높이
		const room = limit - (content.offsetHeight - content.clientHeight) - header.offsetHeight;
		const others = page.offsetHeight - holder.offsetHeight;
		holder.style.maxHeight = Math.max(200, Math.floor(room - others) - 1) + "px";
	}
	// 화면 항목, 별창 제목, 브라우저 창의 크기가 바뀔 때마다 다시 맞춘다
	const observer = new ResizeObserver(fit);
	[page, header, content.closest(".layerPopup")].forEach(function(target) { observer.observe(target); });
	fit();
}

function fn_updateEditor(id) {
	// 고치지 않은 본문은 원본 그대로 저장한다 (에디터가 다루지 않는 서식이 사라지지 않도록)
	if (!editors[id] || !editors[id].changed) return;

	const html = editors[id].getHtml();
	const body = new DOMParser().parseFromString(html, "text/html").body;
	const empty = !body.textContent.trim() && !body.querySelector("img, table, hr");
	document.getElementById(id).value = empty ? "" : html;		// 빈 문단만 있으면 필수 입력 검사에 걸리도록
}
