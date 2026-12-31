// 다국어: 화면과 서버의 한국어 문구가 모두 js/lang_en.js에 있는지 확인한다. 빠진 문구가 있으면 그 목록을 보여 준다
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import vm from "node:vm";

const main = path.join(import.meta.dirname, "../../src/main"), js = path.join(main, "webapp/js"), jsp = path.join(main, "webapp/WEB-INF/jsp");
const KOREAN = /[가-힣]/;
const context = {document: {currentScript: {nonce: ""}, readyState: "complete", addEventListener() {}}, addEventListener() {}, setInterval() {}, setTimeout() {}};
context.window = context;
vm.runInNewContext(fs.readFileSync(path.join(js, "lang_en.js"), "utf8") + fs.readFileSync(path.join(js, "groupware.js"), "utf8"), context);
const dict = context.langText;

const list = (dir, regex) => fs.readdirSync(dir, {recursive: true}).filter(name => regex.test(name)).map(name => [name.replaceAll("\\", "/"), fs.readFileSync(path.join(dir, name), "utf8").replaceAll("\r\n", "\n")]);
const unquote = text => text.replace(/\\(.)/gs, (all, char) => char === "n" ? "\n" : char);
const jspFiles = list(jsp, /\.jspf?$/).map(([name, text]) => [name, text.replace(/<%--[\s\S]*?--%>|<!--[\s\S]*?-->/g, "")]);
const jsFiles = list(js, /^(?!.*\.min\.js$)[^\\/]*\.js$/).filter(([name]) => name !== "lang_en.js" && name !== "sw.js");
// 스크립트의 주석을 지운다. 문자열과 정규식 안의 //는 그대로 둔다
const noComment = text => text.replace(/("(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)*')|\/(?![\/*])(?:\[(?:[^\]\\\n]|\\.)*\]|[^\/\n\\[]|\\.)+\/[gimsu]*(?=\s*[.,;)\]])|\/\/.*|\/\*[\s\S]*?\*\//g, "$1");
const missing = (keys, has = key => Object.hasOwn(dict, key)) => [...new Set(keys)].filter(key => KOREAN.test(key) && !has(key));

// t['문구'], t.f('문구 %s', 값), 그리고 화면에서 나눠 쓰는 목록: 값:문구,값:문구
function jspKeys(text) {
	const keys = Array.from(text.matchAll(/\bt(?:\.f\(|\[)'((?:[^'\\]|\\.)*)'/g), match => unquote(match[1])).filter(key => !key.endsWith("|"));
	for (const [, items, types, param] of text.matchAll(/<c:forTokens [^>]*?items="([^"]*)"|<c:set var="searchTypes" scope="request">([^<$]+)<|<jsp:param name="placeholder" value="([^"]*)"/g)) {
		if (param) keys.push(param);
		else if (items !== "일,월,화,수,목,금,토") keys.push(...(items || types).split(/[,:;=]/).filter(item => item !== "한국어"));
	}
	return keys;
}
const jsKeys = text => Array.from(text.matchAll(/\bfn_t\(("(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)*')/g), match => unquote(match[1].slice(1, -1))).filter(key => !key.endsWith("|"));

/**
 * 자바의 문자열. 이어 붙인 값은 %s로 바꾼다: "하루에 " + max + "건" -> 하루에 %s건
 */
function javaTexts(source) {
	const code = source.replace(/("(?:[^"\\\n]|\\.)*")|'(?:[^'\\]|\\.)'|\/\/.*|\/\*[\s\S]*?\*\//g, (all, str) => str || " "), ret = [];
	const literal = /"((?:[^"\\\n]|\\.)*)"/y;
	const operand = at => {		// 다음 +, 쉼표, 닫는 괄호 앞까지
		for (let depth = 0; at < code.length; at++) {
			const char = code[at];
			if (char === '"') { literal.lastIndex = at; literal.exec(code); at = literal.lastIndex - 1; }
			else if (char === "(") depth++;
			else if (char === ")" && --depth < 0 || !depth && /[+,;:?]/.test(char)) return at;
		}
		return at;
	};
	for (let at = code.indexOf('"'); at >= 0; at = code.indexOf('"', at)) {
		const start = at;
		let text = /\+\s*$/.test(code.slice(Math.max(0, at - 60), at)) ? "%s" : "";
		for (;;) {
			literal.lastIndex = at;
			const match = literal.exec(code);
			if (match) { text += unquote(match[1]); at = literal.lastIndex; }
			else { text += "%s"; at = operand(at); }
			const plus = /^\s*\+\s*/.exec(code.slice(at, at + 200));
			if (!plus) break;
			at += plus[0].length;
		}
		if (KOREAN.test(text)) ret.push([text, code.slice(code.lastIndexOf("\n", start) + 1, code.indexOf("\n", start))]);
	}
	return ret;
}
// 값이 앞뒤에 붙는 문장을 사전의 형식으로 맞춘다
const toKey = text => text.replace("{max}", "%s").replace(/^(님| [수거]| 마감)/, "%s$1").replace(/: $/, ": %s").replace(/(%s)+$/, "%s").replace(/\.%s$/, ".").trim();
// 화면에 표시하지 않는 것: 기록과 로그, 값의 비교, 메일 서버의 메일함 이름, 파일과 자료에 저장하는 글
const JAVA_SKIP = /insertAudit|LOG|\.contains\(|\.matches\(|List\.of\("(sent|trash|junk|drafts)|IllegalStateException|없는 파일입니다|X-WR-CALNAME|setSs(title|contents)|\+ "원"|"월화수목금토일"|"그룹웨어"|return "신청 "|" \(오류\)"|\? "" : "\(대결\)"|"보류" \+ suffix|TITLES|SAMPLE|createSheet/;

test("화면의 문구가 모두 사전에 있다", () => {
	assert.deepEqual(missing(jspFiles.flatMap(([, text]) => jspKeys(text).concat(jsKeys(text)))), []);
	assert.deepEqual(missing(jsFiles.flatMap(([, text]) => jsKeys(noComment(text)))), []);
	assert.deepEqual(missing(Array.from("일월화수목금토", day => "요일|" + day)), []);
});

test("서버의 안내와 알림이 모두 사전에 있다", () => {
	const texts = list(path.join(main, "java"), /(?<!Demo\w+|Lang)\.java$/).flatMap(([, text]) => javaTexts(text)).filter(([, line]) => !JAVA_SKIP.test(line)).map(([text]) => toKey(text));
	assert.ok(texts.length > 300, "찾은 문구 " + texts.length);
	assert.deepEqual(missing(texts, text => context.fn_tr(text) !== text), []);
});

test("화면에 번역하지 않은 문구가 없다", () => {
	const left = [];
	for (const [name, text] of jspFiles) {
		const rest = noComment(text.replace(/\bt(\.f\(|\[)'(?:[^'\\]|\\.)*'/g, "").replace(/<c:forTokens [^>]*>|<jsp:param [^>]*>|<c:set var="searchTypes"[^>]*>[^<]*|<c:param [^>]*>|fn:(split|substring)\('[^']*'|==\s*'[^']*'/g, ""))
			.replace(/\bfn_t\(("(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)*')|=== "메일"/g, "");
		left.push(...rest.split("\n").filter(line => KOREAN.test(line)).map(line => name + ": " + line.trim()));
	}
	for (const [name, text] of jsFiles) {
		const rest = noComment(text).replace(/\bfn_t\(("(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)*')|[=!]== "(메일|메신저|필독)"/g, "")
			.replace(/"@?전체"|"일월화수목금토"|"실행할 수 없는 이벤트: "|"\[(파일|공유)\] "|\/\^[^\n]*?\$\/s?\.test/g, "");
		left.push(...rest.split("\n").filter(line => KOREAN.test(line)).map(line => name + ": " + line.trim()));
	}
	assert.deepEqual(left, []);
});

test("번역의 형식이 맞다", () => {
	const holes = text => (text.match(/%(\d\$)?s/g) || []).length;
	for (const [key, text] of Object.entries(dict)) {
		assert.equal(holes(text), holes(key), key);
		assert.doesNotMatch(text.replace(/"[^"]*"/g, ""), KOREAN, key);
		// 화면의 속성과 스크립트 안에 넣으므로 원문에 없는 따옴표와 태그는 쓰지 않는다
		for (const char of "'\"<>") assert.ok(!text.includes(char) || key.includes(char), key + ": " + char);
	}
});

test("값이 들어간 문장을 번역한다", () => {
	assert.equal(context.fn_t("요일|일"), dict["요일|일"]);
	assert.equal(context.fn_t("없는 구분|없는 문구 %s", 3), "없는 문구 3");
	assert.equal(context.fn_tr("제목: 255자 이내로 입력해 주세요."), "Title: up to 255 characters.");
	assert.equal(context.fn_tr("업무가 완료되었습니다: 검토"), context.fn_t("업무가 완료되었습니다: %s", "검토"));		// 업무 이름은 그대로
	assert.equal(context.fn_tr("단계: 할 일 → 완료"), context.fn_t("%s: %s → %s", "Stage", "To do", "Completed"));
	assert.equal(context.fn_tr("사용자가 쓴 글"), "사용자가 쓴 글");
});
