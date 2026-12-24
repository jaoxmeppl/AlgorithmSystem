import { post } from '../api.js';
import { createForm, field, pageHead, randomNumbers, readNumbers, textInput } from '../controls.js';
import { button, h } from '../dom.js';
import { createHeapView } from '../draw/tree.js';
import { createStage } from '../stage.js';
import { t } from '../texts.js';

const RANDOM_SIZE = 10;

export function render(main, { meta }) {
  const { limits } = meta;
  let heap = [];
  const view = createHeapView();
  const stage = createStage();
  const values = field({ label: t('ui.heap.values'), term: 'heap', wide: true, input: textInput('9, 4, 7, 1, 2'),
    hint: t('ui.heap.valuesHint', limits.heap_elements, limits.value_min, limits.value_max) });
  const form = createForm({ values });

  function run(operation, play = true) {
    return form.run(async () => {
      const request = { operation, heap };
      if (operation === 'insert' || operation === 'build') {
        request.values = readNumbers(values.input.value, 'values');
      }
      const result = await post('/api/heap/operation', request);
      if (main.contains(stage.element)) {
        ({ heap } = result);
        stage.load([{ view, steps: result.steps,
          info: meta.algorithms.find((algorithm) => algorithm.id === `heap-${operation}`) }], play);
      }
    });
  }

  main.append(pageHead('heap'), h('div', { class: 'input-area' },
    values.element,
    h('div', { class: 'button-row' },
      button(t('ui.heap.build'), () => run('build'), 'primary'),
      button(t('ui.insert'), () => run('insert')),
      button(t('ui.heap.peek'), () => run('peek')),
      button(t('ui.heap.extract'), () => run('extract')),
      button(t('ui.random'), () => {
        values.input.value = randomNumbers(RANDOM_SIZE, 1, 99).join(', ');
        form.clear();
      }),
      button(t('ui.clear'), () => {
        heap = [];
        form.clear();
        stage.clear(t('ui.heap.empty'));
      })),
    form.general), stage.element, h('p', { class: 'note' }, t('ui.heap.note')));
  run('build', false).then(stage.toEnd); // something to look at before anything is pressed
  return stage.dispose;
}
