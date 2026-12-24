import { button, h } from '../dom.js';
import { t } from '../texts.js';
import { showTour } from '../tour.js';

export function render(main, { menu }) {
  main.append(
    h('div', { class: 'page-head' },
      h('h1', {}, t('page.home.title')),
      h('p', { class: 'intro' }, t('page.home.intro')),
      h('p', { class: 'purpose' }, t('page.home.purpose'))),
    h('ol', { class: 'menu-list' }, menu.map((id, i) => h('li', {}, h('a', { href: `#/${id}` },
      h('span', { class: 'menu-number' }, i + 1),
      h('span', { class: 'menu-name' }, t(`menu.${id}`)),
      h('span', { class: 'menu-text' }, t(`menuText.${id}`)))))),
    h('p', { class: 'purpose' }, t('page.home.quitHint')),
    h('div', { class: 'button-row' }, button(t('ui.tourAgain'), () => showTour(true))));
}
