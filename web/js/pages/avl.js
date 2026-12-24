import { post } from '../api.js';
import { createForm, field, pageHead, randomNumbers, readNumbers, section, textInput } from '../controls.js';
import { button, h } from '../dom.js';
import { createAvlView } from '../draw/tree.js';
import { createStage } from '../stage.js';
import { t } from '../texts.js';

const ROTATIONS = { LL: '30, 20, 10', RR: '10, 20, 30', LR: '30, 10, 20', RL: '10, 30, 20' };
const RANDOM_SIZE = 12;
const EXAMPLE = [50, 30, 70, 20, 40];
const EMPTY = { tree: [], inserted: [], lastStep: null, statistics: null, info: null };

export function render(main, { meta }) {
  const { limits } = meta;
  const info = (operation) => meta.algorithms.find((algorithm) => algorithm.id === `avl-${operation}`);
  let state = EMPTY;
  const history = [];
  let rotations = [];
  const view = createAvlView(t('ui.avl.label'));

  const values = field({ label: t('ui.avl.values'), term: 'knoten', wide: true, input: textInput('25'),
    hint: t('ui.avl.valuesHint', limits.avl_nodes, limits.value_min, limits.value_max) });
  const form = createForm({ values });
  const beforeAfter = h('div', { class: 'panel' });
  const statistics = h('div', {});
  const stage = createStage(showRotation);
  const undo = button(t('ui.undo'), () => {
    state = history.pop();
    rotations = [];
    showStill(t('ui.avl.undone'));
  });

  function change(next) {
    history.push(state);
    state = next;
  }

  function run(operation, numbers, fresh = false, play = true) {
    return form.run(async () => {
      const list = numbers ?? readNumbers(values.input.value, 'values');
      const base = fresh ? EMPTY : state;
      const result = await post('/api/avl/operation',
        { operation, tree: base.tree, inserted: base.inserted, values: list });
      if (!main.contains(stage.element)) {
        return;
      }
      const next = { tree: result.tree, inserted: result.inserted, statistics: result.statistics,
        lastStep: result.steps.at(-1), info: info(operation) };
      if (operation !== 'search' && String(next.inserted) !== String(state.inserted)) {
        change(next);
      }
      ({ rotations } = result);
      stage.load([{ view, steps: result.steps, info: next.info }], play);
      showStatistics(result.statistics);
    });
  }

  /** Shows the current tree without a run, used after undoing. */
  function showStill(text) {
    form.clear();
    if (state.lastStep === null) {
      stage.clear(t('ui.avl.empty'));
      beforeAfter.hidden = true;
    } else {
      stage.load([{ view, info: state.info,
        steps: [{ ...state.lastStep, highlights: [], explanation: text, code_line: -1 }] }], false);
    }
    showStatistics(state.statistics);
  }

  let shownRotation = null;
  /** The picture before and after belongs to the latest rotation up to the current step. */
  function showRotation(index) {
    const rotation = rotations.filter((entry) => entry.step <= index).at(-1) ?? null;
    beforeAfter.hidden = rotations.length === 0;
    if (rotation === shownRotation && rotation !== null) {
      return;
    }
    shownRotation = rotation;
    if (!rotation) {
      beforeAfter.replaceChildren(h('h2', {}, t('ui.avl.beforeAfter')), h('p', { class: 'hint' }, t('ui.avl.noRotationYet')));
      return;
    }
    const picture = (title, tree) => {
      const small = createAvlView(title);
      small.draw(tree, [], 0);
      return h('div', {}, h('h3', {}, title), small.element);
    };
    beforeAfter.replaceChildren(h('h2', {}, t('ui.avl.beforeAfterCase', rotation.case)),
      h('div', { class: 'before-after' }, picture(t('ui.avl.before'), rotation.before),
        picture(t('ui.avl.after'), rotation.after)));
  }

  function showStatistics(data) {
    undo.disabled = history.length === 0;
    statistics.replaceChildren(data === null ? h('p', { class: 'hint' }, t('ui.avl.noStatistics'))
      : h('dl', { class: 'theory' }, ['nodes', 'height', 'minimal_height', 'unbalanced_height']
        .flatMap((name) => [h('dt', {}, t(`ui.avl.${name}`)), h('dd', {}, data[name])])));
  }

  main.append(pageHead('avl'), h('div', { class: 'input-area' },
    values.element,
    h('div', { class: 'button-row' },
      button(t('ui.insert'), () => run('insert'), 'primary'),
      button(t('ui.delete'), () => run('delete')),
      button(t('ui.find'), () => run('search')),
      button(t('ui.avl.random'), () => run('insert',
        randomNumbers(RANDOM_SIZE, 1, 99), true)),
      undo,
      button(t('ui.clear'), () => {
        if (state !== EMPTY) {
          change(EMPTY);
        }
        rotations = [];
        showStill('');
      })),
    h('div', { class: 'button-row' }, h('span', {}, t('ui.avl.rotationDemos')),
      Object.entries(ROTATIONS).map(([name, sequence]) => button(name, () => {
        values.input.value = sequence;
        run('insert', null, true);
      }))),
    form.general), stage.element, beforeAfter, section(t('ui.avl.statistics'), statistics));
  showStill('');
  // The page starts with a finished tree. Inserting the prefilled 25 then causes a rotation.
  run('insert', EXAMPLE, true, false).then(() => {
    history.length = 0;
    undo.disabled = true;
    stage.toEnd();
  });
  return stage.dispose;
}
