import { useRef, useState } from 'react';
import type { KeyboardEvent, UIEvent } from 'react';
import { LANGUAGE_LABEL } from './ui';

interface Props {
  value: string;
  onChange: (v: string) => void;
  language: string;
  id?: string;
}

const INDENT = '    ';

/**
 * Dependency-free code editor: a textarea with line numbers. Tab indents; press Escape and then Tab to leave
 * the editor with the keyboard (WCAG 2.1.2, no keyboard trap).
 */
export function CodeEditor({ value, onChange, language, id = 'code-editor' }: Props) {
  const ta = useRef<HTMLTextAreaElement>(null);
  const gutter = useRef<HTMLDivElement>(null);
  const [trap, setTrap] = useState(true);
  const lineCount = Math.max(1, value.split('\n').length);

  const edit = (start: number, end: number, text: string, caretStart: number, caretEnd = caretStart) => {
    const next = value.slice(0, start) + text + value.slice(end);
    onChange(next);
    requestAnimationFrame(() => ta.current?.setSelectionRange(caretStart, caretEnd));
  };

  const onKeyDown = (e: KeyboardEvent<HTMLTextAreaElement>) => {
    const el = e.currentTarget;
    if (e.key === 'Escape') {
      setTrap(false);
      return;
    }
    if (e.key === 'Tab' && trap && !e.ctrlKey && !e.metaKey && !e.altKey) {
      e.preventDefault();
      const { selectionStart: s, selectionEnd: en } = el;
      if (e.shiftKey || s !== en) {
        // indent or outdent every selected line
        const lineStart = value.lastIndexOf('\n', s - 1) + 1;
        const block = value.slice(lineStart, en);
        const lines = block.split('\n');
        const out = lines.map((l) => (e.shiftKey ? l.replace(new RegExp(`^( {1,${INDENT.length}}|\\t)`), '') : INDENT + l));
        const text = out.join('\n');
        edit(lineStart, en, text, lineStart, lineStart + text.length);
      } else {
        edit(s, en, INDENT, s + INDENT.length);
      }
      return;
    }
    if (e.key === 'Enter' && !e.ctrlKey && !e.metaKey) {
      // keep the current line's indentation
      e.preventDefault();
      const { selectionStart: s, selectionEnd: en } = el;
      const lineStart = value.lastIndexOf('\n', s - 1) + 1;
      const indent = /^[ \t]*/.exec(value.slice(lineStart, s))?.[0] ?? '';
      const extra = /[{(\[:]\s*$/.test(value.slice(lineStart, s)) ? INDENT : '';
      const ins = '\n' + indent + extra;
      edit(s, en, ins, s + ins.length);
    }
  };

  const syncScroll = (e: UIEvent<HTMLTextAreaElement>) => {
    if (gutter.current) gutter.current.scrollTop = e.currentTarget.scrollTop;
  };

  return (
    <div className="editor">
      <div className="editor-bar">
        <span className="lang-label">{LANGUAGE_LABEL[language] ?? language}</span>
        <span className="muted small" id={`${id}-hint`}>
          {trap ? 'Tab indents. Press Esc, then Tab, to move focus out of the editor.' : 'Tab now moves focus. Type to indent again.'}
        </span>
      </div>
      <div className="editor-body">
        <div className="gutter" ref={gutter} aria-hidden="true">
          {Array.from({ length: lineCount }, (_, i) => (
            <div key={i}>{i + 1}</div>
          ))}
        </div>
        <textarea
          id={id}
          ref={ta}
          className="code-area"
          value={value}
          spellCheck={false}
          autoCapitalize="off"
          autoCorrect="off"
          wrap="off"
          aria-label={`${LANGUAGE_LABEL[language] ?? language} code editor`}
          aria-describedby={`${id}-hint`}
          onChange={(e) => {
            setTrap(true);
            onChange(e.target.value);
          }}
          onKeyDown={onKeyDown}
          onScroll={syncScroll}
          onFocus={() => setTrap(true)}
        />
      </div>
    </div>
  );
}
