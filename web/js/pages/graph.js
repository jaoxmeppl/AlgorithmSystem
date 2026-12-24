import { get, post, ServerGone } from '../api.js';
import { checkbox, createForm, field, InputError, numberInput, pageHead, section, select, setOptions, textInput }
  from '../controls.js';
import { button, download, h } from '../dom.js';
import { createGraphView, freePlace } from '../draw/graph.js';
import { createStage } from '../stage.js';
import { t } from '../texts.js';

const LABEL = /^[\p{L}0-9]{1,3}$/u;
const byName = (a, b) => (a < b ? -1 : 1);

export function render(main, { meta, choice }) {
  const { limits } = meta;
  const algorithms = meta.algorithms.filter((algorithm) => algorithm.category === 'graph');
  const options = algorithms.map(({ id, name }) => ({ value: id, label: name }));
  const info = (id) => algorithms.find((algorithm) => algorithm.id === id);
  let presets = [];
  let graph = { directed: false, nodes: [], edges: [] };
  let selected = null;
  let still = null;
  const stage = createStage();

  // ---------------------------------------------------------------- running

  const preset = field({ label: t('ui.graph.preset'), input: select([]) });
  const algorithm = field({ label: t('ui.algorithm'), input: select(options, choice ?? 'dijkstra') });
  const second = field({ label: t('ui.secondAlgorithm'), input: select([{ value: '', label: t('ui.none') }, ...options]) });
  const start = field({ label: t('ui.graph.start'), term: 'graph', input: select([]) });
  const target = field({ label: t('ui.graph.target'), input: select([]) });
  const form = createForm({ algorithm, start, target });
  const warning = h('p', { class: 'note' }, t('ui.graph.dfsWarning'));

  const ends = () => ({ start: start.input.value, target: target.input.value });
  const trace = (id, from = start.input.value, to = target.input.value) => post('/api/graph/trace',
    { graph, algorithm: id, start: from, ...(to ? { target: to } : {}) });

  const run = button(t('ui.visualize'), () => form.run(async () => {
    const ids = [algorithm.input.value, second.input.value].filter(Boolean);
    const results = await Promise.all(ids.map((id) => trace(id)));
    if (main.contains(stage.element)) {
      const snapshot = structuredClone(graph); // later editing must not change a running demo
      stage.load(results.map((result) => ({
        view: createGraphView(snapshot, result.algorithm, ends()), steps: result.steps, info: info(result.algorithm),
      })));
    }
  }), 'primary');

  function showAlgorithm() {
    warning.hidden = ![algorithm.input.value, second.input.value].includes('dfs');
  }

  // ---------------------------------------------------------------- editing

  const nodeSelect = field({ label: t('ui.graph.node'), term: 'knoten', input: select([]) });
  const label = field({ label: t('ui.graph.name'), input: textInput(''), hint: t('ui.graph.nameHint') });
  const x = field({ label: t('ui.graph.x', limits.graph_width), input: numberInput(500, 0, limits.graph_width) });
  const y = field({ label: t('ui.graph.y', limits.graph_height), input: numberInput(300, 0, limits.graph_height) });
  const nodeForm = createForm({ label, x, y, node: nodeSelect });
  const from = field({ label: t('ui.graph.from'), input: select([]) });
  const to = field({ label: t('ui.graph.to'), input: select([]) });
  const weight = field({ label: t('ui.graph.weight'), term: 'gewicht',
    input: numberInput(1, limits.graph_weight_min, limits.graph_weight_max),
    hint: t('ui.range', limits.graph_weight_min, limits.graph_weight_max) });
  const edgeForm = createForm({ edge: from, weight });
  const directed = checkbox(t('ui.graph.directed'), false, () => {
    edgeForm.run(() => {
      const pairs = graph.edges.map((edge) => [edge.from, edge.to].sort(byName).join('-'));
      if (!directed.input.checked && new Set(pairs).size < pairs.length) {
        directed.input.checked = true;
        throw new InputError('edge', t('ui.graph.oppositeEdges'));
      }
      graph.directed = directed.input.checked;
      changed();
    });
  });
  const edgeTable = h('div', { class: 'scroll-box edge-list' });
  const neighbours = h('div', { class: 'scroll-box' });
  const fileInput = h('input', { type: 'file', accept: '.json,application/json', hidden: true });
  const fileError = h('p', { class: 'error', role: 'alert' });

  function readLabel(own) {
    const text = label.input.value.trim();
    if (!LABEL.test(text) || graph.nodes.some((node) => node.label === text && node !== own)) {
      throw new InputError('label', t('error.label'));
    }
    return text;
  }

  function readPlace(entry, name, max) {
    const value = Number(entry.input.value);
    if (entry.input.value === '' || !Number.isInteger(value) || value < 0 || value > max) {
      throw new InputError(name, t('error.position', limits.graph_width, limits.graph_height));
    }
    return value;
  }

  function readWeight(input) {
    const value = Number(input.value);
    if (value < 0) {
      throw new InputError('weight', t('error.negativeWeight'));
    }
    if (input.value === '' || !Number.isInteger(value) || value > limits.graph_weight_max) {
      throw new InputError('weight', t('error.weight', limits.graph_weight_min, limits.graph_weight_max));
    }
    return value;
  }

  const currentNode = () => {
    const node = graph.nodes.find((entry) => entry.label === nodeSelect.input.value);
    if (!node) {
      throw new InputError('node', t('error.start'));
    }
    return node;
  };

  const addNode = () => nodeForm.run(() => {
    if (graph.nodes.length >= limits.graph_nodes) {
      throw new InputError('label', t('error.nodeCount', limits.graph_nodes));
    }
    const node = { label: readLabel(null), x: readPlace(x, 'x', limits.graph_width), y: readPlace(y, 'y', limits.graph_height) };
    Object.assign(node, freePlace(graph.nodes, node)); // never on top of another node
    graph.nodes.push(node);
    selected = node.label;
    changed();
  });

  const changeNode = () => nodeForm.run(() => {
    const node = currentNode();
    const name = readLabel(node);
    const place = { x: readPlace(x, 'x', limits.graph_width), y: readPlace(y, 'y', limits.graph_height) };
    graph.edges.forEach((edge) => {
      edge.from = edge.from === node.label ? name : edge.from;
      edge.to = edge.to === node.label ? name : edge.to;
    });
    const chosen = [start, target].map((entry) => (entry.input.value === node.label ? name : entry.input.value));
    Object.assign(node, freePlace(graph.nodes, node, place.x, place.y), { label: name });
    selected = name;
    changed(...chosen);
  });

  const deleteNode = () => nodeForm.run(() => {
    const node = currentNode();
    if (graph.nodes.length === 1) {
      throw new InputError('node', t('error.nodeCount', limits.graph_nodes));
    }
    graph.nodes = graph.nodes.filter((entry) => entry !== node);
    graph.edges = graph.edges.filter((edge) => edge.from !== node.label && edge.to !== node.label);
    selected = null;
    changed();
  });

  const addEdge = () => edgeForm.run(() => {
    const edge = { from: from.input.value, to: to.input.value, weight: readWeight(weight.input) };
    if (edge.from === edge.to) {
      throw new InputError('edge', t('error.edgeEnds'));
    }
    const same = (other) => other.from === edge.from && other.to === edge.to
      || !graph.directed && other.from === edge.to && other.to === edge.from;
    if (graph.edges.some(same)) {
      throw new InputError('edge', t('error.duplicateEdge', `${edge.from}-${edge.to}`));
    }
    if (graph.edges.length >= limits.graph_edges) {
      throw new InputError('edge', t('error.edgeCount', limits.graph_edges));
    }
    graph.edges.push(edge);
    changed();
  });

  /** After every edit: refresh all lists and show the graph without a run. */
  function changed(startLabel = start.input.value, targetLabel = target.input.value) {
    graph.nodes.sort((a, b) => byName(a.label, b.label));
    const labels = graph.nodes.map((node) => ({ value: node.label, label: node.label }));
    const keep = (entry, value, extra = []) => setOptions(entry.input, [...extra, ...labels], value);
    keep(start, startLabel);
    keep(target, targetLabel, [{ value: '', label: t('ui.graph.noTarget') }]);
    keep(nodeSelect, selected ?? nodeSelect.input.value);
    keep(from, from.input.value);
    keep(to, to.input.value || graph.nodes[1]?.label);
    showNode();
    listEdges();
    listNeighbours();
    still = createGraphView(graph, algorithm.input.value, {
      ...ends(),
      onMove(node) {
        x.input.value = node.x;
        y.input.value = node.y;
      },
      onSelect(name) {
        nodeSelect.input.value = name;
        showNode();
      },
    });
    still.select(nodeSelect.input.value);
    stage.clear(h('div', {}, still.element, h('p', { class: 'hint' }, t('ui.graph.editHint'))));
  }

  function showNode() {
    selected = nodeSelect.input.value;
    const node = graph.nodes.find((entry) => entry.label === selected);
    if (node) {
      label.input.value = node.label;
      x.input.value = node.x;
      y.input.value = node.y;
    }
    still?.select(selected);
  }

  function listEdges() {
    const arrow = graph.directed ? ' → ' : ' – ';
    edgeTable.replaceChildren(graph.edges.length === 0 ? h('p', { class: 'hint' }, t('ui.graph.noEdges'))
      : h('table', {}, h('thead', {}, h('tr', {}, ['ui.graph.edge', 'ui.graph.weight', 'ui.graph.action']
        .map((key) => h('th', { scope: 'col' }, t(key))))),
      h('tbody', {}, graph.edges.map((edge) => {
        const name = `${edge.from}${arrow}${edge.to}`;
        const input = numberInput(edge.weight, limits.graph_weight_min, limits.graph_weight_max);
        input.setAttribute('aria-label', t('ui.graph.weightOf', name));
        input.addEventListener('change', async () => {
          const valid = await edgeForm.run(() => {
            edge.weight = readWeight(input);
            changed();
          });
          if (!valid) {
            input.value = edge.weight;
          }
        });
        return h('tr', {}, h('td', {}, name), h('td', {}, input), h('td', {}, button(t('ui.delete'), () => {
          graph.edges = graph.edges.filter((entry) => entry !== edge);
          changed();
        })));
      }))));
  }

  function listNeighbours() {
    const rows = graph.nodes.map(({ label: name }) => {
      const list = graph.edges.flatMap((edge) => {
        if (edge.from === name) {
          return [`${edge.to} (${edge.weight})`];
        }
        return !graph.directed && edge.to === name ? [`${edge.from} (${edge.weight})`] : [];
      }).sort(byName);
      return h('tr', {}, h('th', { scope: 'row' }, name), h('td', {}, list.join(', ') || '–'));
    });
    neighbours.replaceChildren(h('table', {}, h('tbody', {}, rows)));
  }

  function loadPreset() {
    const chosen = presets.find((entry) => entry.id === preset.input.value);
    replaceGraph(structuredClone(chosen.graph), chosen.start, chosen.target);
  }

  function replaceGraph(next, startLabel, targetLabel) {
    graph = next;
    selected = null;
    directed.input.checked = graph.directed;
    [form, nodeForm, edgeForm].forEach((entry) => entry.clear());
    fileError.textContent = '';
    changed(startLabel, targetLabel);
  }

  /** The server checks an imported graph with the same rules as every other request. */
  async function importFile() {
    const [file] = fileInput.files;
    fileInput.value = '';
    fileError.textContent = '';
    if (!file) {
      return;
    }
    const old = graph;
    try {
      if (file.size > limits.request_body_bytes) {
        throw new SyntaxError('too large');
      }
      graph = JSON.parse(await file.text());
      const first = graph?.nodes?.[0]?.label;
      await trace('bfs', typeof first === 'string' ? first : '', '');
      graph.nodes.forEach((node) => Object.assign(node, freePlace(graph.nodes, node)));
      replaceGraph(graph, first, graph.nodes.at(-1).label);
    } catch (error) {
      graph = old;
      if (!(error instanceof ServerGone)) {
        fileError.textContent = error instanceof SyntaxError ? t('ui.graph.badFile')
          : `${t('ui.graph.badFile')} ${error.message}`;
      }
    }
  }

  preset.input.addEventListener('change', loadPreset);
  nodeSelect.input.addEventListener('change', showNode);
  algorithm.input.addEventListener('change', showAlgorithm);
  for (const entry of [start, target]) {
    entry.input.addEventListener('change', () => changed());
  }
  second.input.addEventListener('change', showAlgorithm);
  fileInput.addEventListener('change', importFile);
  showAlgorithm();

  main.append(pageHead('graph'),
    h('div', { class: 'input-area' },
      h('div', { class: 'fields' }, preset.element, algorithm.element, second.element, start.element, target.element),
      warning, h('div', { class: 'button-row' }, run, button(t('ui.graph.edit'), () => changed()),
        button(t('ui.reset'), loadPreset)), form.general),
    stage.element,
    h('div', { class: 'details-group' },
      h('details', {}, h('summary', {}, t('ui.graph.editNodes')),
        h('div', { class: 'fields' }, nodeSelect.element, label.element, x.element, y.element),
        h('div', { class: 'button-row' }, button(t('ui.graph.addNode'), addNode),
          button(t('ui.graph.changeNode'), changeNode), button(t('ui.graph.deleteNode'), deleteNode))),
      h('details', {}, h('summary', {}, t('ui.graph.editEdges')),
        h('div', { class: 'fields' }, from.element, to.element, weight.element),
        h('div', { class: 'button-row' }, button(t('ui.graph.addEdge'), addEdge), directed.element), edgeForm.general, edgeTable),
      h('details', {}, h('summary', {}, t('ui.graph.neighbours')), neighbours),
      h('details', {}, h('summary', {}, t('ui.graph.files')),
        h('div', { class: 'button-row' }, button(t('ui.import'), () => fileInput.click()),
          button(t('ui.export'), () => download('graph.json', 'application/json', JSON.stringify(graph, null, 2)))),
        fileInput, fileError)));

  get('/api/graph/presets').then((list) => {
    presets = list;
    setOptions(preset.input, presets.map(({ id, name }) => ({ value: id, label: name })));
    loadPreset();
  }).catch((error) => {
    if (!(error instanceof ServerGone)) {
      throw error;
    }
  });
  return stage.dispose;
}
