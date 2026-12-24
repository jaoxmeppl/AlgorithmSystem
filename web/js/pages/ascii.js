import { get, post, ServerGone } from '../api.js';
import { copyButton, createForm, field, pageHead, randomInt, randomNumbers, readNumber, readNumbers, section, select,
  setOptions, textInput } from '../controls.js';
import { button, download, h } from '../dom.js';
import { createPlayer } from '../player.js';
import { t } from '../texts.js';

const TOPICS = {
  search: null, // filled from the list of algorithms
  sort: null,
  avl: ['avl-insert', 'avl-delete'],
  heap: ['heap-insert', 'heap-extract'],
  graph: ['bfs', 'dfs', 'dijkstra'],
};
const EXAMPLES = {
  search: ['3, 7, 11, 15, 19, 23, 27, 31, 35, 39', '31'],
  sort: ['29, 10, 14, 37, 13', ''],
  avl: ['50, 30, 70, 20, 40', '70'],
  heap: ['5, 3, 8, 1', ''],
};

export function render(main, { meta }) {
  const { limits } = meta;
  const names = new Map(meta.algorithms.map((algorithm) => [algorithm.id, algorithm.name]));
  const algorithmsOf = (topic) => TOPICS[topic]
    ?? meta.algorithms.filter((algorithm) => algorithm.category === topic).map((algorithm) => algorithm.id);
  let presets = [];
  let steps = [];

  const topic = field({ label: t('ui.ascii.topic'),
    input: select(Object.keys(TOPICS).map((id) => ({ value: id, label: t(`topic.${id}`) }))) });
  const algorithm = field({ label: t('ui.algorithm'), term: 'algorithmus', input: select([]) });
  const values = field({ label: t('ui.ascii.values'), wide: true, input: textInput('') });
  const target = field({ label: t('ui.search.target'), input: textInput(''),
    hint: t('ui.range', limits.value_min, limits.value_max) });
  const preset = field({ label: t('ui.graph.preset'), input: select([]) });
  const startNode = field({ label: t('ui.graph.start'), input: select([]) });
  const form = createForm({ algorithm, array: values, values, target, start: startNode });

  const diagram = h('pre', { class: 'ascii ascii-large', tabindex: 0, 'aria-label': t('ui.ascii') });
  const explanation = h('p', { class: 'explanation', 'aria-live': 'polite' });
  const player = createPlayer((index) => {
    diagram.textContent = steps[index].ascii;
    explanation.textContent = steps[index].explanation;
  });
  const wholeRun = () => steps.map((step) => `${step.ascii}\n${step.explanation}\n`).join(`\n${'-'.repeat(60)}\n\n`);
  const output = h('div', { class: 'stage', hidden: true }, diagram, player.element, explanation,
    h('div', { class: 'button-row' }, copyButton(t('ui.copyDiagram'), () => diagram.textContent),
      button(t('ui.ascii.save'), () => download(`${algorithm.input.value}.txt`, 'text/plain;charset=utf-8', wholeRun()))));
  const hint = h('p', { class: 'empty' }, t('ui.ascii.empty'));
  const legend = h('p', {});

  function showTopic() {
    const id = topic.input.value;
    setOptions(algorithm.input, algorithmsOf(id).map((value) => ({ value, label: names.get(value) })), 'binary');
    if (id !== 'graph') {
      [values.input.value, target.input.value] = EXAMPLES[id];
    }
    showFields();
  }

  function showFields() {
    const id = topic.input.value;
    const isGraph = id === 'graph';
    values.element.hidden = isGraph;
    target.element.hidden = !(id === 'search' || algorithm.input.value === 'avl-delete');
    target.element.querySelector('label').textContent = t(id === 'avl' ? 'ui.ascii.toDelete' : 'ui.search.target');
    preset.element.hidden = !isGraph;
    startNode.element.hidden = !isGraph;
    random.hidden = isGraph;
    legend.textContent = t(`legend.${id}`);
    form.clear();
  }

  function showPreset() {
    const chosen = presets.find((entry) => entry.id === preset.input.value);
    setOptions(startNode.input, chosen.graph.nodes.map(({ label }) => ({ value: label, label })), chosen.start);
  }

  async function runTrace() {
    const id = algorithm.input.value;
    if (topic.input.value === 'graph') {
      const chosen = presets.find((entry) => entry.id === preset.input.value);
      return post('/api/graph/trace',
        { graph: chosen.graph, algorithm: id, start: startNode.input.value, target: chosen.target });
    }
    const numbers = readNumbers(values.input.value, 'values');
    if (topic.input.value === 'search') {
      return post('/api/search/trace',
        { algorithm: id, array: numbers, target: readNumber(target.input.value, 'target') });
    }
    if (topic.input.value === 'sort') {
      return post('/api/sort/trace', { algorithm: id, array: numbers });
    }
    if (topic.input.value === 'avl') {
      const built = await post('/api/avl/operation', { operation: 'insert', tree: [], inserted: [], values: numbers });
      return id === 'avl-insert' ? built : post('/api/avl/operation', { operation: 'delete', tree: built.tree,
        inserted: built.inserted, values: [readNumber(target.input.value, 'target')] });
    }
    const built = await post('/api/heap/operation', { operation: 'insert', heap: [], values: numbers });
    return id === 'heap-insert' ? built : post('/api/heap/operation', { operation: 'extract', heap: built.heap });
  }

  let request = 0;
  const build = (play) => form.run(async () => {
    player.pause();
    request += 1;
    const own = request;
    const result = await runTrace();
    if (own === request && main.contains(output)) {
      ({ steps } = result);
      hint.hidden = true;
      output.hidden = false;
      player.load(steps.length, play);
    }
  });
  const start = button(t('ui.visualize'), () => build(true), 'primary');
  const random = button(t('ui.random'), () => {
    const numbers = randomNumbers(10, 1, 99);
    values.input.value = (topic.input.value === 'search' ? numbers.sort((a, b) => a - b) : numbers).join(', ');
    target.input.value = numbers[randomInt(0, numbers.length - 1)];
    build(false);
  });

  const rebuildAfter = (update) => () => {
    update();
    build(false);
  };
  topic.input.addEventListener('change', rebuildAfter(showTopic));
  algorithm.input.addEventListener('change', rebuildAfter(showFields));
  preset.input.addEventListener('change', rebuildAfter(showPreset));
  for (const entry of [values, target, startNode]) {
    entry.input.addEventListener('change', () => build(false));
  }
  showTopic();
  main.append(pageHead('ascii'), h('div', { class: 'input-area' },
    h('div', { class: 'fields' }, topic.element, algorithm.element, preset.element, startNode.element,
      values.element, target.element),
    h('div', { class: 'button-row' }, start, random), form.general),
  hint, output, section(t('ui.legend'), legend));
  build(false);

  get('/api/graph/presets').then((list) => {
    presets = list;
    setOptions(preset.input, presets.map(({ id, name }) => ({ value: id, label: name })));
    showPreset();
  }).catch((error) => {
    if (!(error instanceof ServerGone)) {
      throw error;
    }
  });
  return player.dispose;
}
