import { h, s } from '../dom.js';
import { t } from '../texts.js';

const RADIUS = 30;
const WIDTH = 1000;
const HEIGHT = 600;

/**
 * Draws a graph. With onMove the nodes can be dragged, with onSelect they can be chosen.
 */
export function createGraphView(graph, algorithm, { onMove, onSelect } = {}) {
  const nodes = new Map();
  const edges = new Map();
  const svg = s('svg', { viewBox: `0 0 ${WIDTH} ${HEIGHT}`, role: 'img', 'aria-label': t('ui.graph.label'),
    class: 'graph' });
  const element = h('div', { class: 'scroll-box', tabindex: 0 }, svg);
  const extra = h('div', { class: 'panel' });

  for (const edge of graph.edges) {
    const entry = {
      line: s('line'),
      weight: s('text', { class: 'weight' }, edge.weight),
      arrow: graph.directed ? s('path', { class: 'arrow', d: 'M0 0 -16 -8 -16 8Z' }) : null,
    };
    entry.group = s('g', { class: 'edge' }, entry.line, entry.arrow, entry.weight);
    edges.set(`${edge.from}-${edge.to}`, entry);
    svg.append(entry.group);
  }
  for (const node of graph.nodes) {
    const sub = s('text', { class: 'sub', y: RADIUS + 20 });
    const group = s('g', { class: 'node graph-node' }, s('circle', { r: RADIUS }),
      s('text', { class: 'key' }, node.label), sub);
    nodes.set(node.label, { group, sub });
    svg.append(group);
    makeDraggable(node, group);
  }
  layout();

  function layout() {
    const places = new Map(graph.nodes.map((node) => [node.label, node]));
    graph.nodes.forEach((node) => nodes.get(node.label).group
      .setAttribute('transform', `translate(${node.x} ${node.y})`));
    const pairs = new Set(graph.edges.map((edge) => `${edge.from}-${edge.to}`));
    for (const edge of graph.edges) {
      const { line, weight, arrow } = edges.get(`${edge.from}-${edge.to}`);
      const from = places.get(edge.from);
      const to = places.get(edge.to);
      const length = Math.hypot(to.x - from.x, to.y - from.y) || 1;
      const unit = { x: (to.x - from.x) / length, y: (to.y - from.y) / length };
      // Two opposite one-way edges are drawn next to each other
      const shift = graph.directed && pairs.has(`${edge.to}-${edge.from}`) ? 9 : 0;
      const at = (distance) => ({
        x: from.x + unit.x * distance - unit.y * shift, y: from.y + unit.y * distance + unit.x * shift,
      });
      const begin = at(0);
      const end = at(length - (arrow ? RADIUS + 10 : 0));
      line.setAttribute('x1', begin.x);
      line.setAttribute('y1', begin.y);
      line.setAttribute('x2', end.x);
      line.setAttribute('y2', end.y);
      const label = at(length * (shift ? 0.36 : 0.45));
      weight.setAttribute('x', label.x);
      weight.setAttribute('y', label.y);
      if (arrow) {
        const tip = at(length - RADIUS);
        const angle = Math.atan2(unit.y, unit.x) * (180 / Math.PI);
        arrow.setAttribute('transform', `translate(${tip.x} ${tip.y}) rotate(${angle})`);
      }
    }
  }

  function makeDraggable(node, group) {
    if (!onMove) {
      return;
    }
    let grip = null; // distance between pointer and node center, null = not dragging
    const locate = (event) => new DOMPoint(event.clientX, event.clientY).matrixTransform(svg.getScreenCTM().inverse());
    group.addEventListener('pointerdown', (event) => {
      const point = locate(event);
      grip = { x: point.x - node.x, y: point.y - node.y };
      group.setPointerCapture(event.pointerId);
      onSelect?.(node.label);
    });
    group.addEventListener('pointermove', (event) => {
      if (!grip) {
        return;
      }
      const point = locate(event);
      node.x = Math.round(Math.min(WIDTH - RADIUS, Math.max(RADIUS, point.x - grip.x)));
      node.y = Math.round(Math.min(HEIGHT - RADIUS - 24, Math.max(RADIUS, point.y - grip.y)));
      layout();
      onMove(node);
    });
    for (const name of ['pointerup', 'pointercancel']) {
      group.addEventListener(name, () => { grip = null; });
    }
  }

  function show(step, duration, previous) {
    const marks = new Map();
    step.highlights.forEach(({ target, role }) => marks.set(target, [...(marks.get(target) ?? []), role]));
    for (const state of step.state.nodes) {
      const { group, sub } = nodes.get(state.label);
      const own = marks.get(state.label) ?? [];
      const classes = ['node', 'graph-node', state.status];
      if (own.includes('neighbour')) {
        classes.push('neighbour');
      }
      if (own.includes('path')) {
        classes.push('onpath');
      }
      group.setAttribute('class', classes.join(' '));
      sub.textContent = `${state.distance ?? '∞'} · ${t(`status.${state.status}`)}`;
    }
    for (const [id, { group }] of edges) {
      const own = marks.get(id) ?? [];
      const role = own.includes('path') ? ' onpath' : own.includes('current') ? ' active'
        : own.includes('tree') ? ' tree' : '';
      group.setAttribute('class', `edge${role}`);
    }
    extra.replaceChildren(waitingList(step), stateTable(step, previous));
  }

  function waitingList(step) {
    return h('div', {}, h('h3', {}, t(`waiting.${algorithm}`)), h('ul', { class: 'waiting' },
      step.state.waiting.length === 0 ? h('li', {}, t('ui.graph.nothingWaiting'))
        : step.state.waiting.map((entry) => h('li', {}, entry))));
  }

  function stateTable(step, previous) {
    const columns = [['label', 'ui.graph.node'], ['status', 'ui.graph.status'],
      ['distance', `distance.${algorithm}`], ['parent', 'ui.graph.parent']];
    if (algorithm === 'dfs') {
      columns.push(['discovery', 'ui.graph.discovery'], ['finish', 'ui.graph.finish']);
    }
    const text = (state, column) => {
      const value = state[column];
      if (column === 'status') {
        return t(`status.${value}`);
      }
      if (column === 'distance' && value === null) {
        return algorithm === 'dijkstra' ? '∞' : '–';
      }
      return value === null || value === 0 && column !== 'distance' ? '–' : String(value);
    };
    return h('div', { class: 'scroll-box' }, h('table', {},
      h('thead', {}, h('tr', {}, columns.map(([, key]) => h('th', { scope: 'col' }, t(key))))),
      h('tbody', {}, step.state.nodes.map((state, row) => h('tr', {}, columns.map(([column]) => {
        const before = previous?.state.nodes[row];
        const changed = before && column !== 'status' && before[column] !== state[column];
        return h('td', { class: changed ? 'changed' : null }, text(state, column),
          changed ? ` (${t('ui.graph.changed')})` : null);
      }))))));
  }

  return {
    element,
    extra,
    show,
    select(label) {
      nodes.forEach(({ group }, name) => group.classList.toggle('selected', name === label));
    },
  };
}
