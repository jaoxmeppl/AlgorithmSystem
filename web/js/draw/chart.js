import { h, s } from '../dom.js';

const WIDTH = 860;
const HEIGHT = 360;
const MARGIN = { top: 16, right: 24, bottom: 44, left: 78 };
const TICKS = 5;

function niceTicks(max) {
  const rough = max / TICKS;
  const power = 10 ** Math.floor(Math.log10(rough));
  const step = [1, 2, 5, 10].map((factor) => factor * power).find((candidate) => candidate >= rough);
  return Array.from({ length: Math.floor(max / step + 1e-9) + 1 }, (_, i) => i * step);
}

function powerTicks(min, max) {
  const ticks = [];
  for (let power = Math.floor(Math.log10(min)); 10 ** power <= max * 1.0001; power += 1) {
    if (10 ** power >= min * 0.9999) {
      ticks.push(10 ** power);
    }
  }
  return ticks.length > 1 ? ticks : [min, max];
}

function scale(min, max, logarithmic, from, to) {
  const convert = logarithmic ? Math.log10 : (value) => value;
  const low = convert(min);
  const span = convert(max) - low || 1;
  return (value) => from + ((convert(value) - low) / span) * (to - from);
}

/**
 * Line chart with legend, crosshair and tooltip.
 * series: [{name, slot, points: [{x, y}]}]; slot 1..8 keeps the color of an entry stable.
 */
export function lineChart({ series, logarithmic, xLabel, yLabel, formatX, formatY, dots = true, marker }) {
  const points = series.flatMap((entry) => entry.points).filter((point) => !logarithmic || point.y > 0);
  const xs = [...new Set(points.map((point) => point.x))].sort((a, b) => a - b);
  const largest = Math.max(...points.map((point) => point.y)) || 1;
  const smallest = logarithmic ? 10 ** Math.floor(Math.log10(Math.min(...points.map((point) => point.y)))) : 0;
  const top = logarithmic ? 10 ** Math.ceil(Math.log10(largest)) : largest * 1.05;
  const xMin = logarithmic ? xs[0] : 0;
  const x = scale(xMin, xs.at(-1), logarithmic, MARGIN.left, WIDTH - MARGIN.right);
  const y = scale(smallest, top === smallest ? smallest * 10 : top, logarithmic, HEIGHT - MARGIN.bottom, MARGIN.top);

  const svg = s('svg', { viewBox: `0 0 ${WIDTH} ${HEIGHT}`, role: 'img', 'aria-label': `${yLabel}, ${xLabel}` });
  for (const tick of logarithmic ? powerTicks(smallest, top) : niceTicks(top)) {
    svg.append(s('line', { class: 'grid', x1: MARGIN.left, x2: WIDTH - MARGIN.right, y1: y(tick), y2: y(tick) }),
      s('text', { class: 'tick', x: MARGIN.left - 8, y: y(tick) + 4, 'text-anchor': 'end' }, formatY(tick)));
  }
  let lastLabel = -Infinity;
  for (const tick of xs.length <= 6 ? xs : niceTicks(xs.at(-1))) {
    if (x(tick) - lastLabel > 52) { // skips labels that would collide
      svg.append(s('text', { class: 'tick', x: x(tick), y: HEIGHT - MARGIN.bottom + 18, 'text-anchor': 'middle' },
        formatX(tick)));
      lastLabel = x(tick);
    }
  }
  svg.append(
    s('line', { class: 'axis', x1: MARGIN.left, x2: WIDTH - MARGIN.right, y1: HEIGHT - MARGIN.bottom, y2: HEIGHT - MARGIN.bottom }),
    s('text', { class: 'tick', x: (MARGIN.left + WIDTH - MARGIN.right) / 2, y: HEIGHT - 6, 'text-anchor': 'middle' }, xLabel));

  for (const entry of series) {
    const visible = entry.points.filter((point) => !logarithmic || point.y > 0);
    svg.append(s('polyline', { class: `series s${entry.slot}`, points: visible.map((p) => `${x(p.x)},${y(p.y)}`).join(' ') }));
  }
  if (dots) {
    for (const entry of series) {
      entry.points.filter((point) => !logarithmic || point.y > 0).forEach((point) => svg.append(
        s('circle', { class: `dot s${entry.slot}`, cx: x(point.x), cy: y(point.y), r: 5 })));
    }
  }
  if (marker !== undefined) {
    svg.append(s('line', { class: 'crosshair', x1: x(marker), x2: x(marker), y1: MARGIN.top, y2: HEIGHT - MARGIN.bottom }));
  }

  const crosshair = s('line', { class: 'crosshair', y1: MARGIN.top, y2: HEIGHT - MARGIN.bottom, visibility: 'hidden' });
  svg.append(crosshair);
  const tooltip = h('div', { class: 'tooltip', hidden: true });
  const chart = h('div', { class: 'chart' }, svg, tooltip);
  svg.addEventListener('pointermove', (event) => {
    const box = svg.getBoundingClientRect();
    const position = ((event.clientX - box.left) / box.width) * WIDTH;
    const nearest = xs.reduce((best, value) => (Math.abs(x(value) - position) < Math.abs(x(best) - position) ? value : best));
    crosshair.setAttribute('x1', x(nearest));
    crosshair.setAttribute('x2', x(nearest));
    crosshair.setAttribute('visibility', 'visible');
    tooltip.replaceChildren(h('p', {}, h('strong', {}, `${xLabel}: ${formatX(nearest)}`)),
      ...series.map((entry) => ({ entry, point: entry.points.find((point) => point.x === nearest) }))
        .filter(({ point }) => point).sort((a, b) => b.point.y - a.point.y)
        .map(({ entry, point }) => h('p', {}, `${entry.name}: ${formatY(point.y)}`)));
    tooltip.hidden = false;
    const left = (x(nearest) / WIDTH) * box.width;
    tooltip.style.left = `${left > box.width / 2 ? left - tooltip.offsetWidth - 12 : left + 12}px`;
  });
  svg.addEventListener('pointerleave', () => {
    crosshair.setAttribute('visibility', 'hidden');
    tooltip.hidden = true;
  });

  const legend = h('ul', { class: 'legend' }, series.map((entry) => h('li', {},
    s('svg', { viewBox: '0 0 24 12', 'aria-hidden': 'true' },
      s('line', { class: `series s${entry.slot}`, x1: 0, x2: 24, y1: 6, y2: 6 }),
      dots ? s('circle', { class: `s${entry.slot}`, cx: 12, cy: 6, r: 4 }) : null), entry.name)));
  return h('div', {}, legend, h('p', { class: 'hint' }, yLabel), h('div', { class: 'scroll-box' }, chart));
}
