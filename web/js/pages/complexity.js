import { field, pageHead, section, select } from '../controls.js';
import { button, h } from '../dom.js';
import { lineChart } from '../draw/chart.js';
import { t } from '../texts.js';

const CURVES = [
  ['O(1)', () => 1],
  ['O(log n)', (n) => Math.log2(n)],
  ['O(sqrt n)', Math.sqrt],
  ['O(n)', (n) => n],
  ['O(n log n)', (n) => n * Math.log2(n)],
  ['O(n^2)', (n) => n * n],
];
const POINTS = 60;
const format = new Intl.NumberFormat('de-DE', { maximumFractionDigits: 1 });

export function render(main, { meta, open }) {
  const categories = [...new Set(meta.algorithms.map((algorithm) => algorithm.category))];
  const filter = field({ label: t('ui.complexity.filter'), input: select([{ value: '', label: t('ui.complexity.all') },
    ...categories.map((id) => ({ value: id, label: t(`category.${id}`) }))]) });
  const body = h('tbody', {});
  const slider = field({ label: t('ui.complexity.n', 100), input: h('input', { type: 'range', min: 1, max: 1000, value: 100 }) });
  const scale = field({ label: t('ui.bench.axis'),
    input: select(['linear', 'log'].map((id) => ({ value: id, label: t(`ui.bench.axis.${id}`) }))) });
  const chart = h('div', {});
  const values = h('tbody', {});

  function showTable() {
    const rows = meta.algorithms.filter(({ category }) => !filter.input.value || category === filter.input.value);
    body.replaceChildren(...rows.map((algorithm) => h('tr', {},
      h('th', { scope: 'row' }, algorithm.name), h('td', {}, t(`category.${algorithm.category}`)),
      ...['best', 'average', 'worst', 'space'].map((name) => h('td', { class: 'nowrap' }, algorithm[name])),
      h('td', {}, algorithm.requirement),
      h('td', {}, button(t('ui.complexity.open'), () => open(algorithm.category, algorithm.id))))));
  }

  function showGrowth() {
    const n = Number(slider.input.value);
    slider.element.querySelector('label').textContent = t('ui.complexity.n', n);
    const end = Math.max(2, n);
    const xs = [...new Set(Array.from({ length: POINTS + 1 }, (_, i) => Math.max(1, Math.round((end * i) / POINTS))))];
    chart.replaceChildren(lineChart({
      series: CURVES.map(([name, curve], i) => ({ name, slot: i + 1, points: xs.map((x) => ({ x, y: curve(x) })) })),
      logarithmic: scale.input.value === 'log', dots: false,
      xLabel: t('ui.complexity.xAxis'), yLabel: t('ui.complexity.yAxis'),
      formatX: (value) => format.format(value), formatY: (value) => format.format(value),
    }));
    values.replaceChildren(...CURVES.map(([name, curve]) => h('tr', {}, h('th', { scope: 'row' }, name),
      h('td', { class: 'number' }, format.format(curve(n))), h('td', {}, t(`growth.${name}`)))));
  }

  filter.input.addEventListener('change', showTable);
  slider.input.addEventListener('input', showGrowth);
  scale.input.addEventListener('change', showGrowth);
  main.append(pageHead('complexity'),
    section(t('ui.complexity.table'), h('div', { class: 'fields' }, filter.element),
      h('div', { class: 'scroll-box', tabindex: 0 }, h('table', { class: 'dense' }, h('thead', {}, h('tr', {},
        ['name', 'category', 'best', 'average', 'worst', 'space', 'requirement', 'demo']
          .map((name) => h('th', { scope: 'col' }, t(`ui.complexity.${name}`))))), body)),
      h('p', { class: 'hint' }, t('ui.complexity.letters'))),
    section(t('ui.complexity.growth'), h('div', { class: 'fields' }, slider.element, scale.element), chart,
      h('div', { class: 'scroll-box' }, h('table', {}, h('thead', {}, h('tr', {}, h('th', { scope: 'col' }, t('ui.complexity.kind')),
        h('th', { scope: 'col', class: 'number' }, t('ui.complexity.steps')), h('th', { scope: 'col' }, t('ui.complexity.meaning')))), values)),
      h('p', { class: 'note' }, t('ui.complexity.caution'))));
  showTable();
  showGrowth();
}
