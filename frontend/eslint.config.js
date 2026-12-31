// 화면의 JS와 JSP 안의 스크립트를 검사한다. 실행: npm run lint
import fs from "node:fs";
import path from "node:path";
import js from "@eslint/js";
import globals from "globals";

const webapp = path.join(import.meta.dirname, "../src/main/webapp");
const read = name => fs.readFileSync(path.join(webapp, name), "utf8");
const files = fs.readdirSync(webapp, {recursive: true}).map(name => name.replaceAll("\\", "/"));

// 화면끼리 전역 함수와 변수를 같이 쓰므로 어느 파일에든 있는 이름은 있는 것으로 본다. 첫 칸에서 시작하는 것만 전역이다 (module.js)
const names = files.filter(name => /\.jspf?$|^js\/[^/]*(?<!\.min)\.js$|sb-admin-2\.js$/.test(name))
	.flatMap(name => Array.from(read(name).matchAll(/^(?:async function|function|var)\s+([\w$]+)/gm), match => match[1]));

/**
 * JSP의 script를 꺼낸다. JSP 태그와 식은 길이가 같은 숫자나 공백으로 바꿔서 고칠 위치가 어긋나지 않게 한다.
 */
const moves = new Map();		// 파일 -> script마다 꺼낸 글의 위치에 더할 값
const blank = (text, first) => first + text.slice(1).replace(/[^\r\n]/g, " ");
const jsp = {
	meta: {name: "jsp"},
	supportsAutofix: true,
	preprocess(text, name) {
		const blocks = Array.from(text.matchAll(/(<script nonce=[^>]*>)([\s\S]*?)<\/script>/g));
		moves.set(name, []);
		return blocks.map((match, i) => {
			const start = match.index + match[1].length, lines = text.slice(0, start).split("\n").length - 1;
			moves.get(name).push(start - lines);
			const code = match[2].replace(/<%[\s\S]*?%>/g, tag => blank(tag, " "))
				.replace(/<\/?(c|fmt|s|fn|jsp):(\w+)(?:"[^"]*"|[^">])*>/g, (tag, lib, type) => blank(tag, /^(out|message|formatDate)$/.test(type) ? "1" : " "))
				.replace(/\$\{[^}]*\}/g, tag => blank(tag, "1"));
			// 앞부분을 빈 줄로 채워서 오류의 줄 번호를 JSP와 맞춘다
			return {text: "\n".repeat(lines) + code, filename: i + ".js"};
		});
	},
	postprocess(messages, name) {
		return messages.flatMap((list, i) => list.map(message => message.fix
			? {...message, fix: {...message.fix, range: message.fix.range.map(at => at + moves.get(name)[i])}} : message));
	}
};

const rules = {
	...js.configs.recommended.rules,
	"no-unused-vars": "off",			// 화면에서 부르는 전역 함수를 구분할 수 없다
	"no-constant-condition": "off",		// 서버가 채우는 조건
	"no-redeclare": ["error", {builtinGlobals: false}],
	"no-empty": ["error", {allowEmptyCatch: true}],
	"no-eval": "error",
	"no-implied-eval": "error",
	"no-script-url": "error",
	"prefer-const": ["error", {destructuring: "all"}],
	// 전역 변수는 본문을 떠날 때 해제하고 다시 선언할 수 있어야 하므로 var를 쓴다 (module.js). 함수 안에서는 쓰지 않는다
	"no-restricted-syntax": ["error", {selector: ":function VariableDeclaration[kind='var']", message: "함수 안에서는 let이나 const를 쓰세요."}],
	// 안내와 확인은 groupware.js의 함수를 쓴다
	"no-restricted-globals": ["error", "alert", "confirm", "prompt", "event"]
};
const languageOptions = {
	ecmaVersion: 2024, sourceType: "script",
	globals: {...globals.browser, bootstrap: "readonly", Chart: "readonly", Dexie: "readonly", DOMPurify: "readonly", mar10: "readonly", LexicalEditor: "readonly",
		...Object.fromEntries(names.map(name => [name, "writable"]))}
};
export default [
	{ignores: ["**/*.min.js", "**/*.bundle.js"]},
	{files: ["**/*.jsp", "**/*.jspf"], plugins: {jsp: {processors: {jsp}}}, processor: "jsp/jsp"},
	{files: ["**/*.js"], languageOptions, rules},
	{files: ["**/js/mailWorker.js"], languageOptions: {globals: {...globals.worker, PostalMime: "readonly"}}},
	{files: ["**/js/sw.js"], languageOptions: {globals: globals.serviceworker}}
];
