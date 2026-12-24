import { h } from '../dom.js';
import { t } from '../texts.js';

const MARKED = ['low', 'middle', 'current', 'found', 'high'];

/** Row of boxes for the searches. */
export function createArrayView() {
  const element = h('div', { class: 'boxes', role: 'img' });
  let boxes = [];

  return {
    element,
    show(step) {
      const { values, target } = step.state;
      if (boxes.length !== values.length) {
        boxes = values.map((value, index) => {
          const mark = h('span', { class: 'box-mark' });
          const box = h('div', { class: 'box' }, h('span', { class: 'box-value' }, value),
            h('span', { class: 'box-index' }, index), mark);
          return { box, mark };
        });
        element.replaceChildren(...boxes.map(({ box }) => box));
      }
      const roles = values.map(() => new Set());
      step.highlights.forEach(({ target: index, role }) => roles[Number(index)].add(role));
      boxes.forEach(({ box, mark }, index) => {
        const own = roles[index];
        box.classList.toggle('excluded', own.has('excluded'));
        box.classList.toggle('active', own.has('current') || own.has('middle'));
        box.classList.toggle('found', own.has('found'));
        mark.textContent = MARKED.filter((role) => own.has(role)).map((role) => t(`mark.${role}`)).join(' ');
      });
      element.setAttribute('aria-label', t('ui.arrayLabel', values.join(', '), target));
    },
  };
}
