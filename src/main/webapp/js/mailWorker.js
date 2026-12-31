/**
 * 메일 원문(MIME)을 해석하는 Web Worker. 큰 첨부파일을 풀 때 화면이 멈추지 않도록 따로 실행한다. mail.js에서 사용한다.
 */
importScripts("postal-mime.min.js");

// 첨부파일의 내용을 ArrayBuffer로 맞춘다. 종류에 따라 ArrayBuffer, Uint8Array, 글자로 나온다
function toBuffer(content) {
	if (content instanceof ArrayBuffer) return content;
	if (ArrayBuffer.isView(content)) return content.buffer.slice(content.byteOffset, content.byteOffset + content.byteLength);
	return new TextEncoder().encode(String(content == null ? "" : content)).buffer;
}

// 주소 목록. 그룹 주소는 안에 있는 주소로 푼다
function toList(list) {
	return (list || []).flatMap(function(item) { return item.group ? toList(item.group) : item.address ? [{name: item.name || "", address: item.address}] : []; });
}

self.onmessage = async function(event) {
	try {
		const mail = await PostalMime.parse(event.data);
		const files = (mail.attachments || []).map(function(item) {
			return {
				filename: item.filename || (item.mimeType === "message/rfc822" ? "message.eml" : "attachment"),
				type: item.mimeType || "application/octet-stream",
				cid: (item.contentId || "").replace(/[<>]/g, ""),
				content: toBuffer(item.content)
			};
		});
		self.postMessage({mail: {
			subject: (mail.subject || "").replace(/\s+/g, " "), messageId: mail.messageId || "", date: mail.date || "",
			from: toList(mail.from ? [mail.from] : [])[0] || null, replyTo: toList(mail.replyTo),
			to: toList(mail.to), cc: toList(mail.cc), bcc: toList(mail.bcc),
			html: mail.html || "", text: mail.text || "", files: files
		}}, Array.from(new Set(files.map(function(file) { return file.content; }))));
	} catch (e) {
		self.postMessage({error: e.message || String(e)});
	}
};
