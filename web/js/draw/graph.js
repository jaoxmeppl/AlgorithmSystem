import { h, s } from '../dom.js';
import { motionOn, tween } from '../motion.js';
import { t } from '../texts.js';

const RADIUS = 30;
const WIDTH = 1000;
const HEIGHT = 600;
const LABEL_ROOM = 34; // text below a node
const MIN_DISTANCE = 2 * RADIUS + 16;
const LEGEND = ['waiting', 'current', 'neighbour', 'done', 'onpath'];

const inside = (value, size, end) => Math.round(Math.min(size - end, Math.max(RADIUS + 4, value)));

/** Nearest place inside the drawing where the node touches no other node. */
export function freePlace(nodes, node, wantedX = node.x, wantedY = node.y) {
  const fits = (x, y) => nodes.every((other) => other === node || Math.hypot(other.x - x, other.y - y) >= MIN_DISTANCE);
  for (let distance = 0; distance < WIDTH; distance += 12) {
    for (let angle = 0; angle < 2 * Math.PI; angle += Math.PI / 12) {
      const x = inside(wantedX + distance * Math.cos(angle), WIDTH, RADIUS + 4);
      const y = inside(wantedY + distance * Math.sin(angle), HEIGHT, RADIUS + LABEL_ROOM);
      if (fits(x, y)) {
        return { x, y };
      }
    }
  }
  return { x: node.x, y: node.y };
}

/**
 * Large drawing of a graph. Nodes can be dragged with mouse and touch; onMove and onSelect tell
 * the editor about it. start and target get a text label.
 */
export function createGraphView(graph, algorithm, { onMove = () => {}, onSelect = () => {}, start, target } = {}) {
  const nodes = new Map();
  const edges = new Map();
  const places = new Map(graph.nodes.map((node) => [node.label, node]));
  const traveller = s('circle', { class: 'traveller', r: 11, visibility: 'hidden' });
  const trail = s('polyline', { class: 'trail', visibility: 'hidden' });
  const edgeLayer = s('g');
  const weightLayer = s('g');
  const nodeLayer = s('g');
  const svg = s('svg', { viewBox: `0 0 ${WIDTH} ${HEIGHT}`, role: 'img', 'aria-label': t('ui.graph.label'), class: 'graph' },
    edgeLayer, trail, weightLayer, traveller, nodeLayer);
  const element = h('div', { class: 'scroll-box', tabindex: 0 }, svg);
  const extra = h('div', { class: 'panel' });
  const legend = h('ul', { class: 'legend' }, LEGEND.map((role) => h('li', {},
    s('svg', { viewBox: '0 0 24 24', class: 'graph graph-key', 'aria-hidden': 'true' },
      s('g', { class: `node ${role}` }, s('circle', { cx: 12, cy: 12, r: 9 }))), t(`legendGraph.${role}`))));
  let stop = () => {};

  for (const edge of graph.edges) {
    const entry = {
      line: s('line'),
      weight: s('text', { class: 'weight' }, edge.weight),
      arrow: graph.directed ? s('path', { class: 'arrow', d: 'M0 0 -16 -8 -16 8Z' }) : null,
    };
    entry.group = s('g', { class: 'edge' }, entry.line, entry.arrow);
    weightLayer.append(entry.weight);
    edges.set(`${edge.from}-${edge.to}`, entry);
    edgeLayer.append(entry.group);
  }
  for (const node of graph.nodes) {
    const sub = s('text', { class: 'sub', y: RADIUS + 20 });
    const ends = [node.label === start ? t('ui.graph.isStart') : '', node.label === target ? t('ui.graph.isTarget') : '']
      .filter(Boolean).join(' / ');
    const inner = s('g', {}, s('circle', { r: RADIUS }), s('text', { class: 'key' }, node.label));
    const group = s('g', { class: 'node graph-node' }, inner, sub, s('text', { class: 'end-label', y: -RADIUS - 9 }, ends));
    nodes.set(node.label, { group, sub, inner });
    nodeLayer.append(group);
    makeDraggable(node, group);
  }
  layout();

  function layout() {
    graph.nodes.forEach((node) => nodes.get(node.label).group
      .setAttribute('transform', `translate(${node.x} ${node.y})`));
    for (const edge of graph.edges) {
      const { line, weight, arrow } = edges.get(`${edge.from}-${edge.to}`);
      const from = places.get(edge.from);
      const to = places.get(edge.to);
      const length = Math.hypot(to.x - from.x, to.y - from.y) || 1;
      const unit = { x: (to.x - from.x) / length, y: (to.y - from.y) / length };
      // Two opposite one-way edges are drawn next to each other
      const shift = graph.directed && edges.has(`${edge.to}-${edge.from}`) ? 9 : 0;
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
        const tip = at(length - RADIUS - 2);
        const angle = Math.atan2(unit.y, unit.x) * (180 / Math.PI);
        arrow.setAttribute('transform', `translate(${tip.x} ${tip.y}) rotate(${angle})`);
      }
    }
  }

  function makeDraggable(node, group) {
    let grip = null; // distance between pointer and node center, null = not dragging
    const locate = (event) => new DOMPoint(event.clientX, event.clientY).matrixTransform(svg.getScreenCTM().inverse());
    group.addEventListener('pointerdown', (event) => {
      const point = locate(event);
      grip = { x: point.x - node.x, y: point.y - node.y };
      group.setPointerCapture(event.pointerId);
      onSelect(node.label);
    });
    group.addEventListener('pointermove', (event) => {
      if (grip) {
        const point = locate(event);
        Object.assign(node, freePlace(graph.nodes, node, point.x - grip.x, point.y - grip.y));
        layout();
        onMove(node);
      }
    });
    for (const name of ['pointerup', 'pointercancel']) {
      group.addEventListener(name, () => { grip = null; });
    }
  }

  /** The numbers an algorithm works with, written directly at the node. */
  function numbers(state) {
    if (algorithm === 'dfs') {
      return state.discovery === 0 ? t(`status.${state.status}`)
        : `${state.discovery}${state.finish > 0 ? ` / ${state.finish}` : ''}`;
    }
    if (algorithm === 'bfs') {
      return state.distance === null ? t(`status.${state.status}`) : t('ui.graph.level', state.distance);
    }
    return `${state.distance ?? '∞'}`;
  }

  function show(step, duration, previous, forward = true) {
    stop();
    const marks = new Map();
    step.highlights.forEach(({ target: id, role }) => marks.set(id, [...(marks.get(id) ?? []), role]));
    const grown = [];
    step.state.nodes.forEach((state, row) => {
      const { group, sub, inner } = nodes.get(state.label);
      const own = marks.get(state.label) ?? [];
      group.setAttribute('class', ['node graph-node', state.status, own.includes('neighbour') ? 'neighbour' : '',
        own.includes('path') ? 'onpath' : ''].join(' '));
      sub.textContent = numbers(state);
      inner.setAttribute('transform', 'scale(1)');
      if (previous?.state.nodes[row].status === 'new' && state.status !== 'new') {
        grown.push(inner);
      }
    });
    for (const [id, { group }] of edges) {
      const own = marks.get(id) ?? [];
      const role = own.includes('path') ? ' onpath' : own.includes('current') ? ' active' : own.includes('tree') ? ' tree' : '';
      group.setAttribute('class', `edge${role}`);
    }
    extra.replaceChildren(waitingList(step, previous, forward), stateTable(step, previous));
    animate(step, duration, forward, grown);
  }

  function animate(step, duration, forward, grown) {
    const labelOf = (role) => step.highlights.find((mark) => mark.role === role && places.has(mark.target))?.target;
    const from = places.get(labelOf('current'));
    const to = places.get(labelOf('neighbour'));
    const path = step.highlights.filter((mark) => mark.role === 'path' && places.has(mark.target)).map((mark) => places.get(mark.target));
    trail.setAttribute('points', path.map((node) => `${node.x},${node.y}`).join(' '));
    const moving = duration > 0 && motionOn();
    const length = path.length > 1 ? trail.getTotalLength() : 0;
    trail.setAttribute('visibility', length > 0 ? 'visible' : 'hidden');
    trail.setAttribute('stroke-dasharray', length);
    traveller.setAttribute('visibility', from && to && moving ? 'visible' : 'hidden');
    stop = tween(duration, (progress) => {
      if (from && to) {
        const part = forward ? progress : 1 - progress;
        traveller.setAttribute('cx', from.x + (to.x - from.x) * part);
        traveller.setAttribute('cy', from.y + (to.y - from.y) * part);
      }
      if (progress >= 1) {
        traveller.setAttribute('visibility', 'hidden');
      }
      trail.setAttribute('stroke-dashoffset', length * (1 - progress));
      grown.forEach((inner) => inner.setAttribute('transform', `scale(${1 + 0.35 * Math.sin(Math.PI * progress)})`));
    });
  }

  /** Items that just came in or went out are named, so the change can be seen without color too. */
  function waitingList(step, previous, forward) {
    const now = step.state.waiting;
    const before = previous?.state.waiting ?? now;
    const without = (list, other) => {
      const rest = [...other];
      return list.map((entry) => {
        const found = rest.indexOf(entry);
        if (found >= 0) {
          rest.splice(found, 1);
        }
        return { entry, isNew: found < 0 };
      });
    };
    const left = without(before, now).filter(({ isNew }) => isNew);
    return h('div', {}, h('h3', {}, t(`waiting.${algorithm}`)), h('ul', { class: `waiting${forward ? '' : ' still-list'}` },
      left.map(({ entry }) => h('li', { class: 'leaving' }, t('ui.graph.leaves', entry))),
      now.length === 0 ? h('li', { class: 'none' }, t('ui.graph.nothingWaiting'))
        : without(now, before).map(({ entry, isNew }) => h('li', { class: isNew ? 'entering' : null },
          isNew ? t('ui.graph.enters', entry) : entry))));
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
    legend,
    show,
    select(label) {
      nodes.forEach(({ group }, name) => group.classList.toggle('selected', name === label));
    },
  };
}
