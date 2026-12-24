import { post } from '../api.js';
import { createForm, field, InputError, pageHead, randomInt, randomNumbers, readNumber, readNumbers, select, textInput }
  from '../controls.js';
import { button, h } from '../dom.js';
import { createArrayView } from '../draw/array.js';
import { createStage } from '../stage.js';
import { t } from '../texts.js';

const isSorted = (values) => values.every((value, i) => i === 0 || values[i - 1] <= value);
const ascending = (values) => [...values].sort((a, b) => a - b);

export function render(main, { meta, choice }) {
  const { limits } = meta;
  const algorithms = meta.algorithms.filter((algorithm) => algorithm.category === 'search');
  const options = algorithms.map(({ id, name }) => ({ value: id, label: name }));
  const info = (id) => algorithms.find((algorithm) => algorithm.id === id);
  const stage = createStage();

  const algorithm = field({ label: t('ui.algorithm'), term: 'algorithmus', input: select(options, choice ?? 'binary') });
  const second = field({ label: t('ui.secondAlgorithm'), hint: t('ui.search.compareHint'),
    input: select([{ value: '', label: t('ui.none') }, ...options]) });
  const array = field({ label: t('ui.search.values'), term: 'array', wide: true, input: textInput(t('ui.search.example')),
    hint: t('ui.search.valuesHint', limits.array_size, limits.value_min, limits.value_max) });
  const target = field({ label: t('ui.search.target'), input: textInput('31'),
    hint: t('ui.range', limits.value_min, limits.value_max) });
  const size = field({ label: t('ui.search.size'),
    input: h('input', { type: 'range', min: 1, max: limits.array_size, value: 12 }) });
  const description = h('p', { class: 'wide' });
  const form = createForm({ algorithm, array, target });
  const sort = button(t('ui.search.sort'), () => {
    form.run(async () => {
      array.input.value = ascending(readNumbers(array.input.value, 'array')).join(', ');
      update();
      await start();
    });
  });

  const chosen = () => [algorithm.input.value, second.input.value].filter(Boolean);

  function update() {
    const { idea, requirement } = info(algorithm.input.value);
    description.textContent = t('ui.search.description', idea, requirement);
    size.element.querySelector('label').textContent = t('ui.search.sizeValue', size.input.value);
    run.textContent = t(second.input.value ? 'ui.compare' : 'ui.start');
    let values = [];
    try {
      values = readNumbers(array.input.value, 'array');
    } catch {
      // The message appears when the user starts the search
    }
    sort.hidden = isSorted(values) || !chosen().some((id) => info(id).needs_sorted);
  }

  /** Runs one or two searches on the same data. */
  async function start() {
    const values = readNumbers(array.input.value, 'array');
    if (target.input.value.trim() === '') {
      throw new InputError('target', t('ui.search.noTarget'));
    }
    const wanted = readNumber(target.input.value, 'target');
    const results = await Promise.all(chosen().map((id) => post('/api/search/trace',
      { algorithm: id, array: values, target: wanted })));
    if (main.contains(stage.element)) {
      stage.load(results.map((result) => ({
        view: createArrayView(), steps: result.steps, info: info(result.algorithm),
      })));
    }
  }

  function pickTarget(hit) {
    form.run(async () => {
      const values = readNumbers(array.input.value, 'array');
      let wanted = values[randomInt(0, values.length - 1)];
      while (!hit && values.includes(wanted)) {
        wanted = randomInt(Math.max(limits.value_min, Math.min(...values) - 5), Math.min(limits.value_max, Math.max(...values) + 5));
      }
      target.input.value = wanted;
    });
  }

  function randomise() {
    const values = randomNumbers(Number(size.input.value), 0, 99);
    array.input.value = (chosen().some((id) => info(id).needs_sorted) ? ascending(values) : values).join(', ');
    target.input.value = values[randomInt(0, values.length - 1)];
    form.clear();
    update();
  }

  const run = button(t('ui.start'), () => form.run(start), 'primary');
  [algorithm, second, array, size].forEach((entry) => entry.input.addEventListener('input', update));
  update();

  main.append(pageHead('search'), h('div', { class: 'input-area' },
    h('div', { class: 'fields' }, algorithm.element, second.element, description, array.element, target.element, size.element),
    h('div', { class: 'button-row' }, run, sort, button(t('ui.random'), randomise),
      button(t('ui.search.hit'), () => pickTarget(true)), button(t('ui.search.miss'), () => pickTarget(false))),
    form.general), stage.element);
  stage.clear(t('ui.search.empty'));
  return stage.dispose;
}
