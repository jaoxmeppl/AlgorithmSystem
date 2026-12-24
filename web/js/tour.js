import { button, h } from './dom.js';
import { recall, remember } from './storage.js';
import { keysWith, t } from './texts.js';

/** Short introduction. It opens by itself only on the first visit. */
export function showTour(always) {
  if (!always && recall('tour') === 'seen') {
    return;
  }
  const steps = keysWith('tour.');
  let index = 0;
  const count = h('p', { class: 'hint' });
  const text = h('p', { 'aria-live': 'polite' });
  const next = button('', () => {
    index += 1;
    if (index === steps.length) {
      dialog.close();
    } else {
      show();
    }
  }, 'primary');
  const dialog = h('dialog', { 'aria-label': t('ui.tour') }, h('div', { class: 'dialog-body' },
    h('h2', {}, t('ui.tour')), text, count,
    h('div', { class: 'button-row' }, next, button(t('ui.tourSkip'), () => dialog.close()))));
  const show = () => {
    text.textContent = t(`tour.${steps[index]}`);
    count.textContent = t('ui.tourCount', index + 1, steps.length);
    next.textContent = t(index === steps.length - 1 ? 'ui.tourDone' : 'ui.tourNext');
  };
  dialog.addEventListener('close', () => {
    remember('tour', 'seen');
    dialog.remove();
  });
  addEventListener('hashchange', () => dialog.close(), { once: true });
  document.body.append(dialog);
  show();
  dialog.showModal();
}
