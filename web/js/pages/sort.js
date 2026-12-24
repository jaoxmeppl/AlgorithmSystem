import { post } from '../api.js';
import { createForm, field, pageHead, select } from '../controls.js';
import { button, h } from '../dom.js';
import { createSortView } from '../draw/bars.js';
import { createSmallTree } from '../draw/tree.js';
import { createStage } from '../stage.js';
import { t } from '../texts.js';
import { createValueInput } from '../values.js';

export function render(main, { meta, choice }) {
  const algorithms = meta.algorithms.filter((algorithm) => algorithm.category === 'sort');
  const options = algorithms.map(({ id, name }) => ({ value: id, label: name }));
  const info = (id) => algorithms.find((algorithm) => algorithm.id === id);
  const stage = createStage(undefined, t('ui.view.bars'));
  const algorithm = field({ label: t('ui.algorithm'), term: 'algorithmus', input: select(options, choice ?? 'bubble') });
  const second = field({ label: t('ui.secondAlgorithm'), input: select([{ value: '', label: t('ui.none') }, ...options]) });
  const description = h('p', { class: 'wide' });
  const values = createValueInput(meta.limits, t('ui.sort.example'), ({ random }) => form.run(async () => {
    random?.();
    await build(false);
  }));
  const form = createForm({ algorithm, ...values.fields });
  let request = 0;

  /** Asks Java for all steps of the numbers in the input field. */
  async function build(play) {
    stage.pause();
    const array = values.read();
    request += 1;
    const own = request;
    const ids = [algorithm.input.value, second.input.value].filter(Boolean);
    const results = await Promise.all(ids.map((id) => post('/api/sort/trace', { algorithm: id, array })));
    if (own === request && main.contains(stage.element)) { // a newer request replaces this one
      stage.load(results.map((result) => ({
        view: createSortView(result.algorithm, createSmallTree), steps: result.steps, info: info(result.algorithm),
      })), play);
    }
  }

  const change = () => {
    description.textContent = info(algorithm.input.value).idea;
    form.run(() => build(false));
  };
  algorithm.input.addEventListener('change', change);
  second.input.addEventListener('change', change);

  main.append(pageHead('sort'), h('div', { class: 'input-area' },
    h('div', { class: 'fields' }, algorithm.element, second.element, description, values.elements),
    h('div', { class: 'button-row' }, button(t('ui.visualize'), () => form.run(() => build(true)), 'primary'), values.button),
    form.general), stage.element);
  change();
  return () => {
    values.dispose();
    stage.dispose();
  };
}
