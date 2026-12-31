/**
 * 외부 라이브러리를 src/main/webapp으로 복사하거나 묶는다.
 * 버전을 올릴 때: npm install <이름>@<버전> --save-exact → npm run build → 화면 확인. 서버가 파일 내용으로 주소를 만들므로 캐시는 신경 쓰지 않아도 된다.
 */
import fs from "node:fs";
import path from "node:path";
import { build } from "vite";

const root = import.meta.dirname;
const webapp = path.join(root, "../src/main/webapp");
const lib = (...names) => path.join(root, "node_modules", ...names);
const version = name => JSON.parse(fs.readFileSync(lib(name, "package.json"), "utf8")).version;

// 배포 파일이 이미 있는 것은 그대로 복사한다
const copies = {
	"bootstrap/dist/js/bootstrap.bundle.min.js": "css/sb-admin/bootstrap.bundle.min.js",
	"bootstrap/dist/css/bootstrap.min.css": "css/sb-admin/bootstrap.min.css",
	"@fortawesome/fontawesome-free/css/all.min.css": "css/fontawesome/css/all.min.css",
	"@fortawesome/fontawesome-free/webfonts": "css/fontawesome/webfonts",
	"@fortawesome/fontawesome-free/LICENSE.txt": "css/fontawesome/LICENSE.txt",
	"chart.js/dist/chart.umd.min.js": "js/chart.umd.min.js",
	"dexie/dist/dexie.min.js": "js/dexie.min.js",
	"dompurify/dist/purify.min.js": "js/purify.min.js",
	"wunderbaum/dist/wunderbaum.umd.min.js": "js/wunderbaum/wunderbaum.umd.min.js",
	"wunderbaum/dist/wunderbaum.css": "js/wunderbaum/wunderbaum.css"
};
for (const [from, to] of Object.entries(copies)) {
	if (fs.statSync(lib(from)).isDirectory()) fs.cpSync(lib(from), path.join(webapp, to), {recursive: true});
	else {		// 소스맵은 배포하지 않으므로 주소도 지운다
		const text = fs.readFileSync(lib(from), "utf8").replace(/\n?(\/\/|\/\*)# sourceMappingURL=.*$/s, "\n");
		fs.writeFileSync(path.join(webapp, to), text);
	}
}

// 일반 script와 Web Worker에서 쓰도록 전역 변수 하나로 묶는다
const bundles = [
	{entry: "src/lexical.js", name: "LexicalBundle", file: "js/lexical/lexical.bundle.js",
		banner: `/* Lexical ${version("lexical")} bundle (MIT), Prism ${version("prismjs")} (MIT) */`},
	{entry: "src/postal-mime.js", name: "PostalMime", file: "js/postal-mime.min.js",
		banner: `/*! postal-mime ${version("postal-mime")} | MIT-0 | https://github.com/postalsys/postal-mime */`}
];
for (const {entry, name, file, banner} of bundles) {
	await build({
		root, configFile: false, logLevel: "warn", publicDir: false,
		define: {"process.env.NODE_ENV": '"production"'},
		build: {
			outDir: path.join(webapp, path.dirname(file)), emptyOutDir: false, target: "es2022",
			lib: {entry: path.join(root, entry), name, formats: ["iife"], fileName: () => path.basename(file)},
			rollupOptions: {output: {postBanner: banner}}
		}
	});
	console.log(file, Math.round(fs.statSync(path.join(webapp, file)).size / 1024) + "KB");
}
