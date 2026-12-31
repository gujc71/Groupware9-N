// lexicalEditor.js에서 window.LexicalBundle로 사용하는 묶음. 쓰는 것만 골라서 넣는다 (전체를 넣으면 크기가 두 배가 된다)
import {
	$applyNodeReplacement, $createParagraphNode, $createTextNode, $getNearestNodeFromDOMNode, $getNodeByKey, $getRoot, $getSelection,
	$isDecoratorNode, $isElementNode, $isParagraphNode, $isRangeSelection, $isRootOrShadowRoot, $isTextNode, $setSelection,
	CAN_REDO_COMMAND, CAN_UNDO_COMMAND, CLICK_COMMAND, COMMAND_PRIORITY_CRITICAL, COMMAND_PRIORITY_EDITOR, COMMAND_PRIORITY_LOW,
	DecoratorNode, FORMAT_ELEMENT_COMMAND, FORMAT_TEXT_COMMAND, INDENT_CONTENT_COMMAND, KEY_ENTER_COMMAND, KEY_SPACE_COMMAND,
	KEY_TAB_COMMAND, OUTDENT_CONTENT_COMMAND, PASTE_COMMAND, REDO_COMMAND, SELECTION_CHANGE_COMMAND, TextNode, UNDO_COMMAND, createEditor
} from "lexical";
import { $createHeadingNode, $createQuoteNode, $isHeadingNode, $isQuoteNode, HeadingNode, QuoteNode, registerRichText } from "@lexical/rich-text";
import {
	$insertList, $isListItemNode, $isListNode, INSERT_CHECK_LIST_COMMAND, INSERT_ORDERED_LIST_COMMAND, INSERT_UNORDERED_LIST_COMMAND,
	ListItemNode, ListNode, REMOVE_LIST_COMMAND, registerList
} from "@lexical/list";
import { $createCodeNode, $isCodeNode, CodeHighlightNode, CodeNode } from "@lexical/code";
import { registerCodeHighlighting } from "@lexical/code-prism";
import { $createAutoLinkNode, $isAutoLinkNode, $isLinkNode, $toggleLink, AutoLinkNode, LinkNode, TOGGLE_LINK_COMMAND } from "@lexical/link";
import { $generateHtmlFromNodes, $generateNodesFromDOM } from "@lexical/html";
import {
	$createTableNodeWithDimensions, $isTableCellNode, $isTableSelection, INSERT_TABLE_COMMAND, TableCellNode, TableNode, TableRowNode,
	applyTableHandlers
} from "@lexical/table";
import { createEmptyHistoryState, registerHistory } from "@lexical/history";
import { $dfs, $findMatchingParent, $getNearestNodeOfType, $insertNodeToNearestRoot, $wrapNodeInElement } from "@lexical/utils";
import { $getSelectionStyleValueForProperty, $patchStyleText, $setBlocksType } from "@lexical/selection";

export const core = {
	$applyNodeReplacement, $createParagraphNode, $createTextNode, $getNearestNodeFromDOMNode, $getNodeByKey, $getRoot, $getSelection,
	$isDecoratorNode, $isElementNode, $isParagraphNode, $isRangeSelection, $isRootOrShadowRoot, $isTextNode, $setSelection,
	CAN_REDO_COMMAND, CAN_UNDO_COMMAND, CLICK_COMMAND, COMMAND_PRIORITY_CRITICAL, COMMAND_PRIORITY_EDITOR, COMMAND_PRIORITY_LOW,
	DecoratorNode, FORMAT_ELEMENT_COMMAND, FORMAT_TEXT_COMMAND, INDENT_CONTENT_COMMAND, KEY_ENTER_COMMAND, KEY_SPACE_COMMAND,
	KEY_TAB_COMMAND, OUTDENT_CONTENT_COMMAND, PASTE_COMMAND, REDO_COMMAND, SELECTION_CHANGE_COMMAND, TextNode, UNDO_COMMAND, createEditor
};
export const rich = { $createHeadingNode, $createQuoteNode, $isHeadingNode, $isQuoteNode, HeadingNode, QuoteNode, registerRichText };
export const list = {
	$insertList, $isListItemNode, $isListNode, INSERT_CHECK_LIST_COMMAND, INSERT_ORDERED_LIST_COMMAND, INSERT_UNORDERED_LIST_COMMAND,
	ListItemNode, ListNode, REMOVE_LIST_COMMAND, registerList
};
export const code = { $createCodeNode, $isCodeNode, CodeHighlightNode, CodeNode, registerCodeHighlighting };
export const link = { $createAutoLinkNode, $isAutoLinkNode, $isLinkNode, $toggleLink, AutoLinkNode, LinkNode, TOGGLE_LINK_COMMAND };
export const html = { $generateHtmlFromNodes, $generateNodesFromDOM };
export const table = {
	$createTableNodeWithDimensions, $isTableCellNode, $isTableSelection, INSERT_TABLE_COMMAND, TableCellNode, TableNode, TableRowNode,
	applyTableHandlers
};
export const hist = { createEmptyHistoryState, registerHistory };
export const util = { $dfs, $findMatchingParent, $getNearestNodeOfType, $insertNodeToNearestRoot, $wrapNodeInElement };
export const sel = { $getSelectionStyleValueForProperty, $patchStyleText, $setBlocksType };
