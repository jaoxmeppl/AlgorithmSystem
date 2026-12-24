import { post } from '../api.js';
import { createForm, field, InputError, pageHead, randomInt, readNumber, select, textInput } from '../controls.js';
import { button, h } from '../dom.js';
import { createSearchView, plainModel } from '../draw/bars.js';
import { createStage } from '../stage.js';
import { t } from '../texts.js';
import { ascending, createValueInput, isSorted } from '../values.js';

const PAUSE_BEFORE_SORTING = 700;
const SORTING_TIME = 800;

export function render(main, { meta, choice }) {
  const { limits } = meta;
  const algorithms = meta.algorithms.filter((algorithm) => algorithm.category === 'search');
  const options = algorithms.map(({ id, name }) => ({ value: id, label: name }));
  const info = (id) => algorithms.find((algorithm) => algorithm.id === id);
  const stage = createStage(undefined, t('ui.view.bars'));

  const algorithm = field({ label: t('ui.algorithm'), term: 'algorithmus', input: select(options, choice ?? 'binary') });
  const second = field({ label: t('ui.secondAlgorithm'), hint: t('ui.search.compareHint'),
    input: select([{ value: '', label: t('ui.none') }, ...options]) });
  const target = field({ label: t('ui.search.target'), input: textInput('31'),
    hint: t('ui.range', limits.value_min, limits.value_max) });
  const description = h('p', { class: 'wide' });
  const values = createValueInput(limits, t('ui.search.example'), ({ random }) => form.run(async () => {
    if (random) {
      const numbers = random();
      target.input.value = numbers[randomInt(0, numbers.length - 1)];
      if (needsSorted() && !isSorted(numbers)) {
        await sortVisibly(numbers);
        return;
      }
    }
    await build(false);
  }));
  const form = createForm({ algorithm, target, ...values.fields });
  const sort = button(t('ui.search.sort'), () => form.run(() => sortVisibly(values.read())));
  let request = 0;

  const chosen = () => [algorithm.input.value, second.input.value].filter(Boolean);
  const needsSorted = () => chosen().some((id) => info(id).needs_sorted);
  const showSortButton = () => {
    let numbers = [];
    try {
      numbers = values.read();
    } catch (error) {
      if (!(error instanceof InputError)) {
        throw error;
      }
    }
    sort.hidden = !needsSorted() || isSorted(numbers);
  };

  /** Moves the bars into order in front of the user, then prepares the search. */
  async function sortVisibly(numbers) {
    stage.pause();
    request += 1;
    const own = request;
    const view = createSearchView('');
    stage.clear(h('div', {}, view.element, h('p', { class: 'explanation', role: 'status' }, t('ui.search.sorting'))));
    const model = plainModel(numbers);
    view.draw(model);
    const wait = (time) => new Promise((resolve) => { setTimeout(resolve, time); });
    await wait(PAUSE_BEFORE_SORTING);
    if (own !== request || !main.contains(stage.element)) {
      return;
    }
    const order = [...model.items].sort((a, b) => a.value - b.value || a.id - b.id);
    order.forEach((item, slot) => { item.slot = slot; });
    view.draw(model, SORTING_TIME);
    values.write(ascending(numbers));
    await wait(SORTING_TIME + 200);
    if (own === request) {
      await build(false);
    }
  }

  /** Asks Java for all steps of one or two searches on the numbers in the input field. */
  async function build(play) {
    stage.pause();
    showSortButton();
    const array = values.read();
    if (target.input.value.trim() === '') {
      throw new InputError('target', t('ui.search.noTarget'));
    }
    const wanted = readNumber(target.input.value, 'target');
    request += 1;
    const own = request;
    const results = await Promise.all(chosen().map((id) => post('/api/search/trace', { algorithm: id, array, target: wanted })));
    if (own === request && main.contains(stage.element)) {
      stage.load(results.map((result) => ({
        view: createSearchView(result.algorithm), steps: result.steps, info: info(result.algorithm),
      })), play);
    }
  }

  function pickTarget(hit) {
    form.run(async () => {
      const numbers = values.read();
      let wanted = numbers[randomInt(0, numbers.length - 1)];
      while (!hit && numbers.includes(wanted)) {
        wanted = randomInt(Math.max(limits.value_min, Math.min(...numbers) - 5), Math.min(limits.value_max, Math.max(...numbers) + 5));
      }
      target.input.value = wanted;
      await build(false);
    });
  }

  function change() {
    const { idea, requirement } = info(algorithm.input.value);
    description.textContent = t('ui.search.description', idea, requirement);
    form.run(() => build(false));
  }
  algorithm.input.addEventListener('change', change);
  second.input.addEventListener('change', change);
  target.input.addEventListener('change', () => form.run(() => build(false)));

  main.append(pageHead('search'), h('div', { class: 'input-area' },
    h('div', { class: 'fields' }, algorithm.element, second.element, description, values.elements, target.element),
    h('div', { class: 'button-row' }, button(t('ui.visualize'), () => form.run(() => build(true)), 'primary'), sort, values.button,
      button(t('ui.search.hit'), () => pickTarget(true)), button(t('ui.search.miss'), () => pickTarget(false))),
    form.general), stage.element);
  change();
  return () => {
    request += 1;
    values.dispose();
    stage.dispose();
  };
}
