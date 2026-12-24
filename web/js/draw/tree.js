import { s } from '../dom.js';
import { tween } from '../motion.js';
import { t } from '../texts.js';
import { barLegend, createBars } from './bars.js';

const RADIUS = 21;
const LEVEL = 82;
const TOP = 44;
const WANTED_WIDTH = 620; // small drawings are enlarged up to this width
const MAX_SCALE = 1.5;

/**
 * Draws nodes that keep their identity between steps, so they glide to their new places.
 * A node is {id, x, y, label, sub, roles, parent}; parent is the id of the node above.
 */
export function createNodeCanvas(label) {
  const links = s('g');
  const shapes = s('g');
  const svg = s('svg', { role: 'img', 'aria-label': label }, links, shapes);
  const known = new Map();
  let stop = () => {};

  function place(entry, x, y) {
    entry.x = x;
    entry.y = y;
    entry.group.setAttribute('transform', `translate(${x} ${y})`);
  }

  function create(node) {
    const shape = s('circle', { r: RADIUS });
    const entry = {
      key: s('text', { class: 'key' }),
      sub: s('text', { class: 'sub', y: RADIUS + 14 }),
      tag: s('text', { class: 'tag', y: -RADIUS - 7 }),
      link: s('line', { class: 'link' }),
    };
    entry.group = s('g', {}, shape, entry.key, entry.sub, entry.tag);
    return entry;
  }

  return {
    element: svg,
    group: (id) => known.get(id)?.group,
    show(nodes, width, height, duration) {
      stop();
      svg.setAttribute('viewBox', `0 0 ${width} ${height}`);
      const scale = Math.min(MAX_SCALE, Math.max(1, WANTED_WIDTH / width));
      svg.setAttribute('width', width * scale);
      svg.setAttribute('height', height * scale);
      const current = new Set(nodes.map((node) => node.id));
      for (const [id, entry] of known) {
        if (!current.has(id)) {
          entry.group.remove();
          entry.link.remove();
          known.delete(id);
        }
      }
      const moves = nodes.map((node) => {
        let entry = known.get(node.id);
        if (!entry) {
          entry = create(node);
          known.set(node.id, entry);
          shapes.append(entry.group);
          place(entry, node.x, node.y);
        }
        entry.group.setAttribute('class', ['node', ...node.roles].join(' '));
        entry.key.textContent = node.label;
        entry.sub.textContent = node.sub ?? '';
        entry.tag.textContent = node.roles.filter((role) => role !== 'path').map((role) => t(`mark.${role}`)).join(' ');
        return { node, entry, fromX: entry.x, fromY: entry.y };
      });
      for (const { node, entry } of moves) {
        if (node.parent === null || node.parent === undefined) {
          entry.link.remove();
        } else {
          links.append(entry.link);
        }
      }
      stop = tween(duration, (progress) => {
        for (const { node, entry, fromX, fromY } of moves) {
          place(entry, fromX + (node.x - fromX) * progress, fromY + (node.y - fromY) * progress);
        }
        for (const { node, entry } of moves) {
          const above = known.get(node.parent);
          if (above) {
            entry.link.setAttribute('x1', above.x);
            entry.link.setAttribute('y1', above.y);
            entry.link.setAttribute('x2', entry.x);
            entry.link.setAttribute('y2', entry.y);
          }
        }
      });
    },
  };
}

function rolesByTarget(highlights) {
  const roles = new Map();
  highlights.forEach(({ target, role }) => roles.set(target, [...(roles.get(target) ?? []), role]));
  return roles;
}

/** AVL tree: the position in key order is the column, so nodes never overlap. */
export function createAvlView(label) {
  const column = 40;
  const canvas = createNodeCanvas(label);
  const element = document.createElement('div');
  element.className = 'scroll-box';
  element.tabIndex = 0;
  element.append(canvas.element);

  function draw(tree, highlights, duration) {
    const roles = rolesByTarget(highlights);
    const parents = new Map();
    tree.nodes.forEach((node) => [node.left, node.right].filter((child) => child >= 0)
      .forEach((child) => parents.set(child, node.key)));
    const depth = Math.max(0, ...tree.nodes.map((node) => node.depth));
    const nodes = tree.nodes.map((node, index) => ({
      id: node.key,
      x: 46 + index * column,
      y: TOP + node.depth * LEVEL,
      label: node.key,
      sub: t('ui.avl.nodeInfo', node.height, node.balance),
      roles: roles.get(String(node.key)) ?? [],
      parent: parents.get(index),
    }));
    canvas.show(nodes, Math.max(140, 92 + (tree.nodes.length - 1) * column), TOP + depth * LEVEL + 46, duration);
  }

  return { element, draw, show: (step, duration) => draw(step.state, step.highlights, duration) };
}

/** Places of a complete binary tree, used for heaps. */
function heapNodes(items, describe) {
  const levels = items.length === 0 ? 1 : Math.floor(Math.log2(items.length)) + 1;
  const width = Math.max(300, 2 ** (levels - 1) * 50);
  const nodes = items.map((item, index) => {
    const depth = Math.floor(Math.log2(index + 1));
    const inLevel = index + 1 - 2 ** depth;
    return {
      id: item.id,
      x: ((2 * inLevel + 1) / 2 ** (depth + 1)) * width,
      y: TOP + depth * LEVEL,
      label: item.value,
      sub: describe(index),
      roles: item.roles,
      parent: index === 0 ? null : items[Math.floor((index - 1) / 2)].id,
    };
  });
  return { nodes, width, height: TOP + (levels - 1) * LEVEL + 46 };
}

function scrollBox(canvas) {
  const element = document.createElement('div');
  element.className = 'scroll-box';
  element.tabIndex = -1;
  element.append(canvas.element);
  return element;
}

/** Small tree above the bars of heap sort. */
export function createSmallTree() {
  const canvas = createNodeCanvas(t('ui.heap.treeLabel'));
  return {
    element: scrollBox(canvas),
    show(items, duration) {
      const { nodes, width, height } = heapNodes(items, () => '');
      canvas.show(nodes, width, height, duration);
    },
  };
}

/** Heap: tree and bars with the same elements, which move at the same time. */
export function createHeapView() {
  const treeCanvas = createNodeCanvas(t('ui.heap.treeLabel'));
  const bars = createBars(t('ui.heap.arrayLabel'));
  const element = document.createElement('div');
  element.append(scrollBox(treeCanvas), bars.element);
  const formulas = document.createElement('p');
  const extra = document.createElement('div');
  extra.className = 'panel';
  extra.append(formulas);
  let items = [];

  function describe(index) {
    if (index < 0 || index >= items.length) {
      formulas.textContent = t('ui.heap.formulaHint');
      return;
    }
    const name = (i) => (i < items.length ? t('ui.heap.holds', i, items[i].value) : t('ui.heap.nothing', i));
    formulas.textContent = [
      t('ui.heap.formulaIndex', index, items[index].value),
      index === 0 ? t('ui.heap.noParent') : t('ui.heap.formulaParent', index, name(Math.floor((index - 1) / 2))),
      t('ui.heap.formulaLeft', index, name(2 * index + 1)),
      t('ui.heap.formulaRight', index, name(2 * index + 2)),
    ].join('  ·  ');
  }

  function link(index, on) {
    const related = [index, Math.floor((index - 1) / 2), 2 * index + 1, 2 * index + 2]
      .filter((i) => i >= 0 && i < items.length);
    for (const i of related) {
      treeCanvas.group(items[i].id)?.classList.toggle('linked', on);
      bars.group(items[i].id)?.classList.toggle('linked', on);
    }
    if (on) {
      describe(index);
    }
  }

  // Listeners sit on the whole drawing, because nodes come and go
  for (const canvas of [treeCanvas, bars]) {
    const indexOf = (target) => items.findIndex((item) => canvas.group(item.id)?.contains(target));
    for (const [event, on] of [['mouseover', true], ['focusin', true], ['mouseout', false], ['focusout', false]]) {
      canvas.element.addEventListener(event, ({ target }) => {
        const index = indexOf(target);
        if (index >= 0) {
          link(index, on);
        }
      });
    }
  }

  return {
    element,
    extra,
    legend: barLegend(['comparing', 'swapping', 'found']),
    show(step, duration) {
      ({ items } = step.state);
      const roles = rolesByTarget(step.highlights);
      const own = (index) => roles.get(String(index)) ?? [];
      const { nodes, width, height } = heapNodes(items.map((item, index) => ({ ...item, roles: own(index) })),
        (index) => t('ui.heap.index', index));
      treeCanvas.show(nodes, width, height, duration);
      const active = step.type === 'SWAP' || step.type === 'MOVE' ? 'swapping' : 'comparing';
      bars.draw({ slots: Math.max(1, items.length), items: items.map((item, index) => ({
        ...item, slot: index, roles: own(index).map((role) => (role === 'found' ? 'found' : active)),
      })) }, duration);
      for (const item of items) {
        treeCanvas.group(item.id).setAttribute('tabindex', '0');
        treeCanvas.group(item.id).setAttribute('aria-label', t('ui.heap.node', item.value));
      }
      const current = step.highlights.find((highlight) => highlight.role === 'current') ?? step.highlights[0];
      describe(current ? Number(current.target) : -1);
    },
  };
}
