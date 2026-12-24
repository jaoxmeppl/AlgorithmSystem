import { ApiError, get, post, ServerGone } from '../api.js';
import { createForm, field, numberInput, pageHead, readNumber, readNumbers, section, select, setOptions, textInput }
  from '../controls.js';
import { button, download, h, s } from '../dom.js';
import { lineChart } from '../draw/chart.js';
import { t } from '../texts.js';

const POLL_TIME = 300;
const SIZES = { search: '1000, 10000, 100000', sort: '500, 2000, 10000', structures: '1000, 10000, 100000', graph: '1000, 5000, 20000' };
const DISTRIBUTIONS = ['random', 'sorted', 'reversed', 'few_unique', 'clustered'];
const PRESELECTED = ['linear', 'binary'];

const numberFormat = new Intl.NumberFormat('de-DE', { maximumFractionDigits: 2 });
const formatCount = (value) => numberFormat.format(value);

function formatTime(nanos) {
  if (nanos >= 1e6) {
    return `${numberFormat.format(nanos / 1e6)} ms`;
  }
  return nanos >= 1e3 ? `${numberFormat.format(nanos / 1e3)} µs` : `${numberFormat.format(nanos)} ns`;
}

/** Text that a spreadsheet could run as a formula is defused, real numbers stay numbers. */
export function csvCell(value) {
  if (typeof value === 'number') {
    return String(value);
  }
  const text = /^[=+\-@\t\r]/.test(value) ? `'${value}` : value;
  return `"${text.replaceAll('"', '""')}"`;
}

export function render(main, { meta }) {
  const { limits, benchmark_groups: groups } = meta;
  let jobId = null;
  let timer = null;
  let alive = true;
  let result = null;

  const group = field({ label: t('ui.bench.group'), term: 'benchmark',
    input: select(Object.entries(groups).map(([value, { name }]) => ({ value, label: name }))) });
  const algorithmBox = h('div', { class: 'check-list' });
  const algorithmError = h('p', { class: 'error', hidden: true });
  const algorithms = {
    input: algorithmBox,
    setError(message) {
      algorithmError.textContent = message ?? '';
      algorithmError.hidden = !message;
    },
  };
  algorithmBox.tabIndex = -1;
  const preset = field({ label: t('ui.bench.sizePreset'), input: select([]) });
  const sizes = field({ label: t('ui.bench.sizes'), input: textInput('') });
  const sizesHint = h('p', { class: 'hint' });
  sizes.element.append(sizesHint);
  const distribution = field({ label: t('ui.bench.distribution'),
    input: select(DISTRIBUTIONS.map((id) => ({ value: id, label: t(`distribution.${id}`) }))) });
  const repetitions = field({ label: t('ui.bench.repetitions'),
    input: numberInput(10, limits.benchmark_repetitions_min, limits.benchmark_repetitions_max),
    hint: t('ui.range', limits.benchmark_repetitions_min, limits.benchmark_repetitions_max) });
  const warmup = field({ label: t('ui.bench.warmup'), input: numberInput(5, 0, limits.benchmark_warmup_max),
    hint: t('ui.bench.warmupHint', limits.benchmark_warmup_max) });
  const seed = field({ label: t('ui.bench.seed'), term: 'seed', input: textInput('42'), hint: t('ui.bench.seedHint') });
  const queries = field({ label: t('ui.bench.queries'),
    input: numberInput(1000, limits.benchmark_queries_min, limits.benchmark_queries_max),
    hint: t('ui.range', limits.benchmark_queries_min, limits.benchmark_queries_max) });
  const form = createForm({ group, algorithms, sizes, distribution, repetitions, warmup, seed, queries });

  const progress = h('progress', { max: 100, value: 0, 'aria-label': t('ui.bench.progress') });
  const progressText = h('p', { role: 'status' });
  const start = button(t('ui.bench.start'), () => form.run(async () => {
    const { id } = await post('/api/benchmark', {
      group: group.input.value,
      algorithms: [...algorithmBox.querySelectorAll('input:checked')].map((input) => input.value),
      sizes: readNumbers(sizes.input.value, 'sizes'),
      distribution: distribution.input.value,
      repetitions: readNumber(repetitions.input.value, 'repetitions'),
      warmup: readNumber(warmup.input.value, 'warmup'),
      seed: readNumber(seed.input.value, 'seed'),
      queries: readNumber(queries.input.value, 'queries'),
    });
    follow(id);
  }), 'primary');
  const cancel = button(t('ui.cancel'), async () => {
    try {
      showStatus(await post(`/api/benchmark/${jobId}/cancel`, {}));
    } catch (error) {
      if (!(error instanceof ServerGone || error instanceof ApiError)) {
        throw error;
      }
    }
  });
  const progressPanel = h('div', { class: 'panel', hidden: true }, progress, progressText);
  const resultPanel = h('div', {});

  function showGroup() {
    const id = group.input.value;
    const { algorithms: list, max_size: maxSize } = groups[id];
    const marked = id === 'search' ? PRESELECTED : list.map((entry) => entry.id);
    algorithmBox.replaceChildren(...list.map((entry) => {
      const input = h('input', { type: 'checkbox', value: entry.id });
      input.checked = marked.includes(entry.id);
      return h('label', { class: 'check' }, input, entry.name);
    }));
    setOptions(preset.input, [{ value: 'preset', label: SIZES[id] }, { value: 'own', label: t('ui.bench.ownSizes') }]);
    sizesHint.textContent = t('ui.bench.sizesHint', limits.benchmark_sizes, limits.benchmark_size_min, maxSize)
      + (id === 'sort' ? ` ${t('ui.bench.slowSort', limits.benchmark_quadratic_sort_size_max)}` : '');
    distribution.element.hidden = id === 'graph';
    queries.element.hidden = id === 'graph' || id === 'sort';
    showPreset();
  }

  function showPreset() {
    sizes.element.hidden = preset.input.value === 'preset';
    sizes.input.value = SIZES[group.input.value];
  }

  function follow(id) {
    jobId = id;
    resultPanel.replaceChildren();
    progressPanel.hidden = false;
    start.disabled = true;
    cancel.hidden = false;
    poll();
  }

  async function poll() {
    try {
      const status = await get(`/api/benchmark/${jobId}`);
      if (alive) {
        showStatus(status);
      }
    } catch (error) {
      if (!(error instanceof ServerGone || error instanceof ApiError)) {
        throw error;
      }
      finish();
    }
  }

  function finish() {
    clearTimeout(timer);
    start.disabled = false;
    cancel.hidden = true;
  }

  function showStatus(status) {
    clearTimeout(timer);
    progress.value = status.percent;
    if (status.status === 'running') {
      progressText.textContent = t('ui.bench.running', status.percent, status.algorithm, formatCount(status.size));
      timer = setTimeout(poll, POLL_TIME);
      return;
    }
    finish();
    progressText.textContent = t(`ui.bench.status.${status.status}`, limits.benchmark_seconds);
    result = status;
    showResult();
  }

  // ---------------------------------------------------------------- result

  function showResult() {
    const { rows, settings } = result;
    if (rows.length === 0) {
      resultPanel.replaceChildren(h('p', { class: 'empty' }, t('ui.bench.noRows')));
      return;
    }
    const isGraph = settings.group === 'graph';
    const scaleSelect = field({ label: t('ui.bench.axis'),
      input: select(['log', 'linear'].map((id) => ({ value: id, label: t(`ui.bench.axis.${id}`) }))) });
    const measure = field({ label: t('ui.bench.measure'),
      input: select(['median_ns', 'operations'].map((id) => ({ value: id,
        label: id === 'operations' && isGraph ? t('ui.bench.edges') : t(`ui.bench.${id}`) }))) });
    const chartBox = h('div', {});
    const drawChart = () => {
      const byTime = measure.input.value === 'median_ns';
      const slots = groups[settings.group].algorithms.map((entry) => entry.id);
      const series = settings.algorithms.map((id) => ({
        name: rows.find((row) => row.algorithm === id)?.name ?? '',
        slot: slots.indexOf(id) + 1, // the color belongs to the algorithm, not to its place in the list
        points: rows.filter((row) => row.algorithm === id).map((row) => ({ x: row.size, y: row[measure.input.value] })),
      })).filter((entry) => entry.points.length > 0);
      chartBox.replaceChildren(lineChart({ series, logarithmic: scaleSelect.input.value === 'log',
        xLabel: t('ui.bench.size'), yLabel: measure.input.selectedOptions[0].textContent,
        formatX: formatCount, formatY: byTime ? formatTime : formatCount }));
    };
    scaleSelect.input.addEventListener('change', drawChart);
    measure.input.addEventListener('change', drawChart);
    drawChart();

    const complete = result.status === 'done';
    resultPanel.replaceChildren(
      section(t('ui.bench.result'),
        complete ? null : h('p', { class: 'note' }, t('ui.bench.incomplete')),
        h('p', { class: 'hint' }, t('ui.bench.settings', settings.seed, settings.warmup,
          isGraph ? t('ui.bench.graphData') : t(`distribution.${settings.distribution}`))),
        resultTable(rows, settings, isGraph),
        rows.some((row) => row.sorted_first) ? h('p', { class: 'hint' }, t('ui.bench.sortedNote')) : null,
        h('div', { class: 'button-row' }, button(t('ui.bench.csv'), exportCsv),
          button(t('ui.bench.json'), () => download('benchmark.json', 'application/json', JSON.stringify(result, null, 2))))),
      section(t('ui.bench.chart'), h('div', { class: 'fields' }, scaleSelect.element, measure.element), chartBox));
  }

  function resultTable(rows, settings, isGraph) {
    const columns = ['algorithm', 'size', 'distribution', 'median', 'compared', 'spread', isGraph ? 'edges' : 'operations'];
    const numeric = ['size', 'median', 'spread', 'operations', 'edges'];
    return h('div', { class: 'scroll-box', tabindex: 0 }, h('table', { class: 'dense first-wide' },
      h('thead', {}, h('tr', {}, columns.map((name) => h('th', { scope: 'col', class: numeric.includes(name) ? 'number' : null },
        t(`ui.bench.${name}`))))),
      h('tbody', {}, rows.map((row) => {
        const times = rows.filter((other) => other.size === row.size).map((other) => other.median_ns);
        // Only algorithms doing the same job may be called fastest: "avl-insert" competes with "treeset-insert"
        const rivals = rows.filter((other) => other.size === row.size && jobOf(other) === jobOf(row));
        const fastest = rivals.length > 1 && row.median_ns === Math.min(...rivals.map((other) => other.median_ns));
        return h('tr', {},
          h('td', {}, row.name, fastest ? h('strong', {}, ` (${t('ui.bench.fastest')})`) : null,
            row.sorted_first ? h('div', { class: 'hint' }, t('ui.bench.sortedFirst')) : null,
            row.repetitions < settings.repetitions
              ? h('div', { class: 'hint' }, t('ui.bench.fewer', row.repetitions, settings.repetitions)) : null),
          h('td', { class: 'number' }, formatCount(row.size)),
          h('td', {}, isGraph ? '–' : t(`distribution.${settings.distribution}`)),
          h('td', { class: 'number' }, formatTime(row.median_ns)),
          h('td', {}, bar(row.median_ns / Math.max(...times))),
          h('td', { class: 'number' }, h('div', {}, `${formatTime(row.min_ns)} – ${formatTime(row.max_ns)}`),
            h('div', { class: 'hint' }, `± ${formatTime(row.deviation_ns)}`)),
          h('td', { class: 'number' }, formatCount(row.operations)));
      }))));
  }

  const jobOf = (row) => (result.settings.group === 'structures'
    ? `${/^(avl|treeset)/.test(row.algorithm) ? 'set' : 'heap'}-${row.algorithm.split('-')[1]}` : result.settings.group);

  const bar = (share) => s('svg', { class: 'bar-track', viewBox: '0 0 100 10', preserveAspectRatio: 'none', 'aria-hidden': 'true' },
    s('rect', { width: Math.max(0.6, share * 100), height: 10 }));

  function exportCsv() {
    const header = ['algorithm', 'size', 'distribution', 'median_ns', 'min_ns', 'max_ns', 'deviation_ns', 'operations',
      'repetitions', 'seed', 'status'];
    const lines = result.rows.map((row) => [row.name, row.size,
      result.settings.group === 'graph' ? '' : result.settings.distribution, row.median_ns,
      row.min_ns, row.max_ns, row.deviation_ns, row.operations, row.repetitions, result.settings.seed, result.status]);
    download('benchmark.csv', 'text/csv;charset=utf-8',
      `\uFEFF${[header, ...lines].map((line) => line.map(csvCell).join(';')).join('\r\n')}\r\n`);
  }

  group.input.addEventListener('change', showGroup);
  preset.input.addEventListener('change', showPreset);
  cancel.hidden = true;
  showGroup();
  main.append(pageHead('benchmark'), h('div', { class: 'input-area' },
    h('div', { class: 'fields' }, group.element, preset.element, sizes.element, distribution.element,
      h('fieldset', { class: 'wide' }, h('legend', {}, t('ui.bench.algorithms')), algorithmBox, algorithmError)),
    h('details', {}, h('summary', {}, t('ui.bench.more')),
      h('div', { class: 'fields' }, repetitions.element, warmup.element, seed.element, queries.element)),
    h('div', { class: 'button-row' }, start, cancel), form.general),
  progressPanel, resultPanel,
  section(t('ui.bench.howTo'), h('p', {}, t('ui.bench.honesty')), h('p', {}, t('ui.bench.howToText')),
    h('p', {}, t('ui.bench.countText'))));

  // A measurement that was started before leaving the page is picked up again
  get('/api/meta').then(({ running_benchmark: running }) => {
    if (running && alive) {
      follow(running);
    }
  }).catch((error) => {
    if (!(error instanceof ServerGone)) {
      throw error;
    }
  });
  return () => {
    alive = false;
    clearTimeout(timer);
  };
}
