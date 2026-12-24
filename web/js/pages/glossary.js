import { pageHead } from '../controls.js';
import { h } from '../dom.js';
import { keysWith, t } from '../texts.js';

export function render(main) {
  main.append(pageHead('glossary'), h('dl', { class: 'glossary' }, keysWith('glossary.').map((term) => h('div', {},
    h('dt', {}, t(`glossary.${term}`)), h('dd', {}, t(`glossaryText.${term}`))))));
}
