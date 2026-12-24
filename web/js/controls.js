import { ApiError, ServerGone } from './api.js';
import { button, h, uniqueId } from './dom.js';
import { t } from './texts.js';

/** Small question mark that explains a technical term by click or keyboard. */
export function termHelp(term) {
  const id = uniqueId('term');
  const text = h('span', { class: 'term-text', id, role: 'note', hidden: true }, t(`glossaryText.${term}`));
  const toggle = h('button', {
    type: 'button', class: 'term-button', 'aria-expanded': 'false', 'aria-controls': id,
    'aria-label': t('ui.explainTerm', t(`glossary.${term}`)),
  }, '?');
  const show = (visible) => {
    text.hidden = !visible;
    toggle.setAttribute('aria-expanded', String(visible));
  };
  toggle.addEventListener('click', () => show(text.hidden));
  toggle.addEventListener('blur', () => show(false));
  toggle.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      show(false);
    }
  });
  return h('span', { class: 'term' }, toggle, text);
}

/** Label, input, hint and a place for an error message next to the input. */
export function field({ label, input, hint, term, wide }) {
  const id = uniqueId('field');
  input.id = id;
  const error = h('p', { class: 'error', id: `${id}-error`, hidden: true });
  const describedBy = [`${id}-error`];
  const parts = [h('span', { class: 'label-row' }, h('label', { for: id }, label), term ? termHelp(term) : null), input];
  if (hint) {
    parts.push(h('p', { class: 'hint', id: `${id}-hint` }, hint));
    describedBy.push(`${id}-hint`);
  }
  input.setAttribute('aria-describedby', describedBy.join(' '));
  return {
    element: h('div', { class: wide ? 'field wide' : 'field' }, parts, error),
    input,
    setError(message) {
      error.textContent = message ?? '';
      error.hidden = !message;
      input.toggleAttribute('aria-invalid', false);
      if (message) {
        input.setAttribute('aria-invalid', 'true');
      }
    },
  };
}

export function textInput(value) {
  const input = h('input', { type: 'text', autocomplete: 'off', spellcheck: 'false' });
  input.value = value;
  return input;
}

export function numberInput(value, min, max) {
  const input = h('input', { type: 'number', min, max, step: 1 });
  input.value = value;
  return input;
}

export function select(options, value) {
  const input = h('select', {}, options.map((option) => h('option', { value: option.value }, option.label)));
  if (value !== undefined) {
    input.value = value;
  }
  return input;
}

export function setOptions(input, options, value) {
  input.replaceChildren(...options.map((option) => h('option', { value: option.value }, option.label)));
  if (options.some((option) => option.value === value)) {
    input.value = value;
  }
}

export function checkbox(label, checked, onchange) {
  const input = h('input', { type: 'checkbox', onchange });
  input.checked = checked;
  return { element: h('label', { class: 'check' }, input, label), input };
}

/** Wrong text in an input, found before anything is sent. */
export class InputError extends Error {
  constructor(fieldName, message) {
    super(message);
    this.field = fieldName;
  }
}

export function readNumbers(text, fieldName) {
  const parts = text.split(/[\s,;]+/).filter((part) => part !== '');
  if (parts.length === 0 || parts.some((part) => !/^[-+]?\d{1,9}$/.test(part))) {
    throw new InputError(fieldName, t('ui.onlyNumbers'));
  }
  return parts.map(Number);
}

export function readNumber(text, fieldName) {
  if (!/^\s*[-+]?\d{1,10}\s*$/.test(text)) {
    throw new InputError(fieldName, t('ui.oneNumber'));
  }
  return Number(text);
}

/**
 * Collects the fields of a form and shows errors next to the input that caused them.
 * The keys are the field names used by the server.
 */
export function createForm(fields) {
  const general = h('p', { class: 'error', role: 'alert', hidden: true });
  const clear = () => {
    Object.values(fields).forEach((entry) => entry.setError(null));
    general.hidden = true;
  };
  return {
    general,
    clear,
    /** Runs an action and turns every expected error into a message. */
    async run(action) {
      clear();
      try {
        await action();
        return true;
      } catch (error) {
        if (error instanceof ServerGone) {
          return false;
        }
        if (!(error instanceof ApiError || error instanceof InputError)) {
          throw error;
        }
        const entry = fields[error.field];
        if (entry) {
          entry.setError(error.message);
          entry.input.focus();
        } else {
          general.textContent = error.message;
          general.hidden = false;
        }
        return false;
      }
    },
  };
}

export function randomInt(min, max) {
  return min + Math.floor(Math.random() * (max - min + 1));
}

/** Different random numbers in random order. */
export function randomNumbers(count, min, max) {
  const numbers = new Set();
  while (numbers.size < count) {
    numbers.add(randomInt(min, max));
  }
  return [...numbers];
}

export function copyButton(label, content) {
  const copy = button(label, async () => {
    try {
      await navigator.clipboard.writeText(content());
      copy.textContent = t('ui.copied');
    } catch {
      copy.textContent = t('ui.copyFailed');
    }
    setTimeout(() => { copy.textContent = label; }, 1800);
  });
  return copy;
}

export function pageHead(id) {
  return h('div', { class: 'page-head' },
    button(t('ui.toOverview'), () => { location.hash = '#/'; }, 'back'),
    h('h1', {}, t(`page.${id}.title`)),
    h('p', { class: 'intro' }, t(`page.${id}.intro`)),
    h('p', { class: 'purpose' }, t(`page.${id}.purpose`)));
}

export function section(title, ...children) {
  return h('section', { class: 'panel' }, h('h2', {}, title), children);
}
