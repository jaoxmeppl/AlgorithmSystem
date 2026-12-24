import { h, s, uniqueId } from '../dom.js';
import { motionOn, tween } from '../motion.js';
import { t } from '../texts.js';

const SMALL_SCREEN = 600;
const LIFT = 7; // compared bars
const HOVER = 34; // key of insertion sort
const HEAD = 26; // room for the value above a bar
const FOOT = 80; // index, sign and bracket
const SIDE = 14;
const MAX_SLOT = 74;
const FRONT_ARC = 16;

/** Which role wins the color, and which sign belongs to it. */
const ROLES = ['found', 'swapping', 'comparing', 'pivot', 'sorted', 'excluded'];
const SIGNS = { comparing: '▲', swapping: '⇄', sorted: '✓', found: '✓', pivot: 'P', minimum: 'M', key: 'K',
  middle: 'M', low: 'L', high: 'H' };

/** Legend with the same shapes, signs and colors as the bars. */
export function barLegend(entries) {
  return h('ul', { class: 'legend bar-legend' }, entries.map((role) => h('li', {},
    s('svg', { viewBox: '0 0 14 14', 'aria-hidden': 'true' }, s('g', { class: `bar ${role}` },
      s('rect', { class: 'body', width: 14, height: 14 }),
      role === 'excluded' ? s('path', { class: 'hatch-line', d: 'M0 14 14 0M0 7 7 0M7 14 14 7' }) : null)),
    `${SIGNS[role] ?? ''} ${t(`legendBar.${role}`)}`.trim())));
}

/**
 * Bars whose height is strictly proportional to the value. Every value keeps its own SVG element,
 * so the same element travels when values change places.
 *
 * A model is {items: [{id, value, slot, row, hover, roles}], slots, brackets: [{from, to, label}],
 * boundary, target, link, arc}. Row 1 is the second row used for merging.
 */
export function createBars(label, { rows = 1 } = {}) {
  const hatch = uniqueId('hatch');
  const back = s('g');
  const bars = s('g');
  const front = s('g');
  const svg = s('svg', { class: 'bars', role: 'img', 'aria-label': label },
    s('defs', {}, s('pattern', { id: hatch, width: 7, height: 7, patternUnits: 'userSpaceOnUse', patternTransform: 'rotate(45)' },
      s('line', { class: 'hatch-line', x1: 0, x2: 0, y1: 0, y2: 7 }))), back, bars, front);
  const element = h('div', { class: 'scroll-box bars-box', tabindex: 0 }, svg);
  const known = new Map();
  let stop = () => {};
  let last = null;

  function measure(model) {
    const values = model.items.map((item) => item.value);
    const most = Math.max(0, ...values);
    const least = Math.min(0, ...values);
    const available = element.clientWidth || 860;
    const small = available < SMALL_SCREEN;
    const chart = rows > 1 ? (small ? 125 : 190) : (small ? 220 : 320);
    const widest = Math.max(...values.map((value) => String(value).length), 1);
    const slot = Math.max(widest * 9 + 6, 24, Math.min(MAX_SLOT, (available - 2 * SIDE) / model.slots));
    const unit = chart / (most - least || 1);
    const above = most * unit;
    const drop = least < 0 ? 18 : 0; // room for the numbers below negative bars
    const rowStep = HEAD + chart + drop + FOOT - 14;
    const rowHeight = HEAD + HOVER + chart + drop + FOOT;
    return {
      slot, unit, small, chart,
      width: Math.max(available, 2 * SIDE + slot * model.slots),
      height: rowHeight + (rows - 1) * (HEAD + chart + drop + 30),
      center: (index) => SIDE + slot * (index + 0.5),
      zero: (row) => HEAD + HOVER + above + row * rowStep,
      bottom: (row) => HEAD + HOVER + chart + drop + row * rowStep,
    };
  }

  function create(item) {
    const entry = {
      body: s('rect', { class: 'body' }),
      cover: s('rect', { class: 'cover', fill: `url(#${hatch})` }),
      value: s('text', { class: 'value' }),
      sign: s('text', { class: 'sign' }),
      x: null,
      y: null,
    };
    entry.group = s('g', { 'data-id': item.id },
      s('g', { class: 'lift' }, entry.body, entry.cover, entry.value), entry.sign);
    return entry;
  }

  function shape(entry, item, size) {
    const width = Math.max(8, size.slot - Math.max(3, size.slot * 0.14));
    const height = item.value === 0 ? 2 : Math.abs(item.value) * size.unit;
    for (const rect of [entry.body, entry.cover]) {
      rect.setAttribute('x', -width / 2);
      rect.setAttribute('width', width);
      rect.setAttribute('y', item.value > 0 ? -height : 0);
      rect.setAttribute('height', height);
    }
    entry.value.textContent = item.value; // a new run can use the same id for another value
    entry.group.setAttribute('data-value', item.value);
    entry.value.setAttribute('y', item.value >= 0 ? -height - 7 : height + 15);
  }

  function place(entry, x, y) {
    entry.x = x;
    entry.y = y;
    entry.group.setAttribute('transform', `translate(${x} ${y})`);
  }

  function dress(entry, item, size, raised) {
    const own = new Set(item.roles);
    // A finished bar that is touched again shows what happens now, the check mark stays
    const main = ROLES.find((role) => own.has(role)) ?? 'normal';
    const pulse = main === 'found' && !entry.group.classList.contains('found') ? ' pulse' : '';
    entry.group.setAttribute('class', `bar ${main}${own.has('minimum') ? ' minimum' : ''}${own.has('key') ? ' key' : ''}${pulse}`);
    const signs = [...new Set(item.roles.map((role) => (role === 'estimate' || role === 'current' ? 'comparing' : role)))]
      .filter((role) => SIGNS[role] && !(role === 'sorted' && own.has('swapping')));
    entry.sign.textContent = signs.map((role) => SIGNS[role]).join(' ');
    entry.sign.setAttribute('y', size.bottom(0) - size.zero(0) + 38 + raised);
  }

  function drawFrame(model, size) {
    const parts = [];
    const overlay = [];
    for (let row = 0; row < (model.rowsShown ?? 1); row += 1) {
      parts.push(s('line', { class: 'zero', x1: SIDE / 2, x2: SIDE * 1.5 + size.slot * model.slots, y1: size.zero(row), y2: size.zero(row) }));
    }
    for (let index = 0; index < model.slots; index += 1) {
      parts.push(s('text', { class: 'index', x: size.center(index), y: size.bottom(0) + 17 }, index));
    }
    (model.brackets ?? []).forEach(({ from, to, label: text }) => {
      const left = size.center(from) - size.slot / 2 + 2;
      const right = size.center(to) + size.slot / 2 - 2;
      const y = size.bottom(0) + 54;
      const middle = Math.min(Math.max((left + right) / 2, 60), size.width - 60);
      parts.push(s('path', { class: 'bracket', d: `M${left} ${y - 6}V${y}H${right}V${y - 6}` }),
        s('text', { class: 'bracket-label', x: middle, y: y + 15 }, text));
    });
    if (model.boundary > 0) {
      const x = size.center(model.boundary) - size.slot / 2;
      overlay.push(s('line', { class: 'boundary', x1: x, x2: x, y1: 16, y2: size.bottom(0) + 6 }));
    }
    if (model.target !== undefined) {
      const top = 14;
      const wanted = size.zero(0) - model.target * size.unit;
      const y = Math.min(size.bottom(0), Math.max(top, wanted));
      overlay.push(s('line', { class: 'target', x1: 0, x2: size.width, y1: y, y2: y }),
        s('text', { class: 'target-label', x: size.width - 4, y: y - 5 },
          t(y === wanted ? 'ui.bars.target' : wanted < y ? 'ui.bars.targetAbove' : 'ui.bars.targetBelow', model.target)));
      if (model.link !== undefined) {
        overlay.push(s('path', { class: 'link-line', d: `M2 ${y}L${size.center(model.link)} ${size.bottom(0) + 4}` }));
      }
    }
    if (model.arc) {
      const from = size.center(model.arc.from);
      const to = size.center(model.arc.to);
      const y = size.bottom(0) + 28;
      overlay.push(s('path', { class: 'arc', d: `M${from} ${y}Q${(from + to) / 2} ${y - 46} ${to} ${y}`, pathLength: 100 }));
    }
    back.replaceChildren(...parts);
    front.replaceChildren(...overlay);
  }

  function draw(model, duration = 0, { finish = false } = {}) {
    stop();
    last = model;
    const size = measure(model);
    svg.setAttribute('viewBox', `0 0 ${size.width} ${size.height}`);
    svg.setAttribute('width', size.width);
    svg.setAttribute('height', size.height);
    const ids = new Set(model.items.map((item) => item.id));
    for (const [id, entry] of known) {
      if (!ids.has(id)) {
        entry.group.remove();
        known.delete(id);
      }
    }
    drawFrame(model, size);
    const moves = model.items.map((item) => {
      let entry = known.get(item.id);
      if (!entry) {
        entry = create(item);
        known.set(item.id, entry);
        bars.append(entry.group);
      }
      const lift = item.roles.includes('comparing') || item.roles.includes('current') ? LIFT : 0;
      const x = size.center(item.slot);
      const y = size.zero(item.row ?? 0) - (item.hover ? HOVER : lift);
      const fromX = entry.x ?? x;
      const fromY = entry.y ?? y;
      shape(entry, item, size);
      dress(entry, item, size, item.hover ? HOVER : lift);
      return { entry, x, y, fromX, fromY };
    });
    // Of two bars passing each other the one going right is in front and makes a small arc
    const travelling = moves.filter((move) => move.x > move.fromX + 1 && move.y === move.fromY);
    if (duration > 0 && motionOn()) {
      travelling.forEach(({ entry }) => bars.append(entry.group));
    }
    stop = tween(duration, (progress) => {
      for (const move of moves) {
        const arc = travelling.includes(move) ? FRONT_ARC * Math.sin(Math.PI * progress) : 0;
        place(move.entry, move.fromX + (move.x - move.fromX) * progress,
          move.fromY + (move.y - move.fromY) * progress - (progress < 1 ? arc : 0));
      }
    });
    if (finish && duration > 0 && motionOn()) {
      model.items.forEach((item) => {
        const { group } = known.get(item.id);
        group.style.setProperty('--delay', `${item.slot * 22}ms`);
        group.classList.add('sweep');
      });
    }
  }

  // The chart uses real pixels, so it is drawn again when its box changes
  let width = 0;
  new ResizeObserver(() => {
    if (last && element.clientWidth !== width) {
      width = element.clientWidth;
      draw(last, 0);
    }
  }).observe(element);

  return { element, draw, group: (id) => known.get(id)?.group };
}

function rolesById(highlights) {
  const roles = new Map();
  highlights.forEach(({ target, role }) => roles.set(Number(target), [...(roles.get(Number(target)) ?? []), role]));
  return (id) => roles.get(id) ?? [];
}

/** Numbers before any step was calculated. */
export function plainModel(values, target) {
  return { items: values.map((value, id) => ({ id, value, slot: id, roles: [] })), slots: values.length, target };
}

/** Searches: bars stay where they are, only marks and signs change. */
export function createSearchView(algorithm) {
  const bars = createBars(t('ui.bars.label'));
  const jumps = algorithm === 'jump' || algorithm === 'exponential' || algorithm === 'fibonacci';
  return {
    element: bars.element,
    legend: barLegend(['comparing', 'found', 'excluded']),
    draw: bars.draw,
    show(step, duration, previous) {
      const { state } = step;
      const roles = rolesById(step.highlights);
      const model = plainModel(state.values, state.target);
      model.items.forEach((item) => {
        item.roles = roles(item.id).flatMap((role) => {
          if (role === 'middle') {
            return ['comparing', 'middle'];
          }
          return role === 'current' || role === 'estimate' ? ['comparing'] : [role];
        });
      });
      model.brackets = state.low <= state.high ? [{ from: state.low, to: state.high, label: t('ui.bars.range') }] : [];
      if (state.block_from >= 0 && state.block_from <= state.block_to) {
        model.brackets = [{ from: state.block_from, to: state.block_to,
          label: t(algorithm === 'fibonacci' ? 'ui.bars.fibonacci' : 'ui.bars.block', state.block_size) }];
      }
      const estimate = step.highlights.find((highlight) => highlight.role === 'estimate');
      if (estimate) {
        model.link = Number(estimate.target);
      }
      const before = previous?.state.current ?? -1;
      if (jumps && before >= 0 && state.current >= 0 && Math.abs(state.current - before) > 1) {
        model.arc = { from: before, to: state.current };
      }
      bars.draw(model, duration);
    },
  };
}

/** Sorting: the bars themselves move. Merge sort gets a second row, heap sort a small tree. */
export function createSortView(algorithm, createTree) {
  const bars = createBars(t('ui.bars.label'), { rows: algorithm === 'merge' ? 2 : 1 });
  const caption = h('p', { class: 'hint bar-caption' });
  const tree = algorithm === 'heapsort' ? createTree() : null;
  const roles = { bubble: [], selection: ['minimum'], insertion: ['key'], merge: [], quick: ['pivot'], heapsort: [] };
  return {
    element: h('div', {}, tree?.element ?? null, bars.element, caption),
    legend: barLegend(['comparing', 'swapping', 'sorted', ...roles[algorithm]]),
    draw: bars.draw,
    show(step, duration, previous, forward) {
      const { state } = step;
      const rolesOf = rolesById(step.highlights);
      const items = [];
      [state.row, state.second ?? []].forEach((ids, row) => ids.forEach((id, slot) => {
        if (id >= 0) {
          items.push({ id, value: state.values[id], slot, row, hover: id === state.lifted, roles: rolesOf(id) });
        }
      }));
      items.sort((a, b) => a.id - b.id);
      const brackets = [];
      if (state.heap_size > 0) {
        brackets.push({ from: 0, to: state.heap_size - 1, label: t('ui.bars.heap') });
      } else if (state.low >= 0 && state.low <= state.high) {
        brackets.push({ from: state.low, to: state.high,
          label: t(algorithm === 'insertion' ? 'ui.bars.sortedPart' : 'ui.bars.active') });
      }
      bars.draw({ items, slots: state.row.length, brackets, boundary: state.boundary, rowsShown: algorithm === 'merge' ? 2 : 1 },
        duration, { finish: step.type === 'DONE' && forward });
      caption.textContent = [
        state.pass > 0 ? t('ui.bars.pass', state.pass) : '',
        state.depth > 0 ? t('ui.bars.depth', state.depth) : '',
        state.boundary >= 0 ? t(algorithm === 'merge' ? 'ui.bars.half' : 'ui.bars.boundary') : '',
      ].filter(Boolean).join(' · ') || '\u00a0';
      tree?.show(state.row.slice(0, Math.max(0, state.heap_size)).map((id) => ({ id, value: state.values[id],
        roles: rolesOf(id).filter((role) => role !== 'sorted').map((role) => (role === 'swapping' ? 'current' : 'compared')) })), duration);
    },
  };
}
