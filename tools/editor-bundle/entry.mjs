// s2.editor.js 가 쓰는 Tiptap 구성 — MIT 확장만 넣는다(유료 Pro·플랫폼 확장은 쓰지 않음).
// StarterKit: 문단·굵게·기울임·밑줄·취소선·소제목·목록·인용·코드·가로줄·링크·되돌리기·마크다운식 단축 입력
export { Editor, Extension, Node, Mark, mergeAttributes } from '@tiptap/core';
export { StarterKit } from '@tiptap/starter-kit';
export { Image } from '@tiptap/extension-image';
export { Placeholder, CharacterCount } from '@tiptap/extensions';
export { TextSelection } from '@tiptap/pm/state';
