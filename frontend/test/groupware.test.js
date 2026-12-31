// groupware.js의 도우미 중 화면이 없어도 확인할 수 있는 것
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import vm from "node:vm";

const js = path.join(import.meta.dirname, "../../src/main/webapp/js");
const context = {document: {currentScript: {nonce: ""}, readyState: "complete", addEventListener() {}}, addEventListener() {}, setInterval() {}, setTimeout() {}, URLSearchParams, URL, console};
context.window = context;
vm.runInNewContext(fs.readFileSync(path.join(js, "groupware.js"), "utf8") + fs.readFileSync(path.join(js, "mail.js"), "utf8"), context);
const plain = value => JSON.parse(JSON.stringify(value));

test("data-onclick의 인자를 해석한다", () => {
	const calls = [], el = {value: "v", dataset: {no: "7"}};
	context.fn_test = (...args) => { calls.push(args); return true; };
	const run = code => context.fn_runHandler(code, el, {target: el});
	assert.equal(run("fn_test()"), true);
	assert.equal(run("return fn_test('a, b', -3, true, null); return false"), false);
	run("fn_test(this, this.value, this.dataset.no, event.target.value)");
	run("fn_test('it\\'s')");
	assert.deepEqual(plain(calls), plain([[], ["a, b", -3, true, null], [el, "v", "7", "v"], ["it's"]]));
	assert.equal(run("return false"), false);
});

test("함수 호출이 아닌 코드는 실행하지 않는다", () => {
	let called = false;
	context.fn_test = () => { called = true; };
	for (const code of ["fn_test(); fn_test()", "fn_test(fn_test())", "fn_test('a' + 'b')", "window.fn_test()", "fn_test('a'b')", "fn_none()", "x = 1"]) {
		assert.throws(() => context.fn_runHandler(code, {}, {}), /실행할 수 없는/, code);
	}
	assert.equal(called, false);
});

test("textToHtml은 태그를 글자로 바꾸고 htmlToText로 되돌아온다", () => {
	const text = "<b a=\"1\" b='2'>&amp; 줄1\n줄2";
	const html = context.textToHtml(text);
	assert.doesNotMatch(html.replaceAll("<br>", ""), /[<>"' ]/);
	assert.equal(context.htmlToText(html), text);
});

test("화면의 data-on 속성은 모두 해석할 수 있다", () => {
	const jsp = path.join(js, "../WEB-INF/jsp");
	let count = 0;
	for (const name of fs.readdirSync(jsp, {recursive: true}).filter(name => /\.jspf?$/.test(name))) {
		const text = fs.readFileSync(path.join(jsp, name), "utf8");
		assert.doesNotMatch(text, /\s(?<!data-)on(click|change|input|submit|key\w+|load|error|mouse\w+|focus|blur)=["']|"javascript:/, name + ": CSP가 막는 인라인 이벤트입니다. data-on으로 쓰세요");
		assert.doesNotMatch(text, /<script>/, name + ": script에 nonce=\"${cspNonce}\"가 필요합니다");
		const plainText = text.replace(/<c:out [^>]*?value="[^"]*"[^>]*\/>|<s:message [^>]*\/>|\$\{[^}]*\}|<\/?c:if[^>]*>/g, "1");
		for (const [, code] of plainText.matchAll(/data-on\w+="([^"]*)"/g)) {
			count++;
			if (!/^return (true|false|1)$/.test(code)) assert.ok(context.fn_parseHandler(code), name + ": " + code);
		}
	}
	assert.ok(count > 250, "찾은 속성 " + count);
});
