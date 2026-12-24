import { get, post, ServerGone } from '../api.js';
import { pageHead } from '../controls.js';
import { button, h } from '../dom.js';
import { t } from '../texts.js';

export function render(main) {
  const warning = h('p', { class: 'note', hidden: true }, t('ui.quit.benchmarkRunning'));
  const error = h('p', { class: 'error', role: 'alert' });
  const dialog = h('dialog', { 'aria-label': t('ui.quit.question') }, h('div', { class: 'dialog-body' },
    h('h2', {}, t('ui.quit.question')), h('p', {}, t('ui.quit.explain')), warning, error,
    h('div', { class: 'button-row' },
      button(t('ui.quit.confirm'), stop, 'danger'),
      button(t('ui.cancel'), () => dialog.close()))));

  async function ask() {
    try {
      warning.hidden = (await get('/api/meta')).running_benchmark === null;
      error.textContent = '';
      dialog.showModal();
    } catch (problem) {
      if (!(problem instanceof ServerGone)) {
        throw problem;
      }
    }
  }

  async function stop() {
    try {
      await post('/api/shutdown', {});
      dialog.close();
      document.getElementById('sidebar').remove();
      document.body.replaceChildren(h('div', { class: 'content final' }, h('main', { tabindex: -1 },
        h('div', { class: 'page-head' }, h('h1', {}, t('ui.quit.finalTitle')),
          h('p', { class: 'intro' }, t('ui.quit.finalText')), h('pre', { class: 'ascii' }, t('ui.startCommands'))))));
    } catch (problem) {
      if (problem instanceof ServerGone) {
        dialog.close();
      } else {
        error.textContent = problem.message;
      }
    }
  }

  main.append(pageHead('quit'), h('div', { class: 'button-row' }, button(t('ui.quit.button'), ask, 'primary')), dialog);
}
